package com.time2text.app.core.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.time2text.app.Time2TextApplication
import com.time2text.app.core.notifications.NotificationHelper
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.flow.first

class ScheduleRecoveryManager(
    private val context: Context,
    private val repository: MessageRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {

    suspend fun reconcileSchedules(
        reason: String,
        notificationsEnabled: Boolean
    ) {
        val activeMessages = repository.getActiveScheduledMessagesOnce()
        val now = System.currentTimeMillis()
        val immediateGraceMillis = 5L * 60L * 1000L

        for (msg in activeMessages) {
            when {
                msg.scheduledAtMillis <= now - immediateGraceMillis -> {
                    val marked = repository.updateStatusAtomically(
                        messageId = msg.id,
                        expectedStatuses = listOf(MessageStatus.SCHEDULED, MessageStatus.TRIGGERED),
                        newStatus = MessageStatus.MISSED,
                        eventType = LogEventType.MISSED,
                        details = "Missed schedule detected during $reason.",
                        lastError = "Target time passed while unavailable"
                    )
                    if (marked && notificationsEnabled) {
                        notificationHelper.showMissedScheduleNotification(msg)
                    }
                }
                msg.scheduledAtMillis <= now -> {
                    val workRequest = OneTimeWorkRequestBuilder<DeliveryWorker>()
                        .setInputData(
                            workDataOf(
                                DeliveryWorker.KEY_MESSAGE_ID to msg.id,
                                DeliveryWorker.KEY_EXPECTED_TRIGGER_AT to msg.scheduledAtMillis
                            )
                        )
                        .build()
                    WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                        MessageAlarmReceiver.uniqueWorkNameFor(msg.id),
                        ExistingWorkPolicy.KEEP,
                        workRequest
                    )
                }
                else -> {
                    val result = alarmScheduler.scheduleAlarm(
                        messageId = msg.id,
                        requestCode = msg.scheduleRequestCode,
                        triggerAtMillis = msg.scheduledAtMillis
                    )
                    if (reason != "app_start" && result.registered) {
                        val label = msg.recipientName.ifBlank {
                            msg.recipientAddress.ifBlank { msg.platform.displayName }
                        }
                        repository.appendLog(
                            messageId = msg.id,
                            recipientLabel = label,
                            platform = msg.platform,
                            eventType = LogEventType.RECOVERED,
                            details = "Alarm restored after $reason."
                        )
                    }
                }
            }
        }
    }
}

class ScheduleRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> "device_reboot"
            Intent.ACTION_MY_PACKAGE_REPLACED -> "app_update"
            Intent.ACTION_TIME_CHANGED -> "system_time_change"
            Intent.ACTION_TIMEZONE_CHANGED -> "timezone_change"
            else -> return
        }

        val request = OneTimeWorkRequestBuilder<RecoveryWorker>()
            .setInputData(workDataOf(RecoveryWorker.KEY_REASON to reason))
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "time2text_schedule_recovery",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class RecoveryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reason = inputData.getString(KEY_REASON) ?: "system_event"
        val app = applicationContext as? Time2TextApplication ?: return Result.failure()
        val prefs = app.container.preferencesRepository.preferencesFlow.first()
        app.container.recoveryManager.reconcileSchedules(
            reason = reason,
            notificationsEnabled = prefs.notificationsEnabled
        )
        return Result.success()
    }

    companion object {
        const val KEY_REASON = "key_reason"
    }
}
