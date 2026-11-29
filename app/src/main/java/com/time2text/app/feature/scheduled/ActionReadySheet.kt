package com.time2text.app.feature.scheduled

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.designsystem.PlatformBadge
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.StatusChip
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailAndActionSheet(
    message: ScheduledMessage,
    deliveryModeExplanation: String,
    onDismiss: () -> Unit,
    onLaunchExternalOrTrigger: (ScheduledMessage) -> Unit,
    onConfirmSent: (ScheduledMessage) -> Unit,
    onEdit: (ScheduledMessage) -> Unit,
    onRescheduleNowPlus10Min: (ScheduledMessage) -> Unit,
    onDuplicate: (ScheduledMessage) -> Unit,
    onCancelSchedule: (ScheduledMessage) -> Unit,
    onDelete: (ScheduledMessage) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recipient = message.recipientName.ifBlank {
        message.recipientAddress.ifBlank { message.platform.displayName }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformBadge(platform = message.platform)
                StatusChip(status = message.status)
            }

            Column {
                Text(
                    text = recipient,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (message.recipientAddress.isNotBlank() && message.recipientAddress != recipient) {
                    Text(
                        text = message.recipientAddress,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PremiumCard(
                containerColor = MaterialTheme.colorScheme.background,
                borderColor = MaterialTheme.colorScheme.outline
            ) {
                if (message.emailSubject.isNotBlank() && message.platform == MessagingPlatform.EMAIL) {
                    Text(
                        text = "Subject: ${message.emailSubject}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = message.messageBody,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailRow("Scheduled", DateTimeUtils.formatDateTime(message.scheduledAtMillis, message.timezoneId))
                DetailRow("Timezone", DateTimeUtils.formatTimezoneShort(message.timezoneId))
                DetailRow("Delivery Mode", message.deliveryMode.title)
                DetailRow(
                    "Repeat",
                    if (message.repeatRule.name == "CUSTOM_DAYS") {
                        "Every ${message.repeatIntervalDays} days"
                    } else {
                        message.repeatRule.displayName
                    }
                )
                if (!message.lastError.isNullOrBlank()) {
                    DetailRow("Note", message.lastError)
                }
            }

            PremiumCard(
                containerColor = Time2TextColors.PrimaryBlueSoft,
                borderColor = Time2TextColors.PrimaryBlue.copy(alpha = 0.2f)
            ) {
                Text(
                    text = deliveryModeExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = Time2TextColors.DarkNavy
                )
            }

            // Primary Delivery / Confirmation CTAs
            if (message.platform != MessagingPlatform.INTERNAL_REMINDER &&
                message.status in listOf(
                    MessageStatus.SCHEDULED,
                    MessageStatus.TRIGGERED,
                    MessageStatus.PENDING_ACTION,
                    MessageStatus.EXTERNAL_OPENED,
                    MessageStatus.MISSED
                )
            ) {
                Button(
                    onClick = { onLaunchExternalOrTrigger(message) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sheet_open_external_app_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Launch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open ${message.platform.displayName} & Prepare Message")
                }

                if (message.status == MessageStatus.EXTERNAL_OPENED || message.status == MessageStatus.PENDING_ACTION) {
                    OutlinedButton(
                        onClick = { onConfirmSent(message) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_confirm_sent_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Time2TextColors.Success
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm I Sent It")
                    }
                }
            } else if (message.platform == MessagingPlatform.INTERNAL_REMINDER &&
                message.status in listOf(MessageStatus.SCHEDULED, MessageStatus.MISSED, MessageStatus.PENDING_ACTION)
            ) {
                Button(
                    onClick = { onLaunchExternalOrTrigger(message) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sheet_trigger_reminder_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Trigger Reminder Notification Now")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Secondary management actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onEdit(message) },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                OutlinedButton(
                    onClick = { onDuplicate(message) },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Duplicate")
                }
            }

            if (message.status == MessageStatus.MISSED || message.status == MessageStatus.FAILED) {
                OutlinedButton(
                    onClick = { onRescheduleNowPlus10Min(message) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quick Reschedule (+10 minutes)")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (message.status == MessageStatus.SCHEDULED || message.status == MessageStatus.PENDING_ACTION) {
                    TextButton(onClick = { onCancelSchedule(message) }) {
                        Icon(
                            Icons.Filled.Cancel,
                            contentDescription = null,
                            tint = Time2TextColors.Warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel Schedule", color = Time2TextColors.Warning)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                TextButton(onClick = { onDelete(message) }) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = Time2TextColors.Error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = Time2TextColors.Error)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
