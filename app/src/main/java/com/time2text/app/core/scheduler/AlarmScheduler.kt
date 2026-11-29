package com.time2text.app.core.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

data class AlarmRegistrationResult(
    val registered: Boolean,
    val isExact: Boolean,
    val error: String? = null
)

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(
        messageId: Long,
        requestCode: Int,
        triggerAtMillis: Long
    ): AlarmRegistrationResult {
        val manager = alarmManager ?: return AlarmRegistrationResult(
            registered = false,
            isExact = false,
            error = "AlarmManager service unavailable on this device."
        )

        val pendingIntent = buildAlarmPendingIntent(
            messageId = messageId,
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis
        )

        val exactAllowed = canScheduleExactAlarms()
        return if (exactAllowed) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                AlarmRegistrationResult(registered = true, isExact = true)
            } catch (_: SecurityException) {
                scheduleInexactFallback(manager, triggerAtMillis, pendingIntent)
            } catch (e: Exception) {
                AlarmRegistrationResult(
                    registered = false,
                    isExact = false,
                    error = e.localizedMessage ?: "Failed to schedule alarm."
                )
            }
        } else {
            scheduleInexactFallback(manager, triggerAtMillis, pendingIntent)
        }
    }

    private fun scheduleInexactFallback(
        manager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ): AlarmRegistrationResult {
        return try {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            AlarmRegistrationResult(
                registered = true,
                isExact = false,
                error = "Exact alarm permission not granted; scheduled using standard battery-aware window."
            )
        } catch (e: Exception) {
            AlarmRegistrationResult(
                registered = false,
                isExact = false,
                error = e.localizedMessage ?: "Failed to register fallback alarm."
            )
        }
    }

    fun cancelAlarm(messageId: Long, requestCode: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, MessageAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SCHEDULED_MESSAGE
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildAlarmPendingIntent(
        messageId: Long,
        requestCode: Int,
        triggerAtMillis: Long
    ): PendingIntent {
        val intent = Intent(context, MessageAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SCHEDULED_MESSAGE
            putExtra(EXTRA_MESSAGE_ID, messageId)
            putExtra(EXTRA_EXPECTED_TRIGGER_AT, triggerAtMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_TRIGGER_SCHEDULED_MESSAGE = "com.time2text.app.ACTION_TRIGGER_SCHEDULED_MESSAGE"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_EXPECTED_TRIGGER_AT = "extra_expected_trigger_at"
    }
}
