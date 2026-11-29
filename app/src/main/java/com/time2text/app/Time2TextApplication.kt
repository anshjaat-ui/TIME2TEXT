package com.time2text.app

import android.app.Application
import android.content.Context
import com.time2text.app.core.notifications.NotificationHelper
import com.time2text.app.core.scheduler.AlarmScheduler
import com.time2text.app.core.scheduler.MessageScheduler
import com.time2text.app.core.scheduler.ScheduleRecoveryManager
import com.time2text.app.data.local.Time2TextDatabase
import com.time2text.app.data.local.UserPreferencesRepository
import com.time2text.app.data.repository.RoomMessageRepository
import com.time2text.app.domain.repository.MessageRepository
import com.time2text.app.integration.DeliveryAdapterRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: Time2TextDatabase by lazy { Time2TextDatabase.create(appContext) }

    val messageRepository: MessageRepository by lazy {
        RoomMessageRepository(
            database = database,
            messageDao = database.scheduledMessageDao(),
            templateDao = database.messageTemplateDao(),
            logDao = database.deliveryLogDao()
        )
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(appContext)
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(appContext)
    }

    val messageScheduler: MessageScheduler by lazy {
        MessageScheduler(
            context = appContext,
            repository = messageRepository,
            alarmScheduler = alarmScheduler
        )
    }

    val recoveryManager: ScheduleRecoveryManager by lazy {
        ScheduleRecoveryManager(
            context = appContext,
            repository = messageRepository,
            alarmScheduler = alarmScheduler,
            notificationHelper = notificationHelper
        )
    }

    val adapterRegistry: DeliveryAdapterRegistry by lazy {
        DeliveryAdapterRegistry()
    }
}

class Time2TextApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createChannels()

        appScope.launch {
            container.messageRepository.ensureBuiltInTemplatesSeeded()
            val prefs = container.preferencesRepository.preferencesFlow.first()
            container.recoveryManager.reconcileSchedules(
                reason = "app_start",
                notificationsEnabled = prefs.notificationsEnabled
            )
        }
    }
}
