package com.time2text.app.domain.repository

import com.time2text.app.domain.model.DashboardStats
import com.time2text.app.domain.model.DeliveryLog
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.ScheduledMessage
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun observeAllMessages(): Flow<List<ScheduledMessage>>
    fun observeUpcomingMessages(): Flow<List<ScheduledMessage>>
    fun observeDashboardStats(): Flow<DashboardStats>
    fun observeMessageById(id: Long): Flow<ScheduledMessage?>
    fun observeAllTemplates(): Flow<List<MessageTemplate>>
    fun observeAllLogs(): Flow<List<DeliveryLog>>
    fun observeLogsForMessage(messageId: Long): Flow<List<DeliveryLog>>

    suspend fun getMessageById(id: Long): ScheduledMessage?
    suspend fun getActiveScheduledMessagesOnce(): List<ScheduledMessage>

    suspend fun saveMessage(message: ScheduledMessage, isEdit: Boolean): ScheduledMessage
    suspend fun updateStatusAtomically(
        messageId: Long,
        expectedStatuses: List<MessageStatus>,
        newStatus: MessageStatus,
        eventType: LogEventType,
        details: String,
        lastError: String? = null
    ): Boolean

    suspend fun appendLog(
        messageId: Long,
        recipientLabel: String,
        platform: com.time2text.app.domain.model.MessagingPlatform,
        eventType: LogEventType,
        details: String
    )

    suspend fun deleteMessage(messageId: Long)
    suspend fun ensureBuiltInTemplatesSeeded()
    suspend fun saveTemplate(template: MessageTemplate): Long
    suspend fun deleteCustomTemplate(templateId: Long)

    suspend fun clearAllUserData()
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(json: String): Int
}
