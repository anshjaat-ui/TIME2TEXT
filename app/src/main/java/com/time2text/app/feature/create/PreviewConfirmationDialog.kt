package com.time2text.app.feature.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.designsystem.PlatformBadge
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage

@Composable
fun PreviewConfirmationDialog(
    state: CreateMessageUiState,
    onConfirmSchedule: () -> Unit,
    onEditMessage: () -> Unit,
    onCancel: () -> Unit
) {
    val recipient = state.recipientName.ifBlank {
        state.recipientAddress.ifBlank { state.platform.displayName }
    }
    Dialog(onDismissRequest = onEditMessage) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Confirm Schedule",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PlatformBadge(platform = state.platform, compact = true)
                }

                if (state.validation.duplicateWarning != null) {
                    PremiumCard(
                        containerColor = Time2TextColors.WarningSoft,
                        borderColor = Time2TextColors.Warning.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = Time2TextColors.Warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = state.validation.duplicateWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = Time2TextColors.DarkNavy
                            )
                        }
                    }
                }

                PreviewRow("Recipient", recipient)
                if (state.recipientAddress.isNotBlank() && state.recipientAddress != recipient) {
                    PreviewRow("Address", state.recipientAddress)
                }
                PreviewRow("Date", DateTimeUtils.formatDate(state.scheduledAtMillis, state.timezoneId))
                PreviewRow("Time", DateTimeUtils.formatTime(state.scheduledAtMillis, state.timezoneId))
                PreviewRow("Timezone", DateTimeUtils.formatTimezoneShort(state.timezoneId))
                PreviewRow("Delivery Mode", state.deliveryMode.title)

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "Message",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PremiumCard(
                    containerColor = MaterialTheme.colorScheme.background,
                    borderColor = MaterialTheme.colorScheme.outline
                ) {
                    if (state.platform == MessagingPlatform.EMAIL && state.emailSubject.isNotBlank()) {
                        Text(
                            text = "Subject: ${state.emailSubject}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = state.messageBody.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                PremiumCard(
                    containerColor = Time2TextColors.PrimaryBlueSoft,
                    borderColor = Time2TextColors.PrimaryBlue.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = state.deliveryExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.DarkNavy
                    )
                }

                if (state.submissionError != null) {
                    Text(
                        text = state.submissionError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.Error
                    )
                }

                Button(
                    onClick = onConfirmSchedule,
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_schedule_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Confirm Schedule", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditMessage,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("preview_edit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Edit Message")
                    }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("preview_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ScheduleSuccessDialog(
    message: ScheduledMessage,
    exactAlarmWarning: String?,
    onViewScheduled: () -> Unit,
    onCreateAnother: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onViewScheduled,
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Scheduled",
                tint = Time2TextColors.Success,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Message Scheduled!",
                modifier = Modifier.testTag("schedule_success_title")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Saved for ${DateTimeUtils.formatDateTime(message.scheduledAtMillis, message.timezoneId)} via ${message.platform.displayName}."
                )
                if (!exactAlarmWarning.isNullOrBlank()) {
                    Text(
                        text = exactAlarmWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = Time2TextColors.Warning
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewScheduled,
                modifier = Modifier.testTag("success_view_scheduled_button")
            ) {
                Text("View Scheduled")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCreateAnother,
                modifier = Modifier.testTag("success_create_another_button")
            ) {
                Text("Create Another")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerBottomSheet(
    templates: List<MessageTemplate>,
    onSelectTemplate: (MessageTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose a Template",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(380.dp)
            ) {
                items(templates, key = { it.id }) { tpl ->
                    PremiumCard(
                        onClick = { onSelectTemplate(tpl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${tpl.category.displayName} • ${tpl.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Time2TextColors.PrimaryBlue
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tpl.messageBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
