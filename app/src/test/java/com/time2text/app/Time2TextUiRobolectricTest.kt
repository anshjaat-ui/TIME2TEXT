package com.time2text.app

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.time2text.app.core.designsystem.Time2TextTheme
import com.time2text.app.feature.onboarding.OnboardingScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Time2TextUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding displays pages and completes on skip`() {
        var completed = false
        composeRule.setContent {
            Time2TextTheme {
                OnboardingScreen(onComplete = { completed = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Schedule your messages.").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Choose the perfect time.").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `main navigation and create message preview flow persist to scheduled and history`() {
        val app = ApplicationProvider.getApplicationContext<Time2TextApplication>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        composeRule.setContent {
            Time2TextApp(
                container = app.container,
                skipSplashForTest = true
            )
        }
        composeRule.waitForIdle()

        // Home screen visible
        composeRule.onNodeWithTag("home_greeting").assertIsDisplayed()

        // Navigate to Create screen
        composeRule.onNodeWithTag("nav_create").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_screen_title").assertIsDisplayed()

        // Select Internal Reminder and fill message
        composeRule.onNodeWithTag("platform_chip_internal_reminder").performScrollTo().performClick()
        composeRule.onNodeWithTag("recipient_name_input").performScrollTo().performTextInput("Mom Birthday")
        composeRule.onNodeWithTag("message_body_input").performScrollTo().performTextInput("Happy Birthday! Wishing you joy!")

        // Scroll to Review & Schedule and click
        composeRule.onNodeWithTag("review_schedule_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Preview confirmation dialog shows
        composeRule.onNodeWithTag("confirm_schedule_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_schedule_button").performClick()
        composeRule.waitForIdle()

        // Success dialog -> View Scheduled
        composeRule.onNodeWithTag("schedule_success_title").assertIsDisplayed()
        composeRule.onNodeWithTag("success_view_scheduled_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("scheduled_screen_title").assertIsDisplayed()

        // Verify History tab shows the created event
        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_screen_title").assertIsDisplayed()
        composeRule.onNodeWithText("Mom Birthday").assertIsDisplayed()

        // Verify Settings tab opens cleanly
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_title").assertIsDisplayed()
    }
}
