package com.time2text.app.core.scheduler

import android.content.Context
import androidx.work.WorkManager
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.repository.MessageRepository

sealed interface ScheduleResult {
    data class Success(
        val savedMessage: ScheduledMessage,
        val isExactAlarm: Boolean,
        val warningMessage: String? = null
    ) : ScheduleResult

    data class Failure(val reason: String) : ScheduleResult
}

class MessageScheduler(
    private val context: Context,
    private val repository: MessageRepository,
    private val alarmScheduler: AlarmScheduler
) {

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()

    suspend fun saveDraft(message: ScheduledMessage, isEdit: Boolean): ScheduledMessage {
        if (isEdit && message.scheduleRequestCode != 0) {
            alarmScheduler.cancelAlarm(message.id, message.scheduleRequestCode)
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(MessageAlarmReceiver.uniqueWorkNameFor(message.id))
        }
        return repository.saveMessage(
            message.copy(status = MessageStatus.DRAFT, lastError = null),
            isEdit = isEdit
        )
    }

    suspend fun scheduleMessage(message: ScheduledMessage, isEdit: Boolean): ScheduleResult {
        val now = System.currentTimeMillis()
        if (message.scheduledAtMillis <= now + 5_000L) {
            return ScheduleResult.Failure("Selected schedule time is already in the past.")
        }

        if (isEdit && message.scheduleRequestCode != 0) {
            alarmScheduler.cancelAlarm(message.id, message.scheduleRequestCode)
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(MessageAlarmReceiver.uniqueWorkNameFor(message.id))
        }

        val saved = repository.saveMessage(
            message.copy(status = MessageStatus.SCHEDULED, lastError = null),
            isEdit = isEdit
        )

        val registration = alarmScheduler.scheduleAlarm(
            messageId = saved.id,
            requestCode = saved.scheduleRequestCode,
            triggerAtMillis = saved.scheduledAtMillis
        )

        return if (registration.registered) {
            ScheduleResult.Success(
                savedMessage = saved,
                isExactAlarm = registration.isExact,
                warningMessage = registration.error
            )
        } else {
            val reason = registration.error ?: "Unable to register Android alarm."
            repository.updateStatusAtomically(
                messageId = saved.id,
                expectedStatuses = listOf(MessageStatus.SCHEDULED),
                newStatus = MessageStatus.FAILED,
                eventType = LogEventType.FAILED,
                details = reason,
                lastError = reason
            )
            ScheduleResult.Failure(reason)
        }
    }

    suspend fun rescheduleMessage(
        message: ScheduledMessage,
        newScheduledAtMillis: Long,
        newTimezoneId: String
    ): ScheduleResult {
        val now = System.currentTimeMillis()
        if (newScheduledAtMillis <= now + 5_000L) {
            return ScheduleResult.Failure("New schedule time must be in the future.")
        }

        alarmScheduler.cancelAlarm(message.id, message.scheduleRequestCode)
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(MessageAlarmReceiver.uniqueWorkNameFor(message.id))

        val updated = repository.saveMessage(
            message.copy(
                scheduledAtMillis = newScheduledAtMillis,
                timezoneId = newTimezoneId,
                status = MessageStatus.SCHEDULED,
                lastError = null
            ),
            isEdit = true
        )
        val label = updated.recipientName.ifBlank {
            updated.recipientAddress.ifBlank { updated.platform.displayName }
        }
        repository.appendLog(
            messageId = updated.id,
            recipientLabel = label,
            platform = updated.platform,
            eventType = LogEventType.SCHEDULE_CHANGED,
            details = "Rescheduled to ${DateTimeUtils.formatDateTime(newScheduledAtMillis, newTimezoneId)}"
        )

        val registration = alarmScheduler.scheduleAlarm(
            messageId = updated.id,
            requestCode = updated.scheduleRequestCode,
            triggerAtMillis = updated.scheduledAtMillis
        )

        return if (registration.registered) {
            ScheduleResult.Success(updated, registration.isExact, registration.error)
        } else {
            val reason = registration.error ?: "Failed to register rescheduled alarm."
            repository.updateStatusAtomically(
                messageId = updated.id,
                expectedStatuses = listOf(MessageStatus.SCHEDULED),
                newStatus = MessageStatus.FAILED,
                eventType = LogEventType.FAILED,
                details = reason,
                lastError = reason
            )
            ScheduleResult.Failure(reason)
        }
    }

    suspend fun cancelSchedule(message: ScheduledMessage): Boolean {
        alarmScheduler.cancelAlarm(message.id, message.scheduleRequestCode)
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(MessageAlarmReceiver.uniqueWorkNameFor(message.id))

        return repository.updateStatusAtomically(
            messageId = message.id,
            expectedStatuses = listOf(
                MessageStatus.SCHEDULED,
                MessageStatus.TRIGGERED,
                MessageStatus.PENDING_ACTION
            ),
            newStatus = MessageStatus.CANCELLED,
            eventType = LogEventType.CANCELLED,
            details = "Schedule cancelled by user."
        )
    }

    suspend fun deleteMessage(message: ScheduledMessage) {
        alarmScheduler.cancelAlarm(message.id, message.scheduleRequestCode)
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(MessageAlarmReceiver.uniqueWorkNameFor(message.id))
        repository.deleteMessage(message.id)
    }

    suspend fun scheduleNextRepeatIfConfigured(completedMessage: ScheduledMessage) {
        if (completedMessage.repeatRule == RepeatRule.NONE) return
        val nextAt = DateTimeUtils.computeNextOccurrence(
            currentScheduledMillis = completedMessage.scheduledAtMillis,
            repeatRule = completedMessage.repeatRule,
            customIntervalDays = completedMessage.repeatIntervalDays,
            zoneId = completedMessage.timezoneId
        ) ?: return

        val now = System.currentTimeMillis()
        val safeNextAt = if (nextAt <= now + 5_000L) now + 60_000L else nextAt
        val nextMessage = completedMessage.copy(
            id = 0L,
            scheduleRequestCode = 0,
            scheduledAtMillis = safeNextAt,
            status = MessageStatus.SCHEDULED,
            createdAtMillis = now,
            updatedAtMillis = now,
            lastError = null
        )
        scheduleMessage(nextMessage, isEdit = false)
    }
}
