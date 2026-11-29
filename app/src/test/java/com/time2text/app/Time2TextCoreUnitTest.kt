package com.time2text.app

import com.time2text.app.core.common.DateTimeUtils
import com.time2text.app.core.common.ValidationUtils
import com.time2text.app.domain.model.DeliveryMode
import com.time2text.app.domain.model.MessageStatus
import com.time2text.app.domain.model.MessagingPlatform
import com.time2text.app.domain.model.RepeatRule
import com.time2text.app.domain.model.ScheduledMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class Time2TextCoreUnitTest {

    @Test
    fun `timezone conversion produces expected UTC difference`() {
        val date = LocalDate.of(2026, 11, 30)
        val time = LocalTime.of(12, 0)
        val utcMillis = DateTimeUtils.toEpochMillis(date, time, "UTC")
        val nyMillis = DateTimeUtils.toEpochMillis(date, time, "America/New_York")
        // In November (EST, UTC-5), 12:00 NY is 5 hours later in epoch millis than 12:00 UTC
        assertEquals(5 * 3600 * 1000L, nyMillis - utcMillis)
    }

    @Test
    fun `repeat occurrence calculates daily weekly monthly and custom days accurately`() {
        val base = DateTimeUtils.toEpochMillis(
            LocalDate.of(2026, 11, 10),
            LocalTime.of(9, 30),
            "UTC"
        )
        assertNull(DateTimeUtils.computeNextOccurrence(base, RepeatRule.NONE, 1, "UTC"))

        val daily = DateTimeUtils.computeNextOccurrence(base, RepeatRule.DAILY, 1, "UTC")!!
        assertEquals(LocalDate.of(2026, 11, 11), DateTimeUtils.toLocalDate(daily, "UTC"))

        val weekly = DateTimeUtils.computeNextOccurrence(base, RepeatRule.WEEKLY, 1, "UTC")!!
        assertEquals(LocalDate.of(2026, 11, 17), DateTimeUtils.toLocalDate(weekly, "UTC"))

        val monthly = DateTimeUtils.computeNextOccurrence(base, RepeatRule.MONTHLY, 1, "UTC")!!
        assertEquals(LocalDate.of(2026, 12, 10), DateTimeUtils.toLocalDate(monthly, "UTC"))

        val custom = DateTimeUtils.computeNextOccurrence(base, RepeatRule.CUSTOM_DAYS, 4, "UTC")!!
        assertEquals(LocalDate.of(2026, 11, 14), DateTimeUtils.toLocalDate(custom, "UTC"))
    }

    @Test
    fun `validation rejects past schedule invalid email empty body and unsupported mode`() {
        val now = 1_700_000_000_000L
        val res = ValidationUtils.validateDraftOrSchedule(
            platform = MessagingPlatform.EMAIL,
            recipientName = "Alex",
            recipientAddress = "not-an-email",
            messageBody = "   ",
            scheduledAtMillis = now - 10_000L,
            deliveryMode = DeliveryMode.INTERNAL_NOTIFICATION,
            supportedModes = listOf(DeliveryMode.OPEN_EXTERNAL_APP_PREPARE),
            repeatRule = RepeatRule.NONE,
            repeatIntervalDays = 1,
            isDraft = false,
            nowMillis = now
        )
        assertFalse(res.isValid)
        assertNotNull(res.recipientError)
        assertNotNull(res.messageError)
        assertNotNull(res.scheduleError)
        assertNotNull(res.deliveryModeError)
    }

    @Test
    fun `validation flags duplicate schedule around same time`() {
        val now = 1_700_000_000_000L
        val target = now + 3_600_000L
        val existing = ScheduledMessage(
            id = 5L,
            scheduleRequestCode = 123,
            recipientName = "Maya",
            recipientAddress = "+15551234567",
            messageBody = "Happy Birthday!",
            platform = MessagingPlatform.WHATSAPP,
            scheduledAtMillis = target,
            timezoneId = "UTC",
            status = MessageStatus.SCHEDULED,
            deliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val res = ValidationUtils.validateDraftOrSchedule(
            platform = MessagingPlatform.WHATSAPP,
            recipientName = "Maya",
            recipientAddress = "+15551234567",
            messageBody = "Happy Birthday!",
            scheduledAtMillis = target + 10_000L,
            deliveryMode = DeliveryMode.USER_CONFIRMATION_REQUIRED,
            supportedModes = listOf(DeliveryMode.USER_CONFIRMATION_REQUIRED),
            repeatRule = RepeatRule.NONE,
            repeatIntervalDays = 1,
            isDraft = false,
            nowMillis = now,
            existingScheduledMessages = listOf(existing)
        )
        assertTrue(res.isValid)
        assertNotNull(res.duplicateWarning)
    }

    @Test
    fun `countdown formats days hours minutes and due now`() {
        val now = 1_000_000L
        assertEquals("Due now", DateTimeUtils.formatCountdown(now - 100L, now))
        assertEquals("05m 30s", DateTimeUtils.formatCountdown(now + 330_000L, now))
        assertEquals("02h 05m 00s", DateTimeUtils.formatCountdown(now + 7_500_000L, now))
        assertEquals("1d 2h 0m", DateTimeUtils.formatCountdown(now + 93_600_000L, now))
    }
}
