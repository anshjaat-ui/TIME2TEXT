package com.time2text.app.integration

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage

data class AdapterCapability(
    val isAvailable: Boolean,
    val statusMessage: String,
    val requiresUserConfirmation: Boolean
)

sealed interface DeliveryLaunchResult {
    data class OpenedExternalApp(
        val appName: String,
        val requiresSendConfirmation: Boolean
    ) : DeliveryLaunchResult

    data class ExecutedLocally(val summary: String) : DeliveryLaunchResult
    data class Unavailable(val reason: String) : DeliveryLaunchResult
    data class Failed(val reason: String) : DeliveryLaunchResult
}

interface MessageDeliveryAdapter {
    val platform: MessagingPlatform
    val supportedModes: List<DeliveryMode>
    val defaultMode: DeliveryMode

    fun checkCapability(context: Context): AdapterCapability
    fun explainBehavior(mode: DeliveryMode): String
    fun prepareLaunchIntent(context: Context, message: ScheduledMessage): Intent?
    fun launchOrExecute(context: Context, message: ScheduledMessage): DeliveryLaunchResult
}

internal fun PackageManager.isPackageInstalled(packageName: String): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            getPackageInfo(packageName, 0)
        }
        true
    }.getOrDefault(false)
}
