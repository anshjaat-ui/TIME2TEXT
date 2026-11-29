package com.time2text.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.time2text.app.domain.model.DeliveryLog
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.model.TemplateCategory

@Entity(
    tableName = "scheduled_messages",
    indices = [
        Index(value = ["status"]),
        Index(value = ["scheduledAt"]),
        Index(value = ["platform"])
    ]
)
data class ScheduledMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scheduleRequestCode: Int,
    val recipientName: String,
    val recipientAddress: String,
    val emailSubject: String = "",
    val messageBody: String,
    val platform: MessagingPlatform,
    val scheduledAt: Long,
    val timezoneId: String,
    val status: MessageStatus,
    val deliveryMode: DeliveryMode,
    val repeatRule: RepeatRule,
    val repeatIntervalDays: Int = 1,
    val createdAt: Long,
    val updatedAt: Long,
    val lastError: String? = null
) {
    fun toDomain(): ScheduledMessage = ScheduledMessage(
        id = id,
        scheduleRequestCode = scheduleRequestCode,
        recipientName = recipientName,
        recipientAddress = recipientAddress,
        emailSubject = emailSubject,
        messageBody = messageBody,
        platform = platform,
        scheduledAtMillis = scheduledAt,
        timezoneId = timezoneId,
        status = status,
        deliveryMode = deliveryMode,
        repeatRule = repeatRule,
        repeatIntervalDays = repeatIntervalDays,
        createdAtMillis = createdAt,
        updatedAtMillis = updatedAt,
        lastError = lastError
    )

    companion object {
        fun fromDomain(domain: ScheduledMessage): ScheduledMessageEntity = ScheduledMessageEntity(
            id = domain.id,
            scheduleRequestCode = domain.scheduleRequestCode,
            recipientName = domain.recipientName,
            recipientAddress = domain.recipientAddress,
            emailSubject = domain.emailSubject,
            messageBody = domain.messageBody,
            platform = domain.platform,
            scheduledAt = domain.scheduledAtMillis,
            timezoneId = domain.timezoneId,
            status = domain.status,
            deliveryMode = domain.deliveryMode,
            repeatRule = domain.repeatRule,
            repeatIntervalDays = domain.repeatIntervalDays,
            createdAt = domain.createdAtMillis,
            updatedAt = domain.updatedAtMillis,
            lastError = domain.lastError
        )
    }
}

@Entity(
    tableName = "message_templates",
    indices = [
        Index(value = ["category"])
    ]
)
data class MessageTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: TemplateCategory,
    val messageBody: String,
    val isBuiltIn: Boolean,
    val createdAt: Long
) {
    fun toDomain(): MessageTemplate = MessageTemplate(
        id = id,
        title = title,
        category = category,
        messageBody = messageBody,
        isBuiltIn = isBuiltIn,
        createdAtMillis = createdAt
    )

    companion object {
        fun fromDomain(domain: MessageTemplate): MessageTemplateEntity = MessageTemplateEntity(
            id = domain.id,
            title = domain.title,
            category = domain.category,
            messageBody = domain.messageBody,
            isBuiltIn = domain.isBuiltIn,
            createdAt = domain.createdAtMillis
        )
    }
}

@Entity(
    tableName = "delivery_logs",
    indices = [
        Index(value = ["messageId"]),
        Index(value = ["timestamp"])
    ]
)
data class DeliveryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val messageId: Long,
    val recipientLabel: String,
    val platform: MessagingPlatform,
    val eventType: LogEventType,
    val timestamp: Long,
    val details: String
) {
    fun toDomain(): DeliveryLog = DeliveryLog(
        id = id,
        messageId = messageId,
        recipientLabel = recipientLabel,
        platform = platform,
        eventType = eventType,
        timestampMillis = timestamp,
        details = details
    )

    companion object {
        fun fromDomain(domain: DeliveryLog): DeliveryLogEntity = DeliveryLogEntity(
            id = domain.id,
            messageId = domain.messageId,
            recipientLabel = domain.recipientLabel,
            platform = domain.platform,
            eventType = domain.eventType,
            timestamp = domain.timestampMillis,
            details = domain.details
        )
    }
}
