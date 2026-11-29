package com.time2text.app.feature.history

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.designsystem.EmptyStateIllustrationCard
import com.time2text.app.core.designsystem.PlatformBadge
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.domain.model.DeliveryLog
import com.time2text.app.domain.model.LogEventType
import java.time.ZoneId

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onCreateMessage: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Activity History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("history_screen_title")
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Truthful audit log of schedules, triggers, app opens, and confirmations",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                placeholder = { Text("Search activity log...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (state.logs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    EmptyStateIllustrationCard(
                        title = "No activity recorded yet",
                        description = "Every message creation, edit, alarm trigger, external app launch, and confirmation will appear here.",
                        ctaLabel = "Schedule a Message",
                        onCtaClick = onCreateMessage
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.logs, key = { it.id }) { log ->
                        HistoryTimelineCard(log = log)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HistoryTimelineCard(log: DeliveryLog) {
    val (icon, tint, softBg) = eventVisuals(log.eventType)
    val zoneId = ZoneId.systemDefault().id

    PremiumCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_log_${log.id}"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = log.eventType.displayName,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = log.eventType.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PlatformBadge(platform = log.platform, compact = true)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = log.recipientLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Time2TextColors.PrimaryBlue
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = log.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = DateTimeUtils.formatDateTime(log.timestampMillis, zoneId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun eventVisuals(type: LogEventType): Triple<ImageVector, Color, Color> {
    return when (type) {
        LogEventType.CREATED, LogEventType.SCHEDULE_CHANGED ->
            Triple(Icons.Filled.Schedule, Time2TextColors.PrimaryBlue, Time2TextColors.PrimaryBlueSoft)
        LogEventType.EDITED ->
            Triple(Icons.Filled.Edit, Time2TextColors.DarkNavy, Time2TextColors.SurfaceMuted)
        LogEventType.ALARM_TRIGGERED ->
            Triple(Icons.Filled.Alarm, Time2TextColors.Warning, Time2TextColors.WarningSoft)
        LogEventType.NOTIFICATION_POSTED ->
            Triple(Icons.Filled.Notifications, Time2TextColors.PrimaryBlue, Time2TextColors.PrimaryBlueSoft)
        LogEventType.EXTERNAL_APP_OPENED ->
            Triple(Icons.AutoMirrored.Filled.Launch, Time2TextColors.TelegramSky, Time2TextColors.TelegramSoft)
        LogEventType.USER_CONFIRMED_SEND, LogEventType.DELIVERY_CONFIRMED ->
            Triple(Icons.Filled.CheckCircle, Time2TextColors.Success, Time2TextColors.SuccessSoft)
        LogEventType.MISSED, LogEventType.FAILED ->
            Triple(Icons.Filled.ErrorOutline, Time2TextColors.Error, Time2TextColors.ErrorSoft)
        LogEventType.CANCELLED ->
            Triple(Icons.Filled.Cancel, Time2TextColors.SecondaryText, Time2TextColors.SurfaceMuted)
        LogEventType.RECOVERED ->
            Triple(Icons.Filled.Refresh, Time2TextColors.Success, Time2TextColors.SuccessSoft)
    }
}
