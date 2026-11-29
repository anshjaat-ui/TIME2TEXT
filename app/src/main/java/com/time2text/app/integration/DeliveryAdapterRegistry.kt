package com.time2text.app.integration

import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.integration.email.EmailDeliveryAdapter
import com.time2text.app.integration.reminder.ReminderDeliveryAdapter
import com.time2text.app.integration.sms.SmsDeliveryAdapter
import com.time2text.app.integration.telegram.TelegramDeliveryAdapter
import com.time2text.app.integration.whatsapp.WhatsAppDeliveryAdapter

class DeliveryAdapterRegistry(
    private val whatsAppAdapter: WhatsAppDeliveryAdapter = WhatsAppDeliveryAdapter(),
    private val smsAdapter: SmsDeliveryAdapter = SmsDeliveryAdapter(),
    private val telegramAdapter: TelegramDeliveryAdapter = TelegramDeliveryAdapter(),
    private val emailAdapter: EmailDeliveryAdapter = EmailDeliveryAdapter(),
    private val reminderAdapter: ReminderDeliveryAdapter = ReminderDeliveryAdapter()
) {
    fun adapterFor(platform: MessagingPlatform): MessageDeliveryAdapter {
        return when (platform) {
            MessagingPlatform.WHATSAPP -> whatsAppAdapter
            MessagingPlatform.SMS -> smsAdapter
            MessagingPlatform.TELEGRAM -> telegramAdapter
            MessagingPlatform.EMAIL -> emailAdapter
            MessagingPlatform.INTERNAL_REMINDER -> reminderAdapter
        }
    }
}
