package com.time2text.app.integration.reminder

import android.content.Context
import android.content.Intent
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.integration.AdapterCapability
import com.time2text.app.integration.DeliveryLaunchResult
import com.time2text.app.integration.MessageDeliveryAdapter

class ReminderDeliveryAdapter : MessageDeliveryAdapter {

    override val platform: MessagingPlatform = MessagingPlatform.INTERNAL_REMINDER

    override val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.INTERNAL_NOTIFICATION,
        DeliveryMode.AUTOMATIC_LOCAL_ACTION
    )

    override val defaultMode: DeliveryMode = DeliveryMode.INTERNAL_NOTIFICATION

    override fun checkCapability(context: Context): AdapterCapability {
        return AdapterCapability(
            isAvailable = true,
            statusMessage = "100% local & offline — fires automatically via Android notifications.",
            requiresUserConfirmation = false
        )
    }

    override fun explainBehavior(mode: DeliveryMode): String {
        return "Fully local and offline. At the scheduled time, TIME2TEXT automatically triggers a local notification displaying your saved message—no internet or external app required."
    }

    override fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent? = null

    override fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult {
        return DeliveryLaunchResult.ExecutedLocally(
            summary = "Local reminder notification displayed."
        )
    }
}
