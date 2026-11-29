package com.time2text.app.feature.scheduled

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.core.scheduler.MessageScheduler
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScheduledTab(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    PENDING("Pending"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    DRAFTS("Drafts")
}

enum class ScheduledSort(val label: String) {
    SOONEST("Soonest first"),
    LATEST("Latest first"),
    PLATFORM("Platform"),
    RECIPIENT("Recipient A–Z")
}

data class ScheduledUiState(
    val selectedTab: ScheduledTab = ScheduledTab.ALL,
    val selectedPlatformFilter: MessagingPlatform? = null,
    val sortOrder: ScheduledSort = ScheduledSort.SOONEST,
    val searchQuery: String = "",
    val messages: List<ScheduledMessage> = emptyList(),
    val tabCounts: Map<ScheduledTab, Int> = emptyMap()
)

class ScheduledViewModel(
    private val repository: MessageRepository,
    private val scheduler: MessageScheduler
) : ViewModel() {

    private val selectedTab = MutableStateFlow(ScheduledTab.ALL)
    private val platformFilter = MutableStateFlow<MessagingPlatform?>(null)
    private val sortOrder = MutableStateFlow(ScheduledSort.SOONEST)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<ScheduledUiState> = combine(
        repository.observeAllMessages(),
        selectedTab,
        platformFilter,
        sortOrder,
        searchQuery
    ) { all, tab, platform, sort, query ->
        val counts = ScheduledTab.entries.associateWith { t ->
            all.count { matchesTab(it, t) }
        }

        val filtered = all
            .filter { matchesTab(it, tab) }
            .filter { platform == null || it.platform == platform }
            .filter {
                query.isBlank() ||
                    it.recipientName.contains(query, ignoreCase = true) ||
                    it.recipientAddress.contains(query, ignoreCase = true) ||
                    it.messageBody.contains(query, ignoreCase = true)
            }

        val sorted = when (sort) {
            ScheduledSort.SOONEST -> filtered.sortedBy { it.scheduledAtMillis }
            ScheduledSort.LATEST -> filtered.sortedByDescending { it.scheduledAtMillis }
            ScheduledSort.PLATFORM -> filtered.sortedBy { it.platform.displayName }
            ScheduledSort.RECIPIENT -> filtered.sortedBy {
                it.recipientName.ifBlank { it.recipientAddress }.lowercase()
            }
        }

        ScheduledUiState(
            selectedTab = tab,
            selectedPlatformFilter = platform,
            sortOrder = sort,
            searchQuery = query,
            messages = sorted,
            tabCounts = counts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ScheduledUiState()
    )

    fun selectTab(tab: ScheduledTab) {
        selectedTab.value = tab
    }

    fun selectTabByIndex(index: Int) {
        ScheduledTab.entries.getOrNull(index)?.let { selectedTab.value = it }
    }

    fun togglePlatformFilter(platform: MessagingPlatform?) {
        platformFilter.value = if (platformFilter.value == platform) null else platform
    }

    fun selectSort(sort: ScheduledSort) {
        sortOrder.value = sort
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun cancelSchedule(message: ScheduledMessage) {
        viewModelScope.launch {
            scheduler.cancelSchedule(message)
        }
    }

    fun deleteMessage(message: ScheduledMessage) {
        viewModelScope.launch {
            scheduler.deleteMessage(message)
        }
    }

    private fun matchesTab(msg: ScheduledMessage, tab: ScheduledTab): Boolean {
        return when (tab) {
            ScheduledTab.ALL -> true
            ScheduledTab.UPCOMING -> msg.status == MessageStatus.SCHEDULED || msg.status == MessageStatus.TRIGGERED
            ScheduledTab.PENDING -> msg.status == MessageStatus.PENDING_ACTION || msg.status == MessageStatus.EXTERNAL_OPENED
            ScheduledTab.COMPLETED -> msg.status == MessageStatus.DELIVERED_CONFIRMED
            ScheduledTab.FAILED -> msg.status == MessageStatus.FAILED || msg.status == MessageStatus.MISSED || msg.status == MessageStatus.CANCELLED
            ScheduledTab.DRAFTS -> msg.status == MessageStatus.DRAFT
        }
    }

    class Factory(
        private val repository: MessageRepository,
        private val scheduler: MessageScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScheduledViewModel(repository, scheduler) as T
        }
    }
}
