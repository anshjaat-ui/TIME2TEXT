package com.time2text.app.core.common

import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage

data class ValidationResult(
    val isValid: Boolean,
    val recipientError: String? = null,
    val messageError: String? = null,
    val scheduleError: String? = null,
    val deliveryModeError: String? = null,
    val duplicateWarning: String? = null
)

object ValidationUtils {

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val phoneDigitRegex = Regex("[0-9]")

    fun sanitizePhoneDigits(input: String): String {
        val trimmed = input.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }

    fun isValidPhoneNumber(input: String): Boolean {
        val digitsCount = phoneDigitRegex.findAll(input).count()
        return digitsCount in 7..16
    }

    fun isValidEmail(input: String): Boolean {
        return emailRegex.matches(input.trim())
    }

    fun validateDraftOrSchedule(
        platform: MessagingPlatform,
        recipientName: String,
        recipientAddress: String,
        messageBody: String,
        scheduledAtMillis: Long,
        deliveryMode: DeliveryMode,
        supportedModes: List<DeliveryMode>,
        repeatRule: RepeatRule,
        repeatIntervalDays: Int,
        isDraft: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        existingScheduledMessages: List<ScheduledMessage> = emptyList(),
        editingMessageId: Long? = null
    ): ValidationResult {
        var recipientError: String? = null
        var messageError: String? = null
        var scheduleError: String? = null
        var deliveryModeError: String? = null
        var duplicateWarning: String? = null

        val trimmedName = recipientName.trim()
        val trimmedAddress = recipientAddress.trim()
        val trimmedBody = messageBody.trim()

        if (!isDraft) {
            when (platform) {
                MessagingPlatform.WHATSAPP, MessagingPlatform.SMS -> {
                    if (trimmedAddress.isEmpty()) {
                        recipientError = "Enter a phone number for ${platform.displayName}."
                    } else if (!isValidPhoneNumber(trimmedAddress)) {
                        recipientError = "Enter a valid phone number (7–16 digits, include country code for WhatsApp)."
                    }
                }
                MessagingPlatform.EMAIL -> {
                    if (trimmedAddress.isEmpty()) {
                        recipientError = "Enter a recipient email address."
                    } else if (!isValidEmail(trimmedAddress)) {
                        recipientError = "Enter a valid email address (e.g. alex@example.com)."
                    }
                }
                MessagingPlatform.TELEGRAM -> {
                    if (trimmedName.isEmpty() && trimmedAddress.isEmpty()) {
                        recipientError = "Enter a recipient name or Telegram @username."
                    }
                }
                MessagingPlatform.INTERNAL_REMINDER -> {
                    if (trimmedName.isEmpty() && trimmedBody.isEmpty()) {
                        recipientError = "Add a reminder title/recipient or message."
                    }
                }
            }

            if (trimmedBody.isEmpty()) {
                messageError = "Please write a message before scheduling."
            }

            if (scheduledAtMillis <= nowMillis + 5_000L) {
                scheduleError = "Please choose a future date and time."
            }

            if (repeatRule == RepeatRule.CUSTOM_DAYS && repeatIntervalDays < 1) {
                scheduleError = "Repeat interval must be at least 1 day."
            }

            if (deliveryMode !in supportedModes) {
                deliveryModeError = "Selected delivery mode is not supported for ${platform.displayName}."
            }

            val hasDuplicate = existingScheduledMessages.any { existing ->
                existing.id != editingMessageId &&
                    existing.status.isActiveUpcoming &&
                    existing.platform == platform &&
                    existing.recipientAddress.equals(trimmedAddress, ignoreCase = true) &&
                    existing.messageBody.trim() == trimmedBody &&
                    kotlin.math.abs(existing.scheduledAtMillis - scheduledAtMillis) < 60_000L
            }
            if (hasDuplicate) {
                duplicateWarning = "An identical message for this recipient is already scheduled around this time."
            }
        } else {
            if (trimmedBody.isEmpty() && trimmedName.isEmpty() && trimmedAddress.isEmpty()) {
                messageError = "Write a message or recipient before saving a draft."
            }
        }

        val valid = recipientError == null &&
            messageError == null &&
            scheduleError == null &&
            deliveryModeError == null

        return ValidationResult(
            isValid = valid,
            recipientError = recipientError,
            messageError = messageError,
            scheduleError = scheduleError,
            deliveryModeError = deliveryModeError,
            duplicateWarning = duplicateWarning
        )
    }
}
