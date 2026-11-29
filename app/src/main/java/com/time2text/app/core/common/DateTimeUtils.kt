package com.time2text.app.core.common

import com.time2text.app.domain.model.RepeatRule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

object DateTimeUtils {

    private val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.getDefault())

    fun toEpochMillis(date: LocalDate, time: LocalTime, zoneId: String): Long {
        val zone = safeZoneId(zoneId)
        return ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
    }

    fun toLocalDate(epochMillis: Long, zoneId: String): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).toLocalDate()
    }

    fun toLocalTime(epochMillis: Long, zoneId: String): LocalTime {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).toLocalTime()
    }

    fun formatDate(epochMillis: Long, zoneId: String): String {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).format(dateFormatter)
    }

    fun formatShortDate(epochMillis: Long, zoneId: String): String {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).format(shortDateFormatter)
    }

    fun formatTime(epochMillis: Long, zoneId: String): String {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).format(timeFormatter)
    }

    fun formatDateTime(epochMillis: Long, zoneId: String): String {
        return Instant.ofEpochMilli(epochMillis).atZone(safeZoneId(zoneId)).format(fullDateTimeFormatter)
    }

    fun formatTodayHeader(nowMillis: Long = System.currentTimeMillis()): String {
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
        return zdt.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    }

    fun greetingForNow(nowMillis: Long = System.currentTimeMillis()): String {
        val hour = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).hour
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun formatTimezoneShort(zoneId: String): String {
        val zone = safeZoneId(zoneId)
        val abbr = zone.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        return "$zoneId ($abbr)"
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return "Due now"
        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0 -> "${days}d ${hours}h ${minutes}m"
            hours > 0 -> String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
            else -> String.format(Locale.US, "%02dm %02ds", minutes, seconds)
        }
    }

    fun isPastTime(targetMillis: Long, nowMillis: Long, graceMillis: Long = 0L): Boolean {
        return targetMillis <= (nowMillis - graceMillis)
    }

    fun computeNextOccurrence(
        currentScheduledMillis: Long,
        repeatRule: RepeatRule,
        customIntervalDays: Int,
        zoneId: String
    ): Long? {
        if (repeatRule == RepeatRule.NONE) return null
        val zone = safeZoneId(zoneId)
        val zdt = Instant.ofEpochMilli(currentScheduledMillis).atZone(zone)
        val nextZdt = when (repeatRule) {
            RepeatRule.NONE -> return null
            RepeatRule.DAILY -> zdt.plusDays(1)
            RepeatRule.WEEKLY -> zdt.plusWeeks(1)
            RepeatRule.MONTHLY -> zdt.plusMonths(1)
            RepeatRule.CUSTOM_DAYS -> zdt.plusDays(max(1, customIntervalDays).toLong())
        }
        return nextZdt.toInstant().toEpochMilli()
    }

    fun safeZoneId(zoneId: String): ZoneId {
        return runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }
    }

    fun popularTimezones(): List<String> {
        val system = ZoneId.systemDefault().id
        val defaults = listOf(
            system,
            "America/Los_Angeles",
            "America/New_York",
            "America/Chicago",
            "Europe/London",
            "Europe/Paris",
            "Asia/Kolkata",
            "Asia/Singapore",
            "Asia/Tokyo",
            "Australia/Sydney",
            "UTC"
        )
        return defaults.distinct()
    }
}
