package com.time2text.app.feature.create

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.time2text.app.core.common.ContactPickerHelper
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.designsystem.PlatformBadge
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.core.designsystem.platformVisuals
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMessageScreen(
    viewModel: CreateMessageViewModel,
    editMessageId: Long,
    templateId: Long,
    duplicateFromId: Long,
    onNavigateToScheduled: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(editMessageId, templateId, duplicateFromId) {
        if (editMessageId > 0L || templateId > 0L || duplicateFromId > 0L) {
            viewModel.initializeArgs(editMessageId, templateId, duplicateFromId)
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    var showTemplateSheet by remember { mutableStateOf(false) }
    var showContactsRationale by remember { mutableStateOf(false) }
    var showNotificationRationale by remember { mutableStateOf(false) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            ContactPickerHelper.readContactFromUri(context, uri)?.let { picked ->
                viewModel.applyPickedContact(picked)
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactPickerLauncher.launch(null)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.confirmSchedule()
    }

    val quickEmojis = remember { listOf("🎂", "❤️", "🎉", "✨", "🙏", "😊", "⏰", "💐") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (state.editingMessageId != null) "Edit Scheduled Message" else "Create Message",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("create_screen_title")
                    )
                    Text(
                        text = "Compose offline & trigger right on time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.editingMessageId != null) {
                    TextButton(onClick = onNavigateBack) {
                        Text("Cancel")
                    }
                }
            }

            if (state.draftSavedBanner) {
                PremiumCard(
                    containerColor = Time2TextColors.SuccessSoft,
                    borderColor = Time2TextColors.Success.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = "Draft saved locally. You can finish scheduling anytime from the Drafts tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.DarkNavy
                    )
                }
            }

            // SECTION A — PLATFORM
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("A. Messaging Platform")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MessagingPlatform.entries.forEach { platform ->
                        val selected = state.platform == platform
                        val (icon, tint, softBg) = platformVisuals(platform)
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectPlatform(platform) },
                            label = { Text(platform.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = softBg,
                                selectedLabelColor = tint
                            ),
                            modifier = Modifier.testTag("platform_chip_${platform.name.lowercase()}")
                        )
                    }
                }
                state.capability?.let { cap ->
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (cap.isAvailable) Time2TextColors.SurfaceMuted else Time2TextColors.WarningSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cap.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cap.isAvailable) Time2TextColors.SecondaryText else Time2TextColors.DarkNavy,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // SECTION B — RECIPIENT
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("B. Recipient")
                    TextButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_CONTACTS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                contactPickerLauncher.launch(null)
                            } else {
                                showContactsRationale = true
                            }
                        },
                        modifier = Modifier.testTag("pick_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Contacts,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Contact")
                    }
                }

                OutlinedTextField(
                    value = state.recipientName,
                    onValueChange = viewModel::updateRecipientName,
                    label = { Text("Recipient name") },
                    placeholder = { Text("e.g. Sarah Johnson") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recipient_name_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.recipientAddress,
                    onValueChange = viewModel::updateRecipientAddress,
                    label = { Text(state.platform.recipientLabel) },
                    placeholder = { Text(state.platform.recipientHint) },
                    isError = state.validation.recipientError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recipient_address_input")
                )

                if (state.validation.recipientError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.validation.recipientError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.Error
                    )
                }

                if (state.platform == MessagingPlatform.EMAIL) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.emailSubject,
                        onValueChange = viewModel::updateEmailSubject,
                        label = { Text("Email subject (optional)") },
                        placeholder = { Text("e.g. Happy Birthday!") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.recipientName.isNotBlank() || state.recipientAddress.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sending to: ${state.recipientName.ifBlank { state.recipientAddress }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PlatformBadge(platform = state.platform, compact = true)
                        }
                    }
                }
            }

            // SECTION C — MESSAGE EDITOR
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("C. Message")
                    Row {
                        TextButton(
                            onClick = { showTemplateSheet = true },
                            modifier = Modifier.testTag("choose_template_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesomeMosaic,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Templates")
                        }
                        if (state.messageBody.isNotEmpty()) {
                            IconButton(onClick = viewModel::clearMessageBody) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear message"
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = state.messageBody,
                    onValueChange = viewModel::updateMessageBody,
                    label = { Text("Write your message") },
                    placeholder = { Text("Happy Birthday! Wishing you an amazing year ahead...") },
                    minLines = 4,
                    maxLines = 8,
                    isError = state.validation.messageError != null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_body_input")
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickEmojis.forEach { emoji ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Time2TextColors.SurfaceMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.appendEmoji(emoji) }
                            ) {
                                Text(
                                    text = emoji,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${state.messageBody.length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.validation.messageError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.validation.messageError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.Error
                    )
                }
            }

            // SECTION D — SCHEDULING
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("D. Date, Time & Repeat")
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("date_picker_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateTimeUtils.formatShortDate(state.scheduledAtMillis, state.timezoneId))
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("time_picker_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateTimeUtils.formatTime(state.scheduledAtMillis, state.timezoneId))
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    onClick = { showTimezoneDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Public,
                                contentDescription = null,
                                tint = Time2TextColors.PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = DateTimeUtils.formatTimezoneShort(state.timezoneId),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = Time2TextColors.PrimaryBlue
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatRule.entries.forEach { rule ->
                        FilterChip(
                            selected = state.repeatRule == rule,
                            onClick = { viewModel.updateRepeatRule(rule) },
                            label = { Text(rule.displayName) }
                        )
                    }
                }

                if (state.repeatRule == RepeatRule.CUSTOM_DAYS) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Repeat every", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(
                            onClick = { viewModel.updateRepeatIntervalDays(state.repeatIntervalDays - 1) },
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("-") }
                        Text(
                            text = "${state.repeatIntervalDays} day(s)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(
                            onClick = { viewModel.updateRepeatIntervalDays(state.repeatIntervalDays + 1) },
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("+") }
                    }
                }

                if (state.validation.scheduleError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.validation.scheduleError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.Error
                    )
                }
            }

            // SECTION E — DELIVERY MODE
            PremiumCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("E. Delivery Method")
                Spacer(Modifier.height(8.dp))
                state.supportedModes.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.selectDeliveryMode(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.deliveryMode == mode,
                            onClick = { viewModel.selectDeliveryMode(mode) }
                        )
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Time2TextColors.PrimaryBlueSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.deliveryExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.DarkNavy,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::saveAsDraft,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("save_draft_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Draft")
                }

                Button(
                    onClick = viewModel::openPreviewIfValid,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("review_schedule_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Review & Schedule", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val initialUtcMillis = state.selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.updateDate(pickedDate)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time Picker Dialog
    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.selectedTime.hour,
            initialMinute = state.selectedTime.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    // Timezone Dialog
    if (showTimezoneDialog) {
        AlertDialog(
            onDismissRequest = { showTimezoneDialog = false },
            title = { Text("Select Timezone") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DateTimeUtils.popularTimezones().forEach { zone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateTimezone(zone)
                                    showTimezoneDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.timezoneId == zone,
                                onClick = {
                                    viewModel.updateTimezone(zone)
                                    showTimezoneDialog = false
                                }
                            )
                            Text(DateTimeUtils.formatTimezoneShort(zone), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimezoneDialog = false }) { Text("Close") }
            }
        )
    }

    // Template Picker Bottom Sheet
    if (showTemplateSheet) {
        TemplatePickerBottomSheet(
            templates = templates,
            onSelectTemplate = { tpl ->
                viewModel.applyTemplate(tpl)
                showTemplateSheet = false
            },
            onDismiss = { showTemplateSheet = false }
        )
    }

    // Contacts Rationale Dialog
    if (showContactsRationale) {
        AlertDialog(
            onDismissRequest = { showContactsRationale = false },
            title = { Text("Contacts Access") },
            text = {
                Text("TIME2TEXT only reads the single contact you pick to fill their name, phone number, or email. Contacts are never uploaded anywhere.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContactsRationale = false
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showContactsRationale = false }) { Text("Enter Manually") }
            }
        )
    }

    // Notification Permission Rationale Dialog (Android 13+)
    if (showNotificationRationale) {
        AlertDialog(
            onDismissRequest = { showNotificationRationale = false },
            title = { Text("Enable Scheduled Alerts") },
            text = {
                Text("TIME2TEXT uses notifications to deliver your scheduled reminders and notify you when a WhatsApp, SMS, Telegram, or Email message is ready to send.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.confirmSchedule()
                        }
                    }
                ) { Text("Allow & Schedule") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationRationale = false
                        viewModel.confirmSchedule()
                    }
                ) { Text("Schedule Without Alerts") }
            }
        )
    }

    // Preview & Confirm Dialog
    if (state.showPreviewDialog) {
        PreviewConfirmationDialog(
            state = state,
            onConfirmSchedule = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    showNotificationRationale = true
                } else {
                    viewModel.confirmSchedule()
                }
            },
            onEditMessage = viewModel::dismissPreview,
            onCancel = {
                viewModel.dismissPreview()
                onNavigateBack()
            }
        )
    }

    // Success Dialog
    state.scheduledSuccessMessage?.let { saved ->
        ScheduleSuccessDialog(
            message = saved,
            exactAlarmWarning = state.exactAlarmWarning,
            onViewScheduled = {
                viewModel.resetComposerAfterSuccess()
                onNavigateToScheduled()
            },
            onCreateAnother = {
                viewModel.resetComposerAfterSuccess()
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Time2TextColors.DarkNavy
    )
}
