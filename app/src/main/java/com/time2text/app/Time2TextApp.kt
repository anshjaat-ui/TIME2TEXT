package com.time2text.app

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.time2text.app.core.designsystem.Time2TextColors
import com.time2text.app.core.designsystem.Time2TextTheme
import com.time2text.app.core.navigation.CreateRoute
import com.time2text.app.core.navigation.HistoryRoute
import com.time2text.app.core.navigation.HomeRoute
import com.time2text.app.core.navigation.OnboardingRoute
import com.time2text.app.core.navigation.ScheduledRoute
import com.time2text.app.core.navigation.SettingsRoute
import com.time2text.app.core.navigation.SplashRoute
import com.time2text.app.core.navigation.TemplatesRoute
import com.time2text.app.domain.model.LogEventType
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.ScheduledMessage
import com.time2text.app.domain.model.UserPreferences
import com.time2text.app.feature.create.CreateMessageScreen
import com.time2text.app.feature.create.CreateMessageViewModel
import com.time2text.app.feature.history.HistoryScreen
import com.time2text.app.feature.history.HistoryViewModel
import com.time2text.app.feature.home.HomeScreen
import com.time2text.app.feature.home.HomeViewModel
import com.time2text.app.feature.onboarding.OnboardingScreen
import com.time2text.app.feature.onboarding.SplashScreen
import com.time2text.app.feature.scheduled.MessageDetailAndActionSheet
import com.time2text.app.feature.scheduled.ScheduledScreen
import com.time2text.app.feature.scheduled.ScheduledViewModel
import com.time2text.app.feature.settings.SettingsScreen
import com.time2text.app.feature.settings.SettingsViewModel
import com.time2text.app.feature.templates.TemplatesScreen
import com.time2text.app.feature.templates.TemplatesViewModel
import com.time2text.app.integration.DeliveryLaunchResult
import kotlinx.coroutines.launch

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun Time2TextApp(
    container: AppContainer,
    deepLinkMessageId: Long = -1L,
    deepLinkAutoLaunch: Boolean = false,
    onDeepLinkConsumed: () -> Unit = {},
    skipSplashForTest: Boolean = false
) {
    val prefs by container.preferencesRepository.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferences()
    )
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var inspectedMessage by remember { mutableStateOf<ScheduledMessage?>(null) }

    // Keep inspectedMessage updated live from Room if sheet is open
    val currentInspectedId = inspectedMessage?.id
    val liveInspected by remember(currentInspectedId) {
        if (currentInspectedId != null && currentInspectedId > 0L) {
            container.messageRepository.observeMessageById(currentInspectedId)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = inspectedMessage)

    LaunchedEffect(liveInspected) {
        if (currentInspectedId != null && liveInspected != null) {
            inspectedMessage = liveInspected
        }
    }

    // Handle deep-link from scheduled notification
    LaunchedEffect(deepLinkMessageId, deepLinkAutoLaunch) {
        if (deepLinkMessageId > 0L) {
            val msg = container.messageRepository.getMessageById(deepLinkMessageId)
            if (msg != null) {
                inspectedMessage = msg
                if (deepLinkAutoLaunch && msg.platform != MessagingPlatform.INTERNAL_REMINDER) {
                    val adapter = container.adapterRegistry.adapterFor(msg.platform)
                    when (val result = adapter.launchOrExecute(context, msg)) {
                        is DeliveryLaunchResult.OpenedExternalApp -> {
                            container.messageRepository.updateStatusAtomically(
                                messageId = msg.id,
                                expectedStatuses = listOf(
                                    MessageStatus.SCHEDULED,
                                    MessageStatus.TRIGGERED,
                                    MessageStatus.PENDING_ACTION,
                                    MessageStatus.MISSED
                                ),
                                newStatus = MessageStatus.EXTERNAL_OPENED,
                                eventType = LogEventType.EXTERNAL_APP_OPENED,
                                details = "Opened ${result.appName} with prepared message. Waiting for user send confirmation."
                            )
                        }
                        is DeliveryLaunchResult.Unavailable -> {
                            snackbarHostState.showSnackbar(result.reason)
                        }
                        is DeliveryLaunchResult.Failed -> {
                            snackbarHostState.showSnackbar(result.reason)
                        }
                        is DeliveryLaunchResult.ExecutedLocally -> Unit
                    }
                }
            }
            onDeepLinkConsumed()
        }
    }

    val showChrome = currentDestination != null &&
        !currentDestination.hasRoute<SplashRoute>() &&
        !currentDestination.hasRoute<OnboardingRoute>() &&
        !currentDestination.hasRoute<TemplatesRoute>()

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Time2TextTheme(themePreference = prefs.themePreference) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showChrome && isWideScreen) {
                    Time2TextNavigationRail(
                        currentDestination = currentDestination,
                        onNavigateHome = { navigateTopLevel(HomeRoute) },
                        onNavigateScheduled = { navigateTopLevel(ScheduledRoute()) },
                        onNavigateCreate = { navController.navigate(CreateRoute()) },
                        onNavigateHistory = { navigateTopLevel(HistoryRoute) },
                        onNavigateSettings = { navigateTopLevel(SettingsRoute) }
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (showChrome && !isWideScreen) {
                            Time2TextBottomBar(
                                currentDestination = currentDestination,
                                onNavigateHome = { navigateTopLevel(HomeRoute) },
                                onNavigateScheduled = { navigateTopLevel(ScheduledRoute()) },
                                onNavigateCreate = { navController.navigate(CreateRoute()) },
                                onNavigateHistory = { navigateTopLevel(HistoryRoute) },
                                onNavigateSettings = { navigateTopLevel(SettingsRoute) }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = if (skipSplashForTest) HomeRoute else SplashRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable<SplashRoute> {
                            SplashScreen(
                                onSplashFinished = {
                                    val target: Any = if (prefs.onboardingCompleted) HomeRoute else OnboardingRoute
                                    navController.navigate(target) {
                                        popUpTo(SplashRoute) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<OnboardingRoute> {
                            OnboardingScreen(
                                onComplete = {
                                    scope.launch {
                                        container.preferencesRepository.setOnboardingCompleted(true)
                                        navController.navigate(HomeRoute) {
                                            popUpTo(OnboardingRoute) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            val homeVm: HomeViewModel = viewModel(
                                factory = HomeViewModel.Factory(container.messageRepository)
                            )
                            HomeScreen(
                                viewModel = homeVm,
                                onCreateMessage = { navController.navigate(CreateRoute()) },
                                onOpenTemplates = { navController.navigate(TemplatesRoute) },
                                onOpenSettings = { navigateTopLevel(SettingsRoute) },
                                onOpenScheduledTab = { navigateTopLevel(ScheduledRoute()) },
                                onSelectMessage = { msg -> inspectedMessage = msg }
                            )
                        }

                        composable<ScheduledRoute> { entry ->
                            val args = entry.toRoute<ScheduledRoute>()
                            val scheduledVm: ScheduledViewModel = viewModel(
                                factory = ScheduledViewModel.Factory(
                                    repository = container.messageRepository,
                                    scheduler = container.messageScheduler
                                )
                            )
                            ScheduledScreen(
                                viewModel = scheduledVm,
                                initialTab = args.initialTab,
                                onCreateMessage = { navController.navigate(CreateRoute()) },
                                onSelectMessage = { msg -> inspectedMessage = msg },
                                onEditMessage = { msg ->
                                    navController.navigate(CreateRoute(editMessageId = msg.id))
                                },
                                onDuplicateMessage = { msg ->
                                    navController.navigate(CreateRoute(duplicateFromId = msg.id))
                                }
                            )
                        }

                        composable<CreateRoute> { entry ->
                            val args = entry.toRoute<CreateRoute>()
                            val createVm: CreateMessageViewModel = viewModel(
                                factory = CreateMessageViewModel.Factory(
                                    appContext = context.applicationContext,
                                    repository = container.messageRepository,
                                    preferencesRepository = container.preferencesRepository,
                                    scheduler = container.messageScheduler,
                                    adapterRegistry = container.adapterRegistry
                                )
                            )
                            CreateMessageScreen(
                                viewModel = createVm,
                                editMessageId = args.editMessageId,
                                templateId = args.templateId,
                                duplicateFromId = args.duplicateFromId,
                                onNavigateToScheduled = { navigateTopLevel(ScheduledRoute()) },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable<HistoryRoute> {
                            val historyVm: HistoryViewModel = viewModel(
                                factory = HistoryViewModel.Factory(container.messageRepository)
                            )
                            HistoryScreen(
                                viewModel = historyVm,
                                onCreateMessage = { navController.navigate(CreateRoute()) }
                            )
                        }

                        composable<SettingsRoute> {
                            val settingsVm: SettingsViewModel = viewModel(
                                factory = SettingsViewModel.Factory(
                                    appContext = context.applicationContext,
                                    preferencesRepository = container.preferencesRepository,
                                    messageRepository = container.messageRepository,
                                    alarmScheduler = container.alarmScheduler,
                                    notificationHelper = container.notificationHelper,
                                    recoveryManager = container.recoveryManager
                                )
                            )
                            SettingsScreen(viewModel = settingsVm)
                        }

                        composable<TemplatesRoute> {
                            val templatesVm: TemplatesViewModel = viewModel(
                                factory = TemplatesViewModel.Factory(container.messageRepository)
                            )
                            TemplatesScreen(
                                viewModel = templatesVm,
                                onBack = { navController.popBackStack() },
                                onUseTemplate = { tpl ->
                                    navController.navigate(CreateRoute(templateId = tpl.id))
                                }
                            )
                        }
                    }
                }
            }

            // Shared Detail & Honest Delivery Action Sheet
            inspectedMessage?.let { msg ->
                val adapter = container.adapterRegistry.adapterFor(msg.platform)
                MessageDetailAndActionSheet(
                    message = msg,
                    deliveryModeExplanation = adapter.explainBehavior(msg.deliveryMode),
                    onDismiss = { inspectedMessage = null },
                    onLaunchExternalOrTrigger = { target ->
                        scope.launch {
                            if (target.platform == MessagingPlatform.INTERNAL_REMINDER) {
                                val posted = container.notificationHelper.showInternalReminderNotification(target)
                                container.messageRepository.updateStatusAtomically(
                                    messageId = target.id,
                                    expectedStatuses = listOf(
                                        MessageStatus.SCHEDULED,
                                        MessageStatus.PENDING_ACTION,
                                        MessageStatus.MISSED
                                    ),
                                    newStatus = MessageStatus.DELIVERED_CONFIRMED,
                                    eventType = LogEventType.DELIVERY_CONFIRMED,
                                    details = if (posted) {
                                        "Local reminder notification triggered manually."
                                    } else {
                                        "Reminder marked complete (notifications disabled)."
                                    }
                                )
                                inspectedMessage = null
                                snackbarHostState.showSnackbar("Reminder triggered.")
                            } else {
                                when (val result = adapter.launchOrExecute(context, target)) {
                                    is DeliveryLaunchResult.OpenedExternalApp -> {
                                        container.messageRepository.updateStatusAtomically(
                                            messageId = target.id,
                                            expectedStatuses = listOf(
                                                MessageStatus.SCHEDULED,
                                                MessageStatus.TRIGGERED,
                                                MessageStatus.PENDING_ACTION,
                                                MessageStatus.MISSED
                                            ),
                                            newStatus = MessageStatus.EXTERNAL_OPENED,
                                            eventType = LogEventType.EXTERNAL_APP_OPENED,
                                            details = "Opened ${result.appName} with prepared message. Tap Send in ${result.appName}, then confirm."
                                        )
                                    }
                                    is DeliveryLaunchResult.Unavailable -> {
                                        container.messageRepository.appendLog(
                                            messageId = target.id,
                                            recipientLabel = target.recipientName.ifBlank { target.platform.displayName },
                                            platform = target.platform,
                                            eventType = LogEventType.FAILED,
                                            details = result.reason
                                        )
                                        snackbarHostState.showSnackbar(result.reason)
                                    }
                                    is DeliveryLaunchResult.Failed -> {
                                        container.messageRepository.appendLog(
                                            messageId = target.id,
                                            recipientLabel = target.recipientName.ifBlank { target.platform.displayName },
                                            platform = target.platform,
                                            eventType = LogEventType.FAILED,
                                            details = result.reason
                                        )
                                        snackbarHostState.showSnackbar(result.reason)
                                    }
                                    is DeliveryLaunchResult.ExecutedLocally -> Unit
                                }
                            }
                        }
                    },
                    onConfirmSent = { target ->
                        scope.launch {
                            val updated = container.messageRepository.updateStatusAtomically(
                                messageId = target.id,
                                expectedStatuses = listOf(
                                    MessageStatus.PENDING_ACTION,
                                    MessageStatus.EXTERNAL_OPENED
                                ),
                                newStatus = MessageStatus.DELIVERED_CONFIRMED,
                                eventType = LogEventType.USER_CONFIRMED_SEND,
                                details = "User confirmed message was sent in ${target.platform.displayName}."
                            )
                            if (updated) {
                                container.messageRepository.appendLog(
                                    messageId = target.id,
                                    recipientLabel = target.recipientName.ifBlank { target.platform.displayName },
                                    platform = target.platform,
                                    eventType = LogEventType.DELIVERY_CONFIRMED,
                                    details = "Marked delivered after user confirmation."
                                )
                            }
                            inspectedMessage = null
                            snackbarHostState.showSnackbar("Marked as delivered.")
                        }
                    },
                    onEdit = { target ->
                        inspectedMessage = null
                        navController.navigate(CreateRoute(editMessageId = target.id))
                    },
                    onRescheduleNowPlus10Min = { target ->
                        scope.launch {
                            val nextAt = System.currentTimeMillis() + 10L * 60L * 1000L
                            container.messageScheduler.rescheduleMessage(
                                message = target,
                                newScheduledAtMillis = nextAt,
                                newTimezoneId = target.timezoneId
                            )
                            inspectedMessage = null
                            snackbarHostState.showSnackbar("Rescheduled for 10 minutes from now.")
                        }
                    },
                    onDuplicate = { target ->
                        inspectedMessage = null
                        navController.navigate(CreateRoute(duplicateFromId = target.id))
                    },
                    onCancelSchedule = { target ->
                        scope.launch {
                            container.messageScheduler.cancelSchedule(target)
                            inspectedMessage = null
                            snackbarHostState.showSnackbar("Schedule cancelled.")
                        }
                    },
                    onDelete = { target ->
                        scope.launch {
                            container.messageScheduler.deleteMessage(target)
                            inspectedMessage = null
                            snackbarHostState.showSnackbar("Message deleted.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun Time2TextBottomBar(
    currentDestination: androidx.navigation.NavDestination?,
    onNavigateHome: () -> Unit,
    onNavigateScheduled: () -> Unit,
    onNavigateCreate: () -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(72.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = "Home",
                selected = currentDestination?.hasRoute<HomeRoute>() == true,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                tag = "nav_home",
                onClick = onNavigateHome,
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Scheduled",
                selected = currentDestination?.hasRoute<ScheduledRoute>() == true,
                selectedIcon = Icons.Filled.CalendarToday,
                unselectedIcon = Icons.Outlined.CalendarToday,
                tag = "nav_scheduled",
                onClick = onNavigateScheduled,
                modifier = Modifier.weight(1f)
            )
            // Prominent Center Create Button
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Time2TextColors.PrimaryBlue)
                        .clickable(onClick = onNavigateCreate)
                        .testTag("nav_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Create scheduled message",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            BottomNavItem(
                label = "History",
                selected = currentDestination?.hasRoute<HistoryRoute>() == true,
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                tag = "nav_history",
                onClick = onNavigateHistory,
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Settings",
                selected = currentDestination?.hasRoute<SettingsRoute>() == true,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                tag = "nav_settings",
                onClick = onNavigateSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) Time2TextColors.PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun Time2TextNavigationRail(
    currentDestination: androidx.navigation.NavDestination?,
    onNavigateHome: () -> Unit,
    onNavigateScheduled: () -> Unit,
    onNavigateCreate: () -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Time2TextColors.PrimaryBlue)
                    .clickable(onClick = onNavigateCreate)
                    .testTag("nav_create"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create", tint = Color.White)
            }
        }
    ) {
        NavigationRailItem(
            selected = currentDestination?.hasRoute<HomeRoute>() == true,
            onClick = onNavigateHome,
            icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
            label = { Text("Home") },
            modifier = Modifier.testTag("nav_home")
        )
        NavigationRailItem(
            selected = currentDestination?.hasRoute<ScheduledRoute>() == true,
            onClick = onNavigateScheduled,
            icon = { Icon(Icons.Filled.CalendarToday, contentDescription = "Scheduled") },
            label = { Text("Scheduled") },
            modifier = Modifier.testTag("nav_scheduled")
        )
        NavigationRailItem(
            selected = currentDestination?.hasRoute<HistoryRoute>() == true,
            onClick = onNavigateHistory,
            icon = { Icon(Icons.Filled.History, contentDescription = "History") },
            label = { Text("History") },
            modifier = Modifier.testTag("nav_history")
        )
        NavigationRailItem(
            selected = currentDestination?.hasRoute<SettingsRoute>() == true,
            onClick = onNavigateSettings,
            icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
            label = { Text("Settings") },
            modifier = Modifier.testTag("nav_settings")
        )
    }
}
