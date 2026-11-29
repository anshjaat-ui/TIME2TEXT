package com.time2text.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.domain.model.DeliveryLog
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class HistoryFilter(val label: String) {
    ALL("All Events"),
    TRIGGERS("Triggers & Alerts"),
    EXTERNAL("External App Opens"),
    DELIVERED("Confirmed"),
    ISSUES("Missed / Failed / Cancelled")
}

data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter.ALL,
    val searchQuery: String = "",
    val logs: List<DeliveryLog> = emptyList()
)

class HistoryViewModel(
    repository: MessageRepository
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllLogs(),
        filter,
        searchQuery
    ) { allLogs, selectedFilter, query ->
        val filtered = allLogs
            .filter { matchesFilter(it, selectedFilter) }
            .filter {
                query.isBlank() ||
                    it.recipientLabel.contains(query, ignoreCase = true) ||
                    it.details.contains(query, ignoreCase = true) ||
                    it.eventType.displayName.contains(query, ignoreCase = true)
            }
        HistoryUiState(
            filter = selectedFilter,
            searchQuery = query,
            logs = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    fun selectFilter(selected: HistoryFilter) {
        filter.value = selected
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    private fun matchesFilter(log: DeliveryLog, filter: HistoryFilter): Boolean {
        return when (filter) {
            HistoryFilter.ALL -> true
            HistoryFilter.TRIGGERS -> log.eventType == LogEventType.ALARM_TRIGGERED ||
                log.eventType == LogEventType.NOTIFICATION_POSTED ||
                log.eventType == LogEventType.RECOVERED
            HistoryFilter.EXTERNAL -> log.eventType == LogEventType.EXTERNAL_APP_OPENED
            HistoryFilter.DELIVERED -> log.eventType == LogEventType.DELIVERY_CONFIRMED ||
                log.eventType == LogEventType.USER_CONFIRMED_SEND
            HistoryFilter.ISSUES -> log.eventType == LogEventType.MISSED ||
                log.eventType == LogEventType.FAILED ||
                log.eventType == LogEventType.CANCELLED
        }
    }

    class Factory(private val repository: MessageRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}
