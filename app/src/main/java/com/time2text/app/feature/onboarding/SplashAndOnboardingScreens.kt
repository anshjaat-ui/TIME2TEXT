package com.time2text.app.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.time2text.app.core.designsystem.PremiumCard
import com.time2text.app.core.designsystem.Time2TextColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
        delay(1050L)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Time2TextColors.PrimaryBlue),
                contentAlignment = Alignment.Center
            ) {
                SplashClockMessageSymbol(modifier = Modifier.size(58.dp))
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "TIME2TEXT",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Time2TextColors.DarkNavy,
                modifier = Modifier.testTag("splash_title")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your words. Your time. Automatically delivered.",
                style = MaterialTheme.typography.bodyMedium,
                color = Time2TextColors.SecondaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SplashClockMessageSymbol(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.1f, cap = StrokeCap.Round)
        // Speech bubble frame
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(size.width * 0.08f, size.height * 0.08f),
            size = Size(size.width * 0.84f, size.height * 0.78f),
            cornerRadius = CornerRadius(size.minDimension * 0.24f),
            style = stroke
        )
        // Clock circle inside
        val center = Offset(size.width * 0.5f, size.height * 0.47f)
        val radius = size.minDimension * 0.21f
        drawCircle(
            color = Color.White,
            radius = radius,
            center = center,
            style = Stroke(width = size.minDimension * 0.075f)
        )
        // Clock hands
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x, center.y - radius * 0.62f),
            strokeWidth = size.minDimension * 0.075f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + radius * 0.58f, center.y),
            strokeWidth = size.minDimension * 0.075f,
            cap = StrokeCap.Round
        )
    }
}

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val note: String
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Schedule your messages.",
                subtitle = "Write birthday wishes, thoughtful check-ins, or reminders ahead of time—saved securely on your device.",
                note = "Works completely offline for composing, saving, and managing your schedule."
            ),
            OnboardingPageData(
                title = "Choose the perfect time.",
                subtitle = "Pick an exact date, time, timezone, and repeat interval so you never miss midnight or important moments.",
                note = "Uses Android scheduling triggers and recovers automatically if your phone restarts."
            ),
            OnboardingPageData(
                title = "Manage everything in one place.",
                subtitle = "Track upcoming queues, templates, and delivery history across WhatsApp, SMS, Telegram, Email, and Reminders.",
                note = "Honest delivery: automatic firing depends on platform & permissions. External apps open pre-filled for your final Send tap."
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TIME2TEXT",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Time2TextColors.DarkNavy
            )
            TextButton(
                onClick = onComplete,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
        ) { pageIndex ->
            val page = pages[pageIndex]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingArtwork(pageIndex = pageIndex)
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("onboarding_page_title_$pageIndex")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                PremiumCard(
                    containerColor = Time2TextColors.PrimaryBlueSoft,
                    borderColor = Time2TextColors.PrimaryBlue.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Time2TextColors.PrimaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = page.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Time2TextColors.DarkNavy
                        )
                    }
                }
            }
        }

        // Page Indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            repeat(pages.size) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (selected) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val isLast = pagerState.currentPage == pages.lastIndex
        Button(
            onClick = {
                if (isLast) {
                    onComplete()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            },
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (isLast) "Get Started" else "Continue",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OnboardingArtwork(pageIndex: Int) {
    when (pageIndex) {
        0 -> {
            Image(
                painter = painterResource(id = R.drawable.img_empty_schedule),
                contentDescription = "Schedule messages illustration",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
        }
        1 -> {
            PremiumCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                containerColor = Color.White
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = Time2TextColors.PrimaryBlueSoft,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTimeFilled,
                                    contentDescription = "Exact clock",
                                    tint = Time2TextColors.PrimaryBlue,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Time2TextColors.SurfaceMuted
                        ) {
                            Text(
                                text = "Nov 30 • 12:00 AM • Exact Trigger",
                                style = MaterialTheme.typography.labelLarge,
                                color = Time2TextColors.DarkNavy,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        else -> {
            PremiumCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                containerColor = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.EventAvailable,
                            contentDescription = null,
                            tint = Time2TextColors.PrimaryBlue
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Upcoming Queue & Live Countdowns",
                            style = MaterialTheme.typography.titleSmall,
                            color = Time2TextColors.DarkNavy
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.MarkChatRead,
                            contentDescription = null,
                            tint = Time2TextColors.Success
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Truthful Activity Timeline & Audit Log",
                            style = MaterialTheme.typography.titleSmall,
                            color = Time2TextColors.DarkNavy
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Time2TextColors.Warning
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "100% Local Privacy • Offline Backup",
                            style = MaterialTheme.typography.titleSmall,
                            color = Time2TextColors.DarkNavy
                        )
                    }
                }
            }
        }
    }
}
