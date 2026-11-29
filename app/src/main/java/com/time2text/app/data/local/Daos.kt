package com.time2text.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.time2text.app.domain.model.MessageStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledMessageDao {

    @Query("SELECT * FROM scheduled_messages ORDER BY scheduledAt ASC")
    fun observeAllMessages(): Flow<List<ScheduledMessageEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE status IN ('SCHEDULED', 'TRIGGERED') ORDER BY scheduledAt ASC")
    fun observeUpcomingMessages(): Flow<List<ScheduledMessageEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE id = :id")
    suspend fun getById(id: Long): ScheduledMessageEntity?

    @Query("SELECT * FROM scheduled_messages WHERE id = :id")
    fun observeById(id: Long): Flow<ScheduledMessageEntity?>

    @Query("SELECT * FROM scheduled_messages WHERE status IN ('SCHEDULED', 'TRIGGERED') ORDER BY scheduledAt ASC")
    suspend fun getActiveScheduledMessagesOnce(): List<ScheduledMessageEntity>

    @Query("SELECT * FROM scheduled_messages ORDER BY scheduledAt ASC")
    suspend fun getAllMessagesOnce(): List<ScheduledMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScheduledMessageEntity): Long

    @Update
    suspend fun update(entity: ScheduledMessageEntity)

    @Query(
        """
        UPDATE scheduled_messages
        SET status = :newStatus, updatedAt = :updatedAt, lastError = :lastError
        WHERE id = :id AND status IN (:expectedStatuses)
        """
    )
    suspend fun updateStatusIfExpected(
        id: Long,
        expectedStatuses: List<MessageStatus>,
        newStatus: MessageStatus,
        updatedAt: Long,
        lastError: String?
    ): Int

    @Query("DELETE FROM scheduled_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scheduled_messages")
    suspend fun deleteAll()
}

@Dao
interface MessageTemplateDao {

    @Query("SELECT * FROM message_templates ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observeAllTemplates(): Flow<List<MessageTemplateEntity>>

    @Query("SELECT * FROM message_templates ORDER BY isBuiltIn DESC, createdAt DESC")
    suspend fun getAllTemplatesOnce(): List<MessageTemplateEntity>

    @Query("SELECT COUNT(*) FROM message_templates WHERE isBuiltIn = 1")
    suspend fun countBuiltInTemplates(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MessageTemplateEntity>)

    @Update
    suspend fun update(entity: MessageTemplateEntity)

    @Query("DELETE FROM message_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM message_templates WHERE isBuiltIn = 0")
    suspend fun deleteCustomTemplates()
}

@Dao
interface DeliveryLogDao {

    @Query("SELECT * FROM delivery_logs ORDER BY timestamp DESC")
    fun observeAllLogs(): Flow<List<DeliveryLogEntity>>

    @Query("SELECT * FROM delivery_logs WHERE messageId = :messageId ORDER BY timestamp DESC")
    fun observeLogsForMessage(messageId: Long): Flow<List<DeliveryLogEntity>>

    @Query("SELECT * FROM delivery_logs ORDER BY timestamp DESC")
    suspend fun getAllLogsOnce(): List<DeliveryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DeliveryLogEntity): Long

    @Query("DELETE FROM delivery_logs")
    suspend fun deleteAll()
}
