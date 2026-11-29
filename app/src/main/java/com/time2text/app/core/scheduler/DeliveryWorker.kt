package com.time2text.app.core.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.time2text.app.Time2TextApplication
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import kotlinx.coroutines.flow.first

class DeliveryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val messageId = inputData.getLong(KEY_MESSAGE_ID, -1L)
        if (messageId <= 0L) return Result.success()

        val app = applicationContext as? Time2TextApplication ?: return Result.failure()
        val container = app.container
        val repository = container.messageRepository
        val notificationHelper = container.notificationHelper
        val scheduler = container.messageScheduler

        val message = repository.getMessageById(messageId) ?: return Result.success()

        // Idempotent guard: only SCHEDULED or TRIGGERED messages can be processed
        if (message.status != MessageStatus.SCHEDULED && message.status != MessageStatus.TRIGGERED) {
            return Result.success()
        }

        val now = System.currentTimeMillis()
        // If target time passed more than 30 minutes ago, mark MISSED instead of silently executing stale message
        val staleThresholdMillis = 30L * 60L * 1000L
        if (now - message.scheduledAtMillis > staleThresholdMillis) {
            val markedMissed = repository.updateStatusAtomically(
                messageId = messageId,
                expectedStatuses = listOf(MessageStatus.SCHEDULED, MessageStatus.TRIGGERED),
                newStatus = MessageStatus.MISSED,
                eventType = LogEventType.MISSED,
                details = "Scheduled time passed while device or alarm was unavailable.",
                lastError = "Missed scheduled window"
            )
            if (markedMissed) {
                val prefs = container.preferencesRepository.preferencesFlow.first()
                if (prefs.notificationsEnabled) {
                    notificationHelper.showMissedScheduleNotification(message)
                }
            }
            return Result.success()
        }

        // Atomic claim transition: SCHEDULED -> TRIGGERED
        val claimed = if (message.status == MessageStatus.SCHEDULED) {
            repository.updateStatusAtomically(
                messageId = messageId,
                expectedStatuses = listOf(MessageStatus.SCHEDULED),
                newStatus = MessageStatus.TRIGGERED,
                eventType = LogEventType.ALARM_TRIGGERED,
                details = "Scheduled trigger fired at target time."
            )
        } else {
            true
        }

        if (!claimed) {
            return Result.success()
        }

        val prefs = container.preferencesRepository.preferencesFlow.first()
        val recipientLabel = message.recipientName.ifBlank {
            message.recipientAddress.ifBlank { message.platform.displayName }
        }

        if (message.platform == MessagingPlatform.INTERNAL_REMINDER) {
            val posted = if (prefs.notificationsEnabled) {
                notificationHelper.showInternalReminderNotification(message)
            } else {
                false
            }
            if (posted || !prefs.notificationsEnabled) {
                repository.updateStatusAtomically(
                    messageId = messageId,
                    expectedStatuses = listOf(MessageStatus.TRIGGERED),
                    newStatus = MessageStatus.DELIVERED_CONFIRMED,
                    eventType = LogEventType.DELIVERY_CONFIRMED,
                    details = if (posted) {
                        "Local reminder notification posted."
                    } else {
                        "Reminder triggered (notifications muted in app settings)."
                    }
                )
                scheduler.scheduleNextRepeatIfConfigured(message)
            } else {
                repository.updateStatusAtomically(
                    messageId = messageId,
                    expectedStatuses = listOf(MessageStatus.TRIGGERED),
                    newStatus = MessageStatus.PENDING_ACTION,
                    eventType = LogEventType.FAILED,
                    details = "Notification permission missing; waiting for user action.",
                    lastError = "Notification permission denied"
                )
            }
        } else {
            val posted = if (prefs.notificationsEnabled) {
                notificationHelper.showExternalActionNotification(message)
            } else {
                false
            }
            repository.updateStatusAtomically(
                messageId = messageId,
                expectedStatuses = listOf(MessageStatus.TRIGGERED),
                newStatus = MessageStatus.PENDING_ACTION,
                eventType = LogEventType.NOTIFICATION_POSTED,
                details = if (posted) {
                    "Action prompt posted for ${message.platform.displayName} ($recipientLabel)."
                } else {
                    "Marked as Action Required (notification permission unavailable or muted)."
                }
            )
            scheduler.scheduleNextRepeatIfConfigured(message)
        }

        return Result.success()
    }

    companion object {
        const val KEY_MESSAGE_ID = "key_message_id"
        const val KEY_EXPECTED_TRIGGER_AT = "key_expected_trigger_at"
    }
}
