package com.time2text.app.integration.telegram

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

class TelegramDeliveryAdapter : MessageDeliveryAdapter {

    override val platform: MessagingPlatform = MessagingPlatform.TELEGRAM

    override val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
        DeliveryMode.USER_CONFIRMATION_REQUIRED
    )

    override val defaultMode: DeliveryMode = DeliveryMode.OPEN_EXTERNAL_APP_PREPARE

    private fun installedTelegramPackage(context: Context): String? {
        val pm = context.packageManager
        return when {
            pm.isPackageInstalled("org.telegram.messenger") -> "org.telegram.messenger"
            pm.isPackageInstalled("org.telegram.messenger.web") -> "org.telegram.messenger.web"
            else -> null
        }
    }

    override fun checkCapability(context: Context): AdapterCapability {
        val pkg = installedTelegramPackage(context)
        return if (pkg != null) {
            AdapterCapability(
                isAvailable = true,
                statusMessage = "Telegram installed — opens with your prepared message.",
                requiresUserConfirmation = true
            )
        } else {
            AdapterCapability(
                isAvailable = false,
                statusMessage = "Telegram is not installed on this device.",
                requiresUserConfirmation = true
            )
        }
    }

    override fun explainBehavior(mode: DeliveryMode): String {
        return "At the scheduled time, TIME2TEXT opens Telegram with your prepared message text. Confirm or pick the chat inside Telegram and tap Send."
    }

    override fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent? {
        val pkg = installedTelegramPackage(context) ?: return null
        val handle = message.recipientAddress.trim().removePrefix("@")
        val encodedText = Uri.encode(message.messageBody)

        return if (handle.isNotEmpty() && !handle.all { it.isDigit() || it == '+' }) {
            Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$handle&text=$encodedText")).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message.messageBody)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    override fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult {
        val intent = prepareLaunchIntent(context, message)
            ?: return DeliveryLaunchResult.Unavailable("Telegram is not installed on this device.")
        return runCatching {
            context.startActivity(intent)
            DeliveryLaunchResult.OpenedExternalApp(
                appName = "Telegram",
                requiresSendConfirmation = true
            )
        }.getOrElse {
            // Fallback to tg://msg?text= if resolve failed
            runCatching {
                val pkg = installedTelegramPackage(context)
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("tg://msg?text=${Uri.encode(message.messageBody)}")
                ).apply {
                    if (pkg != null) setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                DeliveryLaunchResult.OpenedExternalApp("Telegram", requiresSendConfirmation = true)
            }.getOrElse { err ->
                DeliveryLaunchResult.Failed(err.localizedMessage ?: "Unable to open Telegram.")
            }
        }
    }
}
