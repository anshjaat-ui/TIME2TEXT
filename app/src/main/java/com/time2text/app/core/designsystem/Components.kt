package com.time2text.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val border = BorderStroke(1.dp, borderColor)
    val elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 2.dp)
    val colors = CardDefaults.cardColors(containerColor = containerColor)

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            elevation = elevation
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

fun platformVisuals(platform: MessagingPlatform): Triple<ImageVector, Color, Color> {
    return when (platform) {
        MessagingPlatform.WHATSAPP -> Triple(
            Icons.AutoMirrored.Filled.Chat,
            Time2TextColors.WhatsAppGreen,
            Time2TextColors.WhatsAppSoft
        )
        MessagingPlatform.SMS -> Triple(
            Icons.Filled.Sms,
            Time2TextColors.SmsBlue,
            Time2TextColors.SmsSoft
        )
        MessagingPlatform.TELEGRAM -> Triple(
            Icons.AutoMirrored.Filled.Send,
            Time2TextColors.TelegramSky,
            Time2TextColors.TelegramSoft
        )
        MessagingPlatform.EMAIL -> Triple(
            Icons.Filled.Email,
            Time2TextColors.EmailIndigo,
            Time2TextColors.EmailSoft
        )
        MessagingPlatform.INTERNAL_REMINDER -> Triple(
            Icons.Filled.NotificationsActive,
            Time2TextColors.ReminderNavy,
            Time2TextColors.ReminderSoft
        )
    }
}

@Composable
fun PlatformBadge(
    platform: MessagingPlatform,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (icon, tint, softBg) = platformVisuals(platform)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = softBg
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = platform.displayName,
                tint = tint,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = platform.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
    }
}

@Composable
fun PlatformIconAvatar(
    platform: MessagingPlatform,
    modifier: Modifier = Modifier,
    sizeDp: Int = 42
) {
    val (icon, tint, softBg) = platformVisuals(platform)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(softBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = platform.displayName,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.5f).dp)
        )
    }
}

@Composable
fun StatusChip(
    status: MessageStatus,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = when (status) {
        MessageStatus.SCHEDULED, MessageStatus.TRIGGERED -> Time2TextColors.PrimaryBlue to Time2TextColors.PrimaryBlueSoft
        MessageStatus.PENDING_ACTION -> Time2TextColors.Warning to Time2TextColors.WarningSoft
        MessageStatus.EXTERNAL_OPENED -> Time2TextColors.TelegramSky to Time2TextColors.TelegramSoft
        MessageStatus.DELIVERED_CONFIRMED -> Time2TextColors.Success to Time2TextColors.SuccessSoft
        MessageStatus.MISSED, MessageStatus.FAILED -> Time2TextColors.Error to Time2TextColors.ErrorSoft
        MessageStatus.CANCELLED, MessageStatus.DRAFT -> Time2TextColors.SecondaryText to Time2TextColors.SurfaceMuted
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateIllustrationCard(
    title: String,
    description: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    PremiumCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_schedule),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
