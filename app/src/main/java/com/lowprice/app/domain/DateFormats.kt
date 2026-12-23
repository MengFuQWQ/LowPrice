package com.lowprice.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormats {

    private val zone: ZoneId
        get() = ZoneId.systemDefault()

    private val dayFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.CHINA)
    private val monthDayFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val dayTimeFormatter = DateTimeFormatter.ofPattern("MM.dd HH:mm", Locale.CHINA)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

    fun day(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(dayFormatter)

    fun monthDay(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(monthDayFormatter)

    fun dayTime(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(dayTimeFormatter)

    fun time(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(timeFormatter)

    fun relativeDay(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when (date) {
            today -> "今天"
            today.minusDays(1) -> "昨天"
            else -> if (date.year == today.year) monthDay(timestamp) else day(timestamp)
        }
    }

    fun localDate(timestamp: Long): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

    /** Keep the current local time of day for the chosen calendar date. */
    fun withDate(chosenDate: LocalDate, referenceTimestamp: Long = System.currentTimeMillis()): Long {
        val reference = Instant.ofEpochMilli(referenceTimestamp).atZone(zone)
        return chosenDate.atTime(reference.toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    }

    fun todayStartMillis(now: Long = System.currentTimeMillis()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun datePickerMillis(timestamp: Long): Long {
        val date = localDate(timestamp)
        return date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    }

    fun fromDatePickerMillis(utcMillis: Long): LocalDate =
        Instant.ofEpochMilli(utcMillis).atZone(ZoneId.of("UTC")).toLocalDate()
}
