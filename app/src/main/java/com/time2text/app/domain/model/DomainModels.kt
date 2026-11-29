package com.time2text.app.domain.model

data class ScheduledMessage(
    val id: Long = 0L,
    val scheduleRequestCode: Int = 0,
    val recipientName: String,
    val recipientAddress: String,
    val emailSubject: String = "",
    val messageBody: String,
    val platform: MessagingPlatform,
    val scheduledAtMillis: Long,
    val timezoneId: String,
    val status: MessageStatus,
    val deliveryMode: DeliveryMode,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val repeatIntervalDays: Int = 1,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastError: String? = null
)

data class MessageTemplate(
    val id: Long = 0L,
    val title: String,
    val category: TemplateCategory,
    val messageBody: String,
    val isBuiltIn: Boolean = false,
    val createdAtMillis: Long
)

data class DeliveryLog(
    val id: Long = 0L,
    val messageId: Long,
    val recipientLabel: String,
    val platform: MessagingPlatform,
    val eventType: LogEventType,
    val timestampMillis: Long,
    val details: String
)

data class DashboardStats(
    val totalScheduled: Int = 0,
    val delivered: Int = 0,
    val pending: Int = 0,
    val failed: Int = 0
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val defaultTimezoneId: String = java.time.ZoneId.systemDefault().id,
    val notificationsEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.LIGHT
)
