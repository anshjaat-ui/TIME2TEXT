package com.time2text.app.integration.sms

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.TelephonyManager
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.integration.AdapterCapability
import com.time2text.app.integration.DeliveryLaunchResult
import com.time2text.app.integration.MessageDeliveryAdapter

class SmsDeliveryAdapter : MessageDeliveryAdapter {

    override val platform: MessagingPlatform = MessagingPlatform.SMS

    override val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
        DeliveryMode.USER_CONFIRMATION_REQUIRED
    )

    override val defaultMode: DeliveryMode = DeliveryMode.OPEN_EXTERNAL_APP_PREPARE

    override fun checkCapability(context: Context): AdapterCapability {
        val pm = context.packageManager
        val hasTelephony = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        val probeIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        val hasSmsApp = probeIntent.resolveActivity(pm) != null

        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val simAbsent = telephonyManager?.simState == TelephonyManager.SIM_STATE_ABSENT

        return when {
            !hasSmsApp -> AdapterCapability(
                isAvailable = false,
                statusMessage = "No SMS messaging app is available on this device.",
                requiresUserConfirmation = true
            )
            !hasTelephony || simAbsent -> AdapterCapability(
                isAvailable = true,
                statusMessage = "SMS composer available, though no active SIM/telephony network was detected.",
                requiresUserConfirmation = true
            )
            else -> AdapterCapability(
                isAvailable = true,
                statusMessage = "Default SMS composer available — opens pre-filled for your confirmation.",
                requiresUserConfirmation = true
            )
        }
    }

    override fun explainBehavior(mode: DeliveryMode): String {
        return "At the scheduled time, TIME2TEXT notifies you and opens your device's SMS app with the recipient and text pre-filled. Tap Send inside your SMS app to send without requiring invasive background SMS permissions."
    }

    override fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent? {
        val cleanPhone = message.recipientAddress.trim()
        val uri = Uri.parse("smsto:${Uri.encode(cleanPhone)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message.messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) intent else null
    }

    override fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult {
        val intent = prepareLaunchIntent(context, message)
            ?: return DeliveryLaunchResult.Unavailable("No SMS app available to open this message.")
        return runCatching {
            context.startActivity(intent)
            DeliveryLaunchResult.OpenedExternalApp(
                appName = "Messages (SMS)",
                requiresSendConfirmation = true
            )
        }.getOrElse { error ->
            DeliveryLaunchResult.Failed(error.localizedMessage ?: "Unable to open SMS app.")
        }
    }
}
