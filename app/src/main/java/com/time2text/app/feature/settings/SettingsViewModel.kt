package com.time2text.app.feature.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.core.notifications.NotificationHelper
import com.time2text.app.core.scheduler.AlarmScheduler
import com.time2text.app.core.scheduler.ScheduleRecoveryManager
import com.time2text.app.data.local.UserPreferencesRepository
import com.time2text.app.domain.model.ThemePreference
import com.time2text.app.domain.model.UserPreferences
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val exactAlarmAllowed: Boolean = true,
    val notificationPermissionGranted: Boolean = true,
    val contactsPermissionGranted: Boolean = false,
    val statusFeedback: String? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val messageRepository: MessageRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val recoveryManager: ScheduleRecoveryManager
) : ViewModel() {

    private val feedback = MutableStateFlow<String?>(null)
    private val permissionRefreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        feedback,
        permissionRefreshTrigger
    ) { prefs, msg, _ ->
        val notifGranted = notificationHelper.hasNotificationPermission()
        val contactsGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        SettingsUiState(
            preferences = prefs,
            exactAlarmAllowed = alarmScheduler.canScheduleExactAlarms(),
            notificationPermissionGranted = notifGranted,
            contactsPermissionGranted = contactsGranted,
            statusFeedback = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun refreshPermissionStatus() {
        permissionRefreshTrigger.value++
    }

    fun setDefaultTimezone(zoneId: String) {
        viewModelScope.launch {
            preferencesRepository.setDefaultTimezoneId(zoneId)
            feedback.value = "Default timezone updated to $zoneId."
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setThemePreference(theme)
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = messageRepository.exportBackupJson()
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination file.")
                }
            }
            feedback.value = result.fold(
                onSuccess = { "Backup exported locally as JSON." },
                onFailure = { "Export failed: ${it.localizedMessage}" }
            )
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Could not read selected file.")
                    val imported = messageRepository.importBackupJson(json)
                    recoveryManager.reconcileSchedules(
                        reason = "backup_import",
                        notificationsEnabled = uiState.value.preferences.notificationsEnabled
                    )
                    imported
                }
            }
            feedback.value = result.fold(
                onSuccess = { count -> "Imported $count message(s) and reconciled alarms." },
                onFailure = { "Import failed: ${it.localizedMessage}" }
            )
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            val existing = messageRepository.getActiveScheduledMessagesOnce()
            existing.forEach { msg ->
                alarmScheduler.cancelAlarm(msg.id, msg.scheduleRequestCode)
            }
            messageRepository.clearAllUserData()
            feedback.value = "All scheduled messages, logs, and custom templates have been cleared."
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }

    fun isAndroid13OrHigher(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    class Factory(
        private val appContext: Context,
        private val preferencesRepository: UserPreferencesRepository,
        private val messageRepository: MessageRepository,
        private val alarmScheduler: AlarmScheduler,
        private val notificationHelper: NotificationHelper,
        private val recoveryManager: ScheduleRecoveryManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                appContext = appContext,
                preferencesRepository = preferencesRepository,
                messageRepository = messageRepository,
                alarmScheduler = alarmScheduler,
                notificationHelper = notificationHelper,
                recoveryManager = recoveryManager
            ) as T
        }
    }
}
