package com.time2text.app.core.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf

class MessageAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_TRIGGER_SCHEDULED_MESSAGE) return
        val messageId = intent.getLongExtra(AlarmScheduler.EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return
        val expectedTriggerAt = intent.getLongExtra(AlarmScheduler.EXTRA_EXPECTED_TRIGGER_AT, 0L)

        val workRequest = OneTimeWorkRequestBuilder<DeliveryWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(
                workDataOf(
                    DeliveryWorker.KEY_MESSAGE_ID to messageId,
                    DeliveryWorker.KEY_EXPECTED_TRIGGER_AT to expectedTriggerAt
                )
            )
            .build()

        // ExistingWorkPolicy.KEEP guarantees duplicate broadcasts cannot trigger duplicate deliveries
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            uniqueWorkNameFor(messageId),
            ExistingWorkPolicy.KEEP,
            workRequest
        )
    }

    companion object {
        fun uniqueWorkNameFor(messageId: Long): String = "delivery_message_$messageId"
    }
}
