package com.shike.fasting.utils

import com.shike.fasting.domain.model.ClockFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val dateMonthDayFmt = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val fullDateFmt = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
    private val time24Fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val time12Fmt = DateTimeFormatter.ofPattern("a h:mm", Locale.CHINA)

    fun greetingForHour(hourOfDay: Int): String = when (hourOfDay) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了，注意休息"
    }

    fun formatHeaderDate(date: LocalDate = LocalDate.now()): String {
        val weekday = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "星期一"
            DayOfWeek.TUESDAY -> "星期二"
            DayOfWeek.WEDNESDAY -> "星期三"
            DayOfWeek.THURSDAY -> "星期四"
            DayOfWeek.FRIDAY -> "星期五"
            DayOfWeek.SATURDAY -> "星期六"
            DayOfWeek.SUNDAY -> "星期日"
        }
        return "${date.format(dateMonthDayFmt)} · $weekday"
    }

    fun formatRelativeDayTime(
        epochMillis: Long,
        clockFormat: ClockFormat,
        nowDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        val date = zdt.toLocalDate()
        val timeText = formatTime(zdt.toLocalDateTime(), clockFormat)
        return when (date) {
            nowDate -> "今天 $timeText"
            nowDate.minusDays(1) -> "昨天 $timeText"
            nowDate.plusDays(1) -> "明天 $timeText"
            else -> "${date.format(dateMonthDayFmt)} $timeText"
        }
    }

    fun formatTime(dateTime: LocalDateTime, clockFormat: ClockFormat): String {
        return when (clockFormat) {
            ClockFormat.H24 -> dateTime.format(time24Fmt)
            ClockFormat.H12 -> dateTime.format(time12Fmt)
        }
    }

    fun formatEpochTime(
        epochMillis: Long,
        clockFormat: ClockFormat,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val dt = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDateTime()
        return formatTime(dt, clockFormat)
    }

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFmt)

    fun localDateKey(date: LocalDate = LocalDate.now()): String = date.toString() // ISO yyyy-MM-dd

    fun epochRangeForDate(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Long, Long> {
        val start = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        return start to end
    }
}
