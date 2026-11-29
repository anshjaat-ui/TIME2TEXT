package com.time2text.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.domain.model.DashboardStats
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val isLoading: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val stats: DashboardStats = DashboardStats(),
    val nextScheduled: ScheduledMessage? = null,
    val upcomingMessages: List<ScheduledMessage> = emptyList(),
    val actionRequiredMessages: List<ScheduledMessage> = emptyList()
)

class HomeViewModel(
    repository: MessageRepository
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllMessages(),
        repository.observeDashboardStats(),
        tickerFlow
    ) { allMessages, stats, now ->
        val upcoming = allMessages
            .filter { it.status == MessageStatus.SCHEDULED || it.status == MessageStatus.TRIGGERED }
            .sortedBy { it.scheduledAtMillis }

        val actionRequired = allMessages
            .filter { it.status == MessageStatus.PENDING_ACTION || it.status == MessageStatus.EXTERNAL_OPENED || it.status == MessageStatus.MISSED }
            .sortedByDescending { it.updatedAtMillis }

        HomeUiState(
            isLoading = false,
            nowMillis = now,
            stats = stats,
            nextScheduled = upcoming.firstOrNull(),
            upcomingMessages = upcoming.take(5),
            actionRequiredMessages = actionRequired
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    class Factory(private val repository: MessageRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
