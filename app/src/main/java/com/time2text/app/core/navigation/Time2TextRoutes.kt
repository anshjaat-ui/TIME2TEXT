package com.time2text.app.core.navigation

import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object OnboardingRoute

@Serializable
object HomeRoute

@Serializable
data class ScheduledRoute(val initialTab: Int = 0)

@Serializable
data class CreateRoute(
    val editMessageId: Long = -1L,
    val templateId: Long = -1L,
    val duplicateFromId: Long = -1L
)

@Serializable
object HistoryRoute

@Serializable
object SettingsRoute

@Serializable
object TemplatesRoute
