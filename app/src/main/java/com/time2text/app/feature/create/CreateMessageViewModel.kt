package com.time2text.app.feature.create

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.common.PickedContact
import com.time2text.app.core.common.ValidationResult
import com.time2text.app.core.common.ValidationUtils
import com.time2text.app.core.scheduler.MessageScheduler
import com.time2text.app.core.scheduler.ScheduleResult
import com.time2text.app.data.local.UserPreferencesRepository
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.repository.MessageRepository
import com.time2text.app.integration.AdapterCapability
import com.time2text.app.integration.DeliveryAdapterRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class CreateMessageUiState(
    val editingMessageId: Long? = null,
    val originalRequestCode: Int = 0,
    val originalCreatedAt: Long = 0L,
    val platform: MessagingPlatform = MessagingPlatform.WHATSAPP,
    val recipientName: String = "",
    val recipientAddress: String = "",
    val emailSubject: String = "",
    val messageBody: String = "",
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTime: LocalTime = LocalTime.now().plusHours(1).withSecond(0).withNano(0),
    val timezoneId: String = ZoneId.systemDefault().id,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val repeatIntervalDays: Int = 2,
    val deliveryMode: DeliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED,
    val supportedModes: List<DeliveryMode> = listOf(
        DeliveryMode.OPEN_EXTERNAL_APP_PREPARE,
        DeliveryMode.USER_CONFIRMATION_REQUIRED
    ),
    val deliveryExplanation: String = "",
    val capability: AdapterCapability? = null,
    val validation: ValidationResult = ValidationResult(isValid = true),
    val showPreviewDialog: Boolean = false,
    val isSubmitting: Boolean = false,
    val submissionError: String? = null,
    val scheduledSuccessMessage: ScheduledMessage? = null,
    val exactAlarmWarning: String? = null,
    val draftSavedBanner: Boolean = false
) {
    val scheduledAtMillis: Long
        get() = DateTimeUtils.toEpochMillis(selectedDate, selectedTime, timezoneId)
}

