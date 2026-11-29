package com.time2text.app.data.repository

import androidx.room.withTransaction
import com.time2text.app.data.local.DatabaseSeeder
import com.time2text.app.data.local.DeliveryLogDao
import com.time2text.app.data.local.DeliveryLogEntity
import com.time2text.app.data.local.MessageTemplateDao
import com.time2text.app.data.local.MessageTemplateEntity
import com.time2text.app.data.local.ScheduledMessageDao
import com.time2text.app.data.local.ScheduledMessageEntity
import com.time2text.app.data.local.Time2TextDatabase
import com.time2text.app.domain.model.DashboardStats
import com.time2text.app.domain.model.DeliveryLog
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.model.TemplateCategory
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

class RoomMessageRepository(
    private val database: Time2TextDatabase,
    private val messageDao: ScheduledMessageDao,
    private val templateDao: MessageTemplateDao,
    private val logDao: DeliveryLogDao
) : MessageRepository {

    override fun observeAllMessages(): Flow<List<ScheduledMessage>> =
        messageDao.observeAllMessages().map { list -> list.map { it.toDomain() } }

    override fun observeUpcomingMessages(): Flow<List<ScheduledMessage>> =
        messageDao.observeUpcomingMessages().map { list -> list.map { it.toDomain() } }

    override fun observeDashboardStats(): Flow<DashboardStats> =
        messageDao.observeAllMessages().map { list ->
            DashboardStats(
                totalScheduled = list.count { it.status != MessageStatus.DRAFT },
                delivered = list.count { it.status == MessageStatus.DELIVERED_CONFIRMED },
                pending = list.count {
                    it.status == MessageStatus.SCHEDULED ||
                        it.status == MessageStatus.TRIGGERED ||
                        it.status == MessageStatus.PENDING_ACTION ||
                        it.status == MessageStatus.EXTERNAL_OPENED
                },
                failed = list.count { it.status == MessageStatus.FAILED || it.status == MessageStatus.MISSED }
            )
        }

    override fun observeMessageById(id: Long): Flow<ScheduledMessage?> =
        messageDao.observeById(id).map { it?.toDomain() }

    override fun observeAllTemplates(): Flow<List<MessageTemplate>> =
        templateDao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    override fun observeAllLogs(): Flow<List<DeliveryLog>> =
        logDao.observeAllLogs().map { list -> list.map { it.toDomain() } }

    override fun observeLogsForMessage(messageId: Long): Flow<List<DeliveryLog>> =
        logDao.observeLogsForMessage(messageId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMessageById(id: Long): ScheduledMessage? =
        messageDao.getById(id)?.toDomain()

    override suspend fun getActiveScheduledMessagesOnce(): List<ScheduledMessage> =
        messageDao.getActiveScheduledMessagesOnce().map { it.toDomain() }

    override suspend fun saveMessage(message: ScheduledMessage, isEdit: Boolean): ScheduledMessage {
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val reqCode = if (message.scheduleRequestCode != 0) {
                message.scheduleRequestCode
            } else {
                generateUniqueRequestCode(now)
            }
            val entity = ScheduledMessageEntity.fromDomain(
                message.copy(
                    scheduleRequestCode = reqCode,
                    updatedAtMillis = now
                )
            )
            val savedId = if (isEdit && message.id > 0L) {
                messageDao.update(entity)
                message.id
            } else {
                messageDao.insert(entity.copy(id = 0L, createdAt = now, updatedAt = now))
            }

            val label = message.recipientName.ifBlank {
                message.recipientAddress.ifBlank { message.platform.displayName }
            }
            val eventType = if (isEdit) LogEventType.EDITED else LogEventType.CREATED
            val detailText = when (message.status) {
                MessageStatus.DRAFT -> "Saved as draft for ${message.platform.displayName}"
                MessageStatus.SCHEDULED -> if (isEdit) {
                    "Updated schedule for ${message.platform.displayName}"
                } else {
                    "Scheduled via ${message.platform.displayName} (${message.deliveryMode.shortLabel})"
                }
                else -> "Updated message (${message.status.displayName})"
            }
            logDao.insert(
                DeliveryLogEntity(
                    messageId = savedId,
                    recipientLabel = label,
                    platform = message.platform,
                    eventType = eventType,
                    timestamp = now,
                    details = detailText
                )
            )

            entity.copy(id = savedId).toDomain()
        }
    }

    override suspend fun updateStatusAtomically(
        messageId: Long,
        expectedStatuses: List<MessageStatus>,
        newStatus: MessageStatus,
        eventType: LogEventType,
        details: String,
        lastError: String?
    ): Boolean {
        return database.withTransaction {
            val existing = messageDao.getById(messageId) ?: return@withTransaction false
            val now = System.currentTimeMillis()
            val rows = messageDao.updateStatusIfExpected(
                id = messageId,
                expectedStatuses = expectedStatuses,
                newStatus = newStatus,
                updatedAt = now,
                lastError = lastError
            )
            if (rows > 0) {
                val label = existing.recipientName.ifBlank {
                    existing.recipientAddress.ifBlank { existing.platform.displayName }
                }
                logDao.insert(
                    DeliveryLogEntity(
                        messageId = messageId,
                        recipientLabel = label,
                        platform = existing.platform,
                        eventType = eventType,
                        timestamp = now,
                        details = details
                    )
                )
                true
            } else {
                false
            }
        }
    }

    override suspend fun appendLog(
        messageId: Long,
        recipientLabel: String,
        platform: MessagingPlatform,
        eventType: LogEventType,
        details: String
    ) {
        logDao.insert(
            DeliveryLogEntity(
                messageId = messageId,
                recipientLabel = recipientLabel,
                platform = platform,
                eventType = eventType,
                timestamp = System.currentTimeMillis(),
                details = details
            )
        )
    }

    override suspend fun deleteMessage(messageId: Long) {
        database.withTransaction {
            val existing = messageDao.getById(messageId)
            messageDao.deleteById(messageId)
            if (existing != null) {
                val label = existing.recipientName.ifBlank {
                    existing.recipientAddress.ifBlank { existing.platform.displayName }
                }
                logDao.insert(
                    DeliveryLogEntity(
                        messageId = messageId,
                        recipientLabel = label,
                        platform = existing.platform,
                        eventType = LogEventType.CANCELLED,
                        timestamp = System.currentTimeMillis(),
                        details = "Message deleted from schedule list"
                    )
                )
            }
        }
    }

    override suspend fun ensureBuiltInTemplatesSeeded() {
        if (templateDao.countBuiltInTemplates() == 0) {
            templateDao.insertAll(DatabaseSeeder.defaultBuiltInTemplates())
        }
    }

    override suspend fun saveTemplate(template: MessageTemplate): Long {
        val entity = MessageTemplateEntity.fromDomain(template)
        return if (template.id > 0L) {
            templateDao.update(entity)
            template.id
        } else {
            templateDao.insert(entity)
        }
    }

    override suspend fun deleteCustomTemplate(templateId: Long) {
        templateDao.deleteById(templateId)
    }

    override suspend fun clearAllUserData() {
        database.withTransaction {
            messageDao.deleteAll()
            logDao.deleteAll()
            templateDao.deleteCustomTemplates()
        }
    }

    override suspend fun exportBackupJson(): String {
        val messages = messageDao.getAllMessagesOnce()
        val templates = templateDao.getAllTemplatesOnce().filter { !it.isBuiltIn }
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val messagesArray = JSONArray()
        messages.forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("recipientName", msg.recipientName)
                    put("recipientAddress", msg.recipientAddress)
                    put("emailSubject", msg.emailSubject)
                    put("messageBody", msg.messageBody)
                    put("platform", msg.platform.name)
                    put("scheduledAt", msg.scheduledAt)
                    put("timezoneId", msg.timezoneId)
                    put("status", msg.status.name)
                    put("deliveryMode", msg.deliveryMode.name)
                    put("repeatRule", msg.repeatRule.name)
                    put("repeatIntervalDays", msg.repeatIntervalDays)
                    put("createdAt", msg.createdAt)
                    put("updatedAt", msg.updatedAt)
                }
            )
        }
        root.put("messages", messagesArray)

        val templatesArray = JSONArray()
        templates.forEach { tpl ->
            templatesArray.put(
                JSONObject().apply {
                    put("title", tpl.title)
                    put("category", tpl.category.name)
                    put("messageBody", tpl.messageBody)
                    put("createdAt", tpl.createdAt)
                }
            )
        }
        root.put("customTemplates", templatesArray)
        return root.toString(2)
    }

    override suspend fun importBackupJson(json: String): Int {
        val root = JSONObject(json)
        val messagesArray = root.optJSONArray("messages") ?: JSONArray()
        val templatesArray = root.optJSONArray("customTemplates") ?: JSONArray()
        var importedCount = 0

        database.withTransaction {
            val now = System.currentTimeMillis()
            for (i in 0 until messagesArray.length()) {
                val obj = messagesArray.getJSONObject(i)
                val platform = runCatching {
                    MessagingPlatform.valueOf(obj.getString("platform"))
                }.getOrDefault(MessagingPlatform.INTERNAL_REMINDER)
                val rawStatus = runCatching {
                    MessageStatus.valueOf(obj.getString("status"))
                }.getOrDefault(MessageStatus.DRAFT)
                val deliveryMode = runCatching {
                    DeliveryMode.valueOf(obj.getString("deliveryMode"))
                }.getOrDefault(DeliveryMode.OPEN_EXTERNAL_APP_PREPARE)
                val repeatRule = runCatching {
                    RepeatRule.valueOf(obj.getString("repeatRule"))
                }.getOrDefault(RepeatRule.NONE)

                val scheduledAt = obj.getLong("scheduledAt")
                val safeStatus = if (rawStatus == MessageStatus.SCHEDULED && scheduledAt <= now) {
                    MessageStatus.MISSED
                } else {
                    rawStatus
                }

                val entity = ScheduledMessageEntity(
                    scheduleRequestCode = generateUniqueRequestCode(now + i),
                    recipientName = obj.optString("recipientName", ""),
                    recipientAddress = obj.optString("recipientAddress", ""),
                    emailSubject = obj.optString("emailSubject", ""),
                    messageBody = obj.optString("messageBody", ""),
                    platform = platform,
                    scheduledAt = scheduledAt,
                    timezoneId = obj.optString("timezoneId", java.time.ZoneId.systemDefault().id),
                    status = safeStatus,
                    deliveryMode = deliveryMode,
                    repeatRule = repeatRule,
                    repeatIntervalDays = obj.optInt("repeatIntervalDays", 1).coerceAtLeast(1),
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = now
                )
                messageDao.insert(entity)
                importedCount++
            }

            for (i in 0 until templatesArray.length()) {
                val obj = templatesArray.getJSONObject(i)
                val category = runCatching {
                    TemplateCategory.valueOf(obj.optString("category", TemplateCategory.CUSTOM.name))
                }.getOrDefault(TemplateCategory.CUSTOM)
                templateDao.insert(
                    MessageTemplateEntity(
                        title = obj.optString("title", "Imported Template"),
                        category = category,
                        messageBody = obj.optString("messageBody", ""),
                        isBuiltIn = false,
                        createdAt = obj.optLong("createdAt", now)
                    )
                )
            }
        }
        return importedCount
    }

    private fun generateUniqueRequestCode(seed: Long): Int {
        val raw = ((seed xor (seed ushr 16)) and 0x7FFFFFFFL).toInt()
        return if (raw <= 0) abs(raw) + 1001 else raw
    }
}
