package com.time2text.app.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.designsystem.EmptyStateIllustrationCard
import com.time2text.app.core.designsystem.JetBrainsMonoFontFamily
import com.time2text.app.core.designsystem.PlatformBadge
import com.time2text.app.core.designsystem.PlatformIconAvatar
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.StatusChip
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.domain.model.ScheduledMessage

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateMessage: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenScheduledTab: () -> Unit,
    onSelectMessage: (ScheduledMessage) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // A. Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = DateTimeUtils.greetingForNow(state.nowMillis),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("home_greeting")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DateTimeUtils.formatTodayHeader(state.nowMillis),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline
                        )
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Open Settings",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // B. Main CTA + Quick Templates
            item {
                PremiumCard(
                    containerColor = Time2TextColors.DarkNavy,
                    borderColor = Time2TextColors.DarkNavy,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Text(
                        text = "TIME2TEXT",
                        style = MaterialTheme.typography.labelMedium,
                        color = Time2TextColors.PrimaryBlueSoft.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Schedule a thoughtful message ahead of time",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onCreateMessage,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_create_message_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Time2TextColors.PrimaryBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Message", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenTemplates,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_templates_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color.White.copy(alpha = 0.3f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesomeMosaic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Templates")
                        }
                    }
                }
            }

            // Action Required Banner if any message needs send confirmation or was missed
            if (state.actionRequiredMessages.isNotEmpty()) {
                val firstAction = state.actionRequiredMessages.first()
                item {
                    PremiumCard(
                        onClick = { onSelectMessage(firstAction) },
                        containerColor = Time2TextColors.WarningSoft,
                        borderColor = Time2TextColors.Warning.copy(alpha = 0.45f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Action needed",
                                tint = Time2TextColors.Warning
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.actionRequiredMessages.size} message(s) need your attention",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Time2TextColors.DarkNavy
                                )
                                Text(
                                    text = "Tap to open ${firstAction.platform.displayName} or review status",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Time2TextColors.SecondaryText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Time2TextColors.DarkNavy
                            )
                        }
                    }
                }
            }

            // C. Next Scheduled Message Card with live countdown
            state.nextScheduled?.let { next ->
                item {
                    NextScheduledCard(
                        message = next,
                        nowMillis = state.nowMillis,
                        onClick = { onSelectMessage(next) }
                    )
                }
            }

            // D. Statistics (from Room)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Overview",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            label = "Total Scheduled",
                            value = state.stats.totalScheduled,
                            icon = Icons.Filled.Schedule,
                            accent = Time2TextColors.PrimaryBlue,
                            softBg = Time2TextColors.PrimaryBlueSoft,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total")
                        )
                        StatCard(
                            label = "Delivered",
                            value = state.stats.delivered,
                            icon = Icons.Filled.CheckCircle,
                            accent = Time2TextColors.Success,
                            softBg = Time2TextColors.SuccessSoft,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_delivered")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            label = "Pending",
                            value = state.stats.pending,
                            icon = Icons.Filled.HourglassTop,
                            accent = Time2TextColors.Warning,
                            softBg = Time2TextColors.WarningSoft,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_pending")
                        )
                        StatCard(
                            label = "Failed / Missed",
                            value = state.stats.failed,
                            icon = Icons.Filled.ErrorOutline,
                            accent = Time2TextColors.Error,
                            softBg = Time2TextColors.ErrorSoft,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_failed")
                        )
                    }
                }
            }

            // E. Upcoming Messages or F. Empty State
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Messages",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.upcomingMessages.isNotEmpty()) {
                        TextButton(onClick = onOpenScheduledTab) {
                            Text("See all")
                        }
                    }
                }
            }

            if (state.upcomingMessages.isEmpty()) {
                item {
                    EmptyStateIllustrationCard(
                        title = "No upcoming messages yet",
                        description = "Write a birthday wish, morning check-in, or personal reminder and let TIME2TEXT keep you right on time.",
                        ctaLabel = "Create First Message",
                        onCtaClick = onCreateMessage,
                        modifier = Modifier.testTag("home_empty_state")
                    )
                }
            } else {
                items(state.upcomingMessages, key = { it.id }) { msg ->
                    UpcomingMessageRowCard(
                        message = msg,
                        onClick = { onSelectMessage(msg) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun NextScheduledCard(
    message: ScheduledMessage,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val recipient = message.recipientName.ifBlank {
        message.recipientAddress.ifBlank { message.platform.displayName }
    }
    PremiumCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_next_scheduled_card"),
        borderColor = Time2TextColors.PrimaryBlue.copy(alpha = 0.25f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NEXT SCHEDULED",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Time2TextColors.PrimaryBlue
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Time2TextColors.PrimaryBlueSoft
            ) {
                Text(
                    text = DateTimeUtils.formatCountdown(message.scheduledAtMillis, nowMillis),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Time2TextColors.PrimaryBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlatformIconAvatar(platform = message.platform, sizeDp = 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recipient,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateTimeUtils.formatDateTime(message.scheduledAtMillis, message.timezoneId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PlatformBadge(platform = message.platform, compact = true)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message.messageBody,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    modifier: Modifier = Modifier
) {
    PremiumCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UpcomingMessageRowCard(
    message: ScheduledMessage,
    onClick: () -> Unit
) {
    val recipient = message.recipientName.ifBlank {
        message.recipientAddress.ifBlank { message.platform.displayName }
    }
    PremiumCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlatformIconAvatar(platform = message.platform, sizeDp = 40)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = recipient,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusChip(status = message.status)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.messageBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateTimeUtils.formatDateTime(message.scheduledAtMillis, message.timezoneId),
                    style = MaterialTheme.typography.labelSmall,
                    color = Time2TextColors.PrimaryBlue
                )
            }
        }
    }
}