class CreateMessageViewModel(
    private val appContext: Context,
    private val repository: MessageRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val scheduler: MessageScheduler,
    private val adapterRegistry: DeliveryAdapterRegistry
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateMessageUiState())
    val uiState: StateFlow<CreateMessageUiState> = _uiState.asStateFlow()

    val templates: StateFlow<List<MessageTemplate>> = repository.observeAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private var existingMessages: List<ScheduledMessage> = emptyList()

    init {
        viewModelScope.launch {
            repository.observeAllMessages().collect { list ->
                existingMessages = list
            }
        }
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            _uiState.update { current ->
                if (current.editingMessageId == null) {
                    val zone = DateTimeUtils.safeZoneId(prefs.defaultTimezoneId)
                    val defaultDateTime = java.time.ZonedDateTime.now(zone).plusHours(1).withSecond(0).withNano(0)
                    current.copy(
                        timezoneId = prefs.defaultTimezoneId,
                        selectedDate = defaultDateTime.toLocalDate(),
                        selectedTime = defaultDateTime.toLocalTime()
                    )
                } else {
                    current
                }
            }
            refreshPlatformMetadata(_uiState.value.platform)
        }
    }

    fun initializeArgs(editMessageId: Long, templateId: Long, duplicateFromId: Long) {
        viewModelScope.launch {
            if (editMessageId > 0L) {
                val msg = repository.getMessageById(editMessageId)
                if (msg != null) {
                    val adapter = adapterRegistry.adapterFor(msg.platform)
                    _uiState.update {
                        it.copy(
                            editingMessageId = msg.id,
                            originalRequestCode = msg.scheduleRequestCode,
                            originalCreatedAt = msg.createdAtMillis,
                            platform = msg.platform,
                            recipientName = msg.recipientName,
                            recipientAddress = msg.recipientAddress,
                            emailSubject = msg.emailSubject,
                            messageBody = msg.messageBody,
                            selectedDate = DateTimeUtils.toLocalDate(msg.scheduledAtMillis, msg.timezoneId),
                            selectedTime = DateTimeUtils.toLocalTime(msg.scheduledAtMillis, msg.timezoneId),
                            timezoneId = msg.timezoneId,
                            repeatRule = msg.repeatRule,
                            repeatIntervalDays = msg.repeatIntervalDays,
                            deliveryMode = msg.deliveryMode,
                            supportedModes = adapter.supportedModes,
                            deliveryExplanation = adapter.explainBehavior(msg.deliveryMode),
                            capability = adapter.checkCapability(appContext)
                        )
                    }
                }
            } else if (duplicateFromId > 0L) {
                val msg = repository.getMessageById(duplicateFromId)
                if (msg != null) {
                    val adapter = adapterRegistry.adapterFor(msg.platform)
                    val futureMillis = maxOf(
                        msg.scheduledAtMillis,
                        System.currentTimeMillis() + 3_600_000L
                    )
                    _uiState.update {
                        it.copy(
                            editingMessageId = null,
                            platform = msg.platform,
                            recipientName = msg.recipientName,
                            recipientAddress = msg.recipientAddress,
                            emailSubject = msg.emailSubject,
                            messageBody = msg.messageBody,
                            selectedDate = DateTimeUtils.toLocalDate(futureMillis, msg.timezoneId),
                            selectedTime = DateTimeUtils.toLocalTime(futureMillis, msg.timezoneId),
                            timezoneId = msg.timezoneId,
                            repeatRule = msg.repeatRule,
                            repeatIntervalDays = msg.repeatIntervalDays,
                            deliveryMode = msg.deliveryMode,
                            supportedModes = adapter.supportedModes,
                            deliveryExplanation = adapter.explainBehavior(msg.deliveryMode),
                            capability = adapter.checkCapability(appContext)
                        )
                    }
                }
            } else if (templateId > 0L) {
                val template = templates.value.firstOrNull { it.id == templateId }
                    ?: repository.observeAllTemplates().first().firstOrNull { it.id == templateId }
                if (template != null) {
                    _uiState.update { it.copy(messageBody = template.messageBody) }
                }
            }
        }
    }

    fun selectPlatform(platform: MessagingPlatform) {
        refreshPlatformMetadata(platform)
    }

    private fun refreshPlatformMetadata(platform: MessagingPlatform) {
        val adapter = adapterRegistry.adapterFor(platform)
        val capability = adapter.checkCapability(appContext)
        _uiState.update { state ->
            val nextMode = if (state.deliveryMode in adapter.supportedModes) {
                state.deliveryMode
            } else {
                adapter.defaultMode
            }
            state.copy(
                platform = platform,
                supportedModes = adapter.supportedModes,
                deliveryMode = nextMode,
                deliveryExplanation = adapter.explainBehavior(nextMode),
                capability = capability,
                validation = ValidationResult(isValid = true),
                submissionError = null
            )
        }
    }

    fun updateRecipientName(value: String) {
        _uiState.update {
            it.copy(
                recipientName = value,
                validation = it.validation.copy(recipientError = null),
                draftSavedBanner = false
            )
        }
    }

    fun updateRecipientAddress(value: String) {
        _uiState.update {
            it.copy(
                recipientAddress = value,
                validation = it.validation.copy(recipientError = null),
                draftSavedBanner = false
            )
        }
    }

    fun updateEmailSubject(value: String) {
        _uiState.update { it.copy(emailSubject = value, draftSavedBanner = false) }
    }

    fun applyPickedContact(contact: PickedContact) {
        _uiState.update { state ->
            val address = when (state.platform) {
                MessagingPlatform.EMAIL -> contact.email.orEmpty()
                MessagingPlatform.WHATSAPP, MessagingPlatform.SMS -> contact.phoneNumber.orEmpty()
                MessagingPlatform.TELEGRAM -> contact.phoneNumber ?: state.recipientAddress
                MessagingPlatform.INTERNAL_REMINDER -> contact.phoneNumber ?: contact.email.orEmpty()
            }
            state.copy(
                recipientName = contact.displayName.ifBlank { state.recipientName },
                recipientAddress = address.ifBlank { state.recipientAddress },
                validation = state.validation.copy(recipientError = null)
            )
        }
    }

    fun updateMessageBody(value: String) {
        _uiState.update {
            it.copy(
                messageBody = value,
                validation = it.validation.copy(messageError = null),
                draftSavedBanner = false
            )
        }
    }

    fun appendEmoji(emoji: String) {
        _uiState.update { state ->
            val separator = if (state.messageBody.isEmpty() || state.messageBody.endsWith(" ")) "" else " "
            state.copy(
                messageBody = state.messageBody + separator + emoji,
                validation = state.validation.copy(messageError = null)
            )
        }
    }

    fun clearMessageBody() {
        _uiState.update { it.copy(messageBody = "", draftSavedBanner = false) }
    }

    fun applyTemplate(template: MessageTemplate) {
        _uiState.update {
            it.copy(
                messageBody = template.messageBody,
                validation = it.validation.copy(messageError = null)
            )
        }
    }

    fun updateDate(date: LocalDate) {
        _uiState.update {
            it.copy(
                selectedDate = date,
                validation = it.validation.copy(scheduleError = null),
                draftSavedBanner = false
            )
        }
    }

    fun updateTime(time: LocalTime) {
        _uiState.update {
            it.copy(
                selectedTime = time.withSecond(0).withNano(0),
                validation = it.validation.copy(scheduleError = null),
                draftSavedBanner = false
            )
        }
    }

    fun updateTimezone(zoneId: String) {
        _uiState.update {
            it.copy(
                timezoneId = zoneId,
                validation = it.validation.copy(scheduleError = null)
            )
        }
    }

    fun updateRepeatRule(rule: RepeatRule) {
        _uiState.update { it.copy(repeatRule = rule) }
    }

    fun updateRepeatIntervalDays(days: Int) {
        _uiState.update { it.copy(repeatIntervalDays = days.coerceIn(1, 365)) }
    }

    fun selectDeliveryMode(mode: DeliveryMode) {
        val adapter = adapterRegistry.adapterFor(_uiState.value.platform)
        if (mode in adapter.supportedModes) {
            _uiState.update {
                it.copy(
                    deliveryMode = mode,
                    deliveryExplanation = adapter.explainBehavior(mode),
                    validation = it.validation.copy(deliveryModeError = null)
                )
            }
        }
    }

    fun openPreviewIfValid() {
        val state = _uiState.value
        val result = ValidationUtils.validateDraftOrSchedule(
            platform = state.platform,
            recipientName = state.recipientName,
            recipientAddress = state.recipientAddress,
            messageBody = state.messageBody,
            scheduledAtMillis = state.scheduledAtMillis,
            deliveryMode = state.deliveryMode,
            supportedModes = state.supportedModes,
            repeatRule = state.repeatRule,
            repeatIntervalDays = state.repeatIntervalDays,
            isDraft = false,
            existingScheduledMessages = existingMessages,
            editingMessageId = state.editingMessageId
        )
        _uiState.update {
            it.copy(
                validation = result,
                showPreviewDialog = result.isValid,
                submissionError = null
            )
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(showPreviewDialog = false, submissionError = null) }
    }

    fun saveAsDraft() {
        val state = _uiState.value
        val result = ValidationUtils.validateDraftOrSchedule(
            platform = state.platform,
            recipientName = state.recipientName,
            recipientAddress = state.recipientAddress,
            messageBody = state.messageBody,
            scheduledAtMillis = state.scheduledAtMillis,
            deliveryMode = state.deliveryMode,
            supportedModes = state.supportedModes,
            repeatRule = state.repeatRule,
            repeatIntervalDays = state.repeatIntervalDays,
            isDraft = true
        )
        if (!result.isValid) {
            _uiState.update { it.copy(validation = result) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submissionError = null) }
            val now = System.currentTimeMillis()
            val draft = buildDomainMessage(state, MessageStatus.DRAFT, now)
            val saved = scheduler.saveDraft(draft, isEdit = state.editingMessageId != null)
            _uiState.update {
                it.copy(
                    editingMessageId = saved.id,
                    originalRequestCode = saved.scheduleRequestCode,
                    originalCreatedAt = saved.createdAtMillis,
                    isSubmitting = false,
                    draftSavedBanner = true
                )
            }
        }
    }

    fun confirmSchedule() {
        val state = _uiState.value
        val result = ValidationUtils.validateDraftOrSchedule(
            platform = state.platform,
            recipientName = state.recipientName,
            recipientAddress = state.recipientAddress,
            messageBody = state.messageBody,
            scheduledAtMillis = state.scheduledAtMillis,
            deliveryMode = state.deliveryMode,
            supportedModes = state.supportedModes,
            repeatRule = state.repeatRule,
            repeatIntervalDays = state.repeatIntervalDays,
            isDraft = false,
            existingScheduledMessages = existingMessages,
            editingMessageId = state.editingMessageId
        )
        if (!result.isValid) {
            _uiState.update { it.copy(validation = result, showPreviewDialog = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submissionError = null) }
            val now = System.currentTimeMillis()
            val message = buildDomainMessage(state, MessageStatus.SCHEDULED, now)
            when (val scheduleResult = scheduler.scheduleMessage(message, isEdit = state.editingMessageId != null)) {
                is ScheduleResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            showPreviewDialog = false,
                            scheduledSuccessMessage = scheduleResult.savedMessage,
                            exactAlarmWarning = scheduleResult.warningMessage
                        )
                    }
                }
                is ScheduleResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submissionError = scheduleResult.reason
                        )
                    }
                }
            }
        }
    }

    fun resetComposerAfterSuccess() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val zone = DateTimeUtils.safeZoneId(prefs.defaultTimezoneId)
            val next = java.time.ZonedDateTime.now(zone).plusHours(1).withSecond(0).withNano(0)
            _uiState.value = CreateMessageUiState(
                timezoneId = prefs.defaultTimezoneId,
                selectedDate = next.toLocalDate(),
                selectedTime = next.toLocalTime()
            )
            refreshPlatformMetadata(MessagingPlatform.WHATSAPP)
        }
    }

    private fun buildDomainMessage(
        state: CreateMessageUiState,
        status: MessageStatus,
        now: Long
    ): ScheduledMessage {
        val sanitizedAddress = if (state.platform == MessagingPlatform.WHATSAPP || state.platform == MessagingPlatform.SMS) {
            ValidationUtils.sanitizePhoneDigits(state.recipientAddress)
        } else {
            state.recipientAddress.trim()
        }
        return ScheduledMessage(
            id = state.editingMessageId ?: 0L,
            scheduleRequestCode = state.originalRequestCode,
            recipientName = state.recipientName.trim(),
            recipientAddress = sanitizedAddress,
            emailSubject = state.emailSubject.trim(),
            messageBody = state.messageBody.trim(),
            platform = state.platform,
            scheduledAtMillis = state.scheduledAtMillis,
            timezoneId = state.timezoneId,
            status = status,
            deliveryMode = state.deliveryMode,
            repeatRule = state.repeatRule,
            repeatIntervalDays = state.repeatIntervalDays,
            createdAtMillis = if (state.originalCreatedAt > 0L) state.originalCreatedAt else now,
            updatedAtMillis = now
        )
    }

    class Factory(
        private val appContext: Context,
        private val repository: MessageRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val scheduler: MessageScheduler,
        private val adapterRegistry: DeliveryAdapterRegistry
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CreateMessageViewModel(
                appContext = appContext,
                repository = repository,
                preferencesRepository = preferencesRepository,
                scheduler = scheduler,
                adapterRegistry = adapterRegistry
            ) as T
        }
    }
}
