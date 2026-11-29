package com.time2text.app.domain.model

enum class MessagingPlatform(
    val displayName: String,
    val recipientLabel: String,
    val recipientHint: String,
    val requiresRecipientAddress: Boolean
) {
    WHATSAPP(
        displayName = "WhatsApp",
        recipientLabel = "Phone number",
        recipientHint = "e.g. +1 555 234 5678",
        requiresRecipientAddress = true
    ),
    SMS(
        displayName = "SMS",
        recipientLabel = "Phone number",
        recipientHint = "e.g. +1 555 234 5678",
        requiresRecipientAddress = true
    ),
    TELEGRAM(
        displayName = "Telegram",
        recipientLabel = "Username or phone (optional)",
        recipientHint = "e.g. @username or leave blank to pick in app",
        requiresRecipientAddress = false
    ),
    EMAIL(
        displayName = "Email",
        recipientLabel = "Email address",
        recipientHint = "e.g. alex@example.com",
        requiresRecipientAddress = true
    ),
    INTERNAL_REMINDER(
        displayName = "Reminder",
        recipientLabel = "Label or person (optional)",
        recipientHint = "e.g. Mom, Team standup",
        requiresRecipientAddress = false
    )
}

enum class MessageStatus(val displayName: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    PENDING_ACTION("Action Required"),
    TRIGGERED("Triggered"),
    EXTERNAL_OPENED("App Opened"),
    DELIVERED_CONFIRMED("Delivered"),
    MISSED("Missed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    val isTerminal: Boolean
        get() = this == DELIVERED_CONFIRMED || this == CANCELLED || this == FAILED

    val isActiveUpcoming: Boolean
        get() = this == SCHEDULED || this == TRIGGERED
}

enum class DeliveryMode(
    val title: String,
    val shortLabel: String
) {
    OPEN_EXTERNAL_APP_PREPARE(
        title = "Open app with prepared message",
        shortLabel = "Prepared in app"
    ),
    USER_CONFIRMATION_REQUIRED(
        title = "Notify & require send confirmation",
        shortLabel = "Confirm to send"
    ),
    INTERNAL_NOTIFICATION(
        title = "Local notification reminder",
        shortLabel = "Local reminder"
    ),
    AUTOMATIC_LOCAL_ACTION(
        title = "Automatic local notification",
        shortLabel = "Auto local alert"
    )
}

enum class RepeatRule(val displayName: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM_DAYS("Every N days")
}

enum class LogEventType(val displayName: String) {
    CREATED("Message Created"),
    EDITED("Message Edited"),
    SCHEDULE_CHANGED("Schedule Changed"),
    ALARM_TRIGGERED("Alarm Triggered"),
    NOTIFICATION_POSTED("Notification Posted"),
    EXTERNAL_APP_OPENED("External App Opened"),
    USER_CONFIRMED_SEND("User Confirmed Action"),
    DELIVERY_CONFIRMED("Delivery Confirmed"),
    MISSED("Schedule Missed"),
    FAILED("Delivery Failed"),
    CANCELLED("Schedule Cancelled"),
    RECOVERED("Schedule Recovered")
}

enum class TemplateCategory(val displayName: String) {
    BIRTHDAY("Birthday Wishes"),
    ANNIVERSARY("Anniversary Wishes"),
    GOOD_MORNING("Good Morning"),
    GOOD_NIGHT("Good Night"),
    CONGRATULATIONS("Congratulations"),
    THANK_YOU("Thank You"),
    FESTIVAL("Festival Greetings"),
    EXAM_WISHES("Exam Wishes"),
    IMPORTANT_REMINDERS("Important Reminders"),
    CUSTOM("Custom Messages")
}

enum class ThemePreference(val displayName: String) {
    LIGHT("Premium Light"),
    SYSTEM("Follow System"),
    DARK("Dark Mode")
}
