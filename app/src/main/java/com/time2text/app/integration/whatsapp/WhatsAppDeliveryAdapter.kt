package com.time2text.app.integration.whatsapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.integration.AdapterCapability
import com.time2text.app.integration.DeliveryLaunchResult
import com.time2text.app.integration.MessageDeliveryAdapter
import com.time2text.app.integration.isPackageInstalled

class WhatsAppDeliveryAdapter : MessageDeliveryAdapter {

    override val platform: MessagingPlatform = MessagingPlatform.WHATSAPP

    override val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
        DeliveryMode.USER_CONFIRMATION_REQUIRED
    )

    override val defaultMode: DeliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED

    private fun installedWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        return when {
            pm.isPackageInstalled("com.whatsapp") -> "com.whatsapp"
            pm.isPackageInstalled("com.whatsapp.w4b") -> "com.whatsapp.w4b"
            else -> null
        }
    }

    override fun checkCapability(context: Context): AdapterCapability {
        val pkg = installedWhatsAppPackage(context)
        return if (pkg != null) {
            AdapterCapability(
                isAvailable = true,
                statusMessage = "WhatsApp installed — opens prepared chat for your confirmation.",
                requiresUserConfirmation = true
            )
        } else {
            AdapterCapability(
                isAvailable = false,
                statusMessage = "WhatsApp is not installed on this device. Install WhatsApp or choose another platform.",
                requiresUserConfirmation = true
            )
        }
    }

    override fun explainBehavior(mode: DeliveryMode): String {
        return "At the scheduled time, TIME2TEXT alerts you and opens WhatsApp with your recipient and message pre-filled. You must tap Send inside WhatsApp—personal WhatsApp accounts do not allow silent automatic sending."
    }

    override fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent? {
        val pkg = installedWhatsAppPackage(context) ?: return null
        val digits = message.recipientAddress.filter { it.isDigit() }
        val encodedText = Uri.encode(message.messageBody)
        val uri = if (digits.isNotEmpty()) {
            Uri.parse("https://wa.me/$digits?text=$encodedText")
        } else {
            Uri.parse("whatsapp://send?text=$encodedText")
        }
        return Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    override fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult {
        val intent = prepareLaunchIntent(context, message)
            ?: return DeliveryLaunchResult.Unavailable(
                "WhatsApp is not installed on this device."
            )
        return runCatching {
            context.startActivity(intent)
            DeliveryLaunchResult.OpenedExternalApp(
                appName = "WhatsApp",
                requiresSendConfirmation = true
            )
        }.getOrElse { error ->
            DeliveryLaunchResult.Failed(error.localizedMessage ?: "Unable to open WhatsApp.")
        }
    }
}
