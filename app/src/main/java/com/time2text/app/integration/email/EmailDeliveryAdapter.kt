package com.time2text.app.integration.email

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.integration.AdapterCapability
import com.time2text.app.integration.DeliveryLaunchResult
import com.time2text.app.integration.MessageDeliveryAdapter

class EmailDeliveryAdapter : MessageDeliveryAdapter {

    override val platform: MessagingPlatform = MessagingPlatform.EMAIL

    override val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
        DeliveryMode.USER_CONFIRMATION_REQUIRED
    )

    override val defaultMode: DeliveryMode = DeliveryMode.OPEN_EXTERNAL_APP_PREPARE

    override fun checkCapability(context: Context): AdapterCapability {
        val probe = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        val available = probe.resolveActivity(context.packageManager) != null
        return if (available) {
            AdapterCapability(
                isAvailable = true,
                statusMessage = "Email client detected — opens pre-filled draft for your confirmation.",
                requiresUserConfirmation = true
            )
        } else {
            AdapterCapability(
                isAvailable = false,
                statusMessage = "No email app is configured on this device.",
                requiresUserConfirmation = true
            )
        }
    }

    override fun explainBehavior(mode: DeliveryMode): String {
        return "At the scheduled time, TIME2TEXT alerts you and opens your email app with recipient, subject, and body pre-filled via mailto. Tap Send inside your email app."
    }

    override fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent? {
        val address = message.recipientAddress.trim()
        val subject = message.emailSubject.ifBlank {
            if (message.recipientName.isNotBlank()) "Message for ${message.recipientName}" else "Scheduled Message"
        }
        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(address)}?subject=${Uri.encode(subject)}&body=${Uri.encode(message.messageBody)}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            if (address.isNotEmpty()) putExtra(Intent.EXTRA_EMAIL, arrayOf(address))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message.messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) intent else null
    }

    override fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult {
        val intent = prepareLaunchIntent(context, message)
            ?: return DeliveryLaunchResult.Unavailable("No email app is available on this device.")
        return runCatching {
            context.startActivity(intent)
            DeliveryLaunchResult.OpenedExternalApp(
                appName = "Email",
                requiresSendConfirmation = true
            )
        }.getOrElse { error ->
            DeliveryLaunchResult.Failed(error.localizedMessage ?: "Unable to open email app.")
        }
    }
}
