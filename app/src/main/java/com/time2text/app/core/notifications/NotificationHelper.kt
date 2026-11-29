package com.time2text.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.time2text.app.domain.model.ScheduledMessage

object NotificationConstants {
    const val CHANNEL_REMINDERS = "time2text_reminders"
    const val CHANNEL_ACTIONS = "time2text_actions"
    const val CHANNEL_MISSED = "time2text_missed"

    const val EXTRA_ACTION_MESSAGE_ID = "extra_action_message_id"
    const val EXTRA_AUTO_LAUNCH_EXTERNAL = "extra_auto_launch_external"
}

class NotificationHelper(private val context: Context) {

    fun createChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val remindersChannel = NotificationChannel(
            NotificationConstants.CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
        }

        val actionsChannel = NotificationChannel(
            NotificationConstants.CHANNEL_ACTIONS,
            context.getString(R.string.notification_channel_actions_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_actions_desc)
        }

        val missedChannel = NotificationChannel(
            NotificationConstants.CHANNEL_MISSED,
            context.getString(R.string.notification_channel_missed_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_missed_desc)
        }

        manager.createNotificationChannels(listOf(remindersChannel, actionsChannel, missedChannel))
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showInternalReminderNotification(message: ScheduledMessage): Boolean {
        if (!hasNotificationPermission()) return false
        createChannels()

        val title = if (message.recipientName.isNotBlank()) {
            "Reminder • ${message.recipientName}"
        } else {
            "Scheduled Reminder"
        }

        val tapIntent = buildMainActivityPendingIntent(
            messageId = message.id,
            autoLaunch = false,
            requestCodeOffset = 10_000
        )

        val notification = NotificationCompat.Builder(context, NotificationConstants.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message.messageBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.messageBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        return safeNotify(message.id.toInt() + 1000, notification)
    }

    fun showExternalActionNotification(message: ScheduledMessage): Boolean {
        if (!hasNotificationPermission()) return false
        createChannels()

        val recipient = message.recipientName.ifBlank {
            message.recipientAddress.ifBlank { message.platform.displayName }
        }
        val title = "Ready to send via ${message.platform.displayName}"
        val subtitle = "To $recipient: ${message.messageBody}"

        val openReviewIntent = buildMainActivityPendingIntent(
            messageId = message.id,
            autoLaunch = false,
            requestCodeOffset = 20_000
        )
        val openExternalAppIntent = buildMainActivityPendingIntent(
            messageId = message.id,
            autoLaunch = true,
            requestCodeOffset = 30_000
        )

        val notification = NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ACTIONS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("To $recipient\n\n${message.messageBody}\n\nTap to open ${message.platform.displayName} and confirm sending.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openReviewIntent)
            .addAction(
                0,
                "Open ${message.platform.displayName}",
                openExternalAppIntent
            )
            .build()

        return safeNotify(message.id.toInt() + 2000, notification)
    }

    fun showMissedScheduleNotification(message: ScheduledMessage): Boolean {
        if (!hasNotificationPermission()) return false
        createChannels()

        val recipient = message.recipientName.ifBlank {
            message.recipientAddress.ifBlank { message.platform.displayName }
        }
        val tapIntent = buildMainActivityPendingIntent(
            messageId = message.id,
            autoLaunch = false,
            requestCodeOffset = 40_000
        )

        val notification = NotificationCompat.Builder(context, NotificationConstants.CHANNEL_MISSED)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Missed scheduled ${message.platform.displayName}")
            .setContentText("Message for $recipient passed its scheduled time. Tap to reschedule or send now.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        return safeNotify(message.id.toInt() + 3000, notification)
    }

    private fun buildMainActivityPendingIntent(
        messageId: Long,
        autoLaunch: Boolean,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationConstants.EXTRA_ACTION_MESSAGE_ID, messageId)
            putExtra(NotificationConstants.EXTRA_AUTO_LAUNCH_EXTERNAL, autoLaunch)
        }
        return PendingIntent.getActivity(
            context,
            (messageId.toInt() and 0xFFFF) + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun safeNotify(notificationId: Int, notification: android.app.Notification): Boolean {
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
