package com.time2text.app

import android.Manifest
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.time2text.app.core.notifications.NotificationHelper
import com.time2text.app.core.scheduler.AlarmScheduler
import com.time2text.app.core.scheduler.DeliveryWorker
import com.time2text.app.core.scheduler.MessageScheduler
import com.time2text.app.core.scheduler.ScheduleRecoveryManager
import com.time2text.app.data.local.Time2TextDatabase
import com.time2text.app.data.repository.RoomMessageRepository
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.integration.DeliveryAdapterRegistry
import com.time2text.app.integration.DeliveryLaunchResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Time2TextIntegrationRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: Time2TextDatabase
    private lateinit var repository: RoomMessageRepository
    private lateinit var scheduler: MessageScheduler

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        db = Room.inMemoryDatabaseBuilder(context, Time2TextDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomMessageRepository(
            database = db,
            messageDao = db.scheduledMessageDao(),
            templateDao = db.messageTemplateDao(),
            logDao = db.deliveryLogDao()
        )
        scheduler = MessageScheduler(
            context = context,
            repository = repository,
            alarmScheduler = AlarmScheduler(context)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `save edit cancel and atomic duplicate prevention work end to end`() = runTest {
        val future = System.currentTimeMillis() + 3_600_000L
        val msg = ScheduledMessage(
            recipientName = "Alex",
            recipientAddress = "+15550001111",
            messageBody = "Happy Birthday!",
            platform = MessagingPlatform.WHATSAPP,
            scheduledAtMillis = future,
            timezoneId = "UTC",
            status = MessageStatus.SCHEDULED,
            deliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED,
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis()
        )

        val saved = repository.saveMessage(msg, isEdit = false)
        assertTrue(saved.id > 0L)

        // First atomic claim succeeds, duplicate claim fails!
        val firstClaim = repository.updateStatusAtomically(
            messageId = saved.id,
            expectedStatuses = listOf(MessageStatus.SCHEDULED),
            newStatus = MessageStatus.TRIGGERED,
            eventType = LogEventType.ALARM_TRIGGERED,
            details = "First trigger"
        )
        val duplicateClaim = repository.updateStatusAtomically(
            messageId = saved.id,
            expectedStatuses = listOf(MessageStatus.SCHEDULED),
            newStatus = MessageStatus.TRIGGERED,
            eventType = LogEventType.ALARM_TRIGGERED,
            details = "Duplicate trigger"
        )
        assertTrue(firstClaim)
        assertFalse(duplicateClaim)

        // Cancel transitions TRIGGERED -> CANCELLED
        val cancelled = scheduler.cancelSchedule(saved)
        assertTrue(cancelled)
        assertEquals(MessageStatus.CANCELLED, repository.getMessageById(saved.id)?.status)

        val logs = repository.observeLogsForMessage(saved.id).first()
        assertEquals(3, logs.size) // CREATED, ALARM_TRIGGERED, CANCELLED
    }

    @Test
    fun `delivery worker executes internal reminder and refuses stale missed schedule`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Time2TextApplication>()
        val appRepo = app.container.messageRepository

        val now = System.currentTimeMillis()

        // 1. Without POST_NOTIFICATIONS granted, worker honestly sets PENDING_ACTION
        val deniedReminder = appRepo.saveMessage(
            ScheduledMessage(
                recipientName = "Denied Test",
                recipientAddress = "",
                messageBody = "Permission check",
                platform = MessagingPlatform.INTERNAL_REMINDER,
                scheduledAtMillis = now - 5_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.INTERNAL_NOTIFICATION,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )
        TestListenableWorkerBuilder<DeliveryWorker>(app)
            .setInputData(workDataOf(DeliveryWorker.KEY_MESSAGE_ID to deniedReminder.id))
            .build()
            .doWork()
        assertEquals(MessageStatus.PENDING_ACTION, appRepo.getMessageById(deniedReminder.id)?.status)

        // 2. With POST_NOTIFICATIONS granted, worker delivers reminder cleanly
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val dueReminder = appRepo.saveMessage(
            ScheduledMessage(
                recipientName = "Standup",
                recipientAddress = "",
                messageBody = "Time for team sync",
                platform = MessagingPlatform.INTERNAL_REMINDER,
                scheduledAtMillis = now - 10_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.INTERNAL_NOTIFICATION,
                repeatRule = RepeatRule.NONE,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )

        val worker = TestListenableWorkerBuilder<DeliveryWorker>(app)
            .setInputData(workDataOf(DeliveryWorker.KEY_MESSAGE_ID to dueReminder.id))
            .build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(MessageStatus.DELIVERED_CONFIRMED, appRepo.getMessageById(dueReminder.id)?.status)

        // 3. Stale message (> 30 min old) must be marked MISSED
        val staleMsg = appRepo.saveMessage(
            ScheduledMessage(
                recipientName = "Old Friend",
                recipientAddress = "+15551112222",
                messageBody = "Too late message",
                platform = MessagingPlatform.SMS,
                scheduledAtMillis = now - 45 * 60_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )
        TestListenableWorkerBuilder<DeliveryWorker>(app)
            .setInputData(workDataOf(DeliveryWorker.KEY_MESSAGE_ID to staleMsg.id))
            .build()
            .doWork()
        assertEquals(MessageStatus.MISSED, appRepo.getMessageById(staleMsg.id)?.status)
    }

    @Test
    fun `recovery manager restores future schedule and marks past schedule missed`() = runTest {
        val now = System.currentTimeMillis()
        val futureMsg = repository.saveMessage(
            ScheduledMessage(
                recipientName = "Future",
                recipientAddress = "",
                messageBody = "Hello",
                platform = MessagingPlatform.INTERNAL_REMINDER,
                scheduledAtMillis = now + 3_600_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.INTERNAL_NOTIFICATION,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )
        val pastMsg = repository.saveMessage(
            ScheduledMessage(
                recipientName = "Past",
                recipientAddress = "",
                messageBody = "Old",
                platform = MessagingPlatform.INTERNAL_REMINDER,
                scheduledAtMillis = now - 10 * 60_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.INTERNAL_NOTIFICATION,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )

        val recovery = ScheduleRecoveryManager(
            context = context,
            repository = repository,
            alarmScheduler = AlarmScheduler(context),
            notificationHelper = NotificationHelper(context)
        )
        recovery.reconcileSchedules(reason = "device_reboot", notificationsEnabled = false)

        assertEquals(MessageStatus.SCHEDULED, repository.getMessageById(futureMsg.id)?.status)
        assertEquals(MessageStatus.MISSED, repository.getMessageById(pastMsg.id)?.status)
        val futureLogs = repository.observeLogsForMessage(futureMsg.id).first()
        assertTrue(futureLogs.any { it.eventType == LogEventType.RECOVERED })
    }

    @Test
    fun `delivery adapters report honest capabilities and handle missing apps gracefully`() {
        val registry = DeliveryAdapterRegistry()

        val wa = registry.adapterFor(MessagingPlatform.WHATSAPP)
        assertFalse(wa.checkCapability(context).isAvailable)
        assertTrue(wa.explainBehavior(wa.defaultMode).contains("Send inside WhatsApp"))
        val dummyMsg = ScheduledMessage(
            recipientName = "Sam",
            recipientAddress = "+15559876543",
            messageBody = "Hey!",
            platform = MessagingPlatform.WHATSAPP,
            scheduledAtMillis = 0L,
            timezoneId = "UTC",
            status = MessageStatus.PENDING_ACTION,
            deliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        )
        assertTrue(wa.launchOrExecute(context, dummyMsg) is DeliveryLaunchResult.Unavailable)

        val reminder = registry.adapterFor(MessagingPlatform.INTERNAL_REMINDER)
        assertTrue(reminder.checkCapability(context).isAvailable)
        assertTrue(reminder.launchOrExecute(context, dummyMsg) is DeliveryLaunchResult.ExecutedLocally)
    }

    @Test
    fun `json backup export and import roundtrip restores messages`() = runTest {
        val now = System.currentTimeMillis()
        repository.saveMessage(
            ScheduledMessage(
                recipientName = "Jordan",
                recipientAddress = "jordan@example.com",
                emailSubject = "Hello",
                messageBody = "Checking in!",
                platform = MessagingPlatform.EMAIL,
                scheduledAtMillis = now + 7_200_000L,
                timezoneId = "UTC",
                status = MessageStatus.SCHEDULED,
                deliveryMode = DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            isEdit = false
        )
        val json = repository.exportBackupJson()
        repository.clearAllUserData()
        assertEquals(0, repository.observeAllMessages().first().size)

        val imported = repository.importBackupJson(json)
        assertEquals(1, imported)
        val restored = repository.observeAllMessages().first().first()
        assertEquals("Jordan", restored.recipientName)
        assertEquals("Hello", restored.emailSubject)
    }

    @Test
    fun `database migration 1 to 2 preserves existing messages and adds new columns`() {
        val dbName = "migration_test_db"
        context.deleteDatabase(dbName)

        // Create v1 database manually
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS scheduled_messages (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                scheduleRequestCode INTEGER NOT NULL,
                                recipientName TEXT NOT NULL,
                                recipientAddress TEXT NOT NULL,
                                messageBody TEXT NOT NULL,
                                platform TEXT NOT NULL,
                                scheduledAt INTEGER NOT NULL,
                                timezoneId TEXT NOT NULL,
                                status TEXT NOT NULL,
                                deliveryMode TEXT NOT NULL,
                                repeatRule TEXT NOT NULL,
                                createdAt INTEGER NOT NULL,
                                updatedAt INTEGER NOT NULL,
                                lastError TEXT
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO scheduled_messages
                            (scheduleRequestCode, recipientName, recipientAddress, messageBody, platform, scheduledAt, timezoneId, status, deliveryMode, repeatRule, createdAt, updatedAt, lastError)
                            VALUES (42, 'Mom', '+15552223333', 'Love you!', 'SMS', 1900000000000, 'UTC', 'SCHEDULED', 'OPEN_EXTERNAL_APP_PREPARE', 'NONE', 1700000000000, 1700000000000, NULL)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) = Unit
                })
                .build()
        )
        val writable = v1Helper.writableDatabase
        Time2TextDatabase.MIGRATION_1_2.migrate(writable)

        val cursor = writable.query("SELECT recipientName, emailSubject, repeatIntervalDays FROM scheduled_messages")
        assertTrue(cursor.moveToFirst())
        assertEquals("Mom", cursor.getString(0))
        assertEquals("", cursor.getString(1))
        assertEquals(1, cursor.getInt(2))
        cursor.close()
        v1Helper.close()
        context.deleteDatabase(dbName)
    }
}
