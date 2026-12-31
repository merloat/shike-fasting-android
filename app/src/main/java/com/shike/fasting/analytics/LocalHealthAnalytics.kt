package com.shike.fasting.analytics

import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.domain.model.FastingSessionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class FastingAnalyticsSummary(
    val totalCompletedSessions: Int,
    val goalReachedSessions: Int,
    val averageDurationMinutes: Int,
    val planCounts: Map<String, Int>,
    val typicalStartMinuteOfDay: Int?,
    val typicalEndMinuteOfDay: Int?,
    val dailyDurationsHours: List<Pair<LocalDate, Float>>
)

enum class TrendsPeriod(val label: String, val days: Long?) {
    WEEK("本周", 7L),
    MONTH("本月", 30L),
    QUARTER("近3月", 90L),
    YEAR("全年", 365L),
    CUSTOM("自定义", null)
}

object LocalHealthAnalytics {

    fun summarizeFasting(
        sessions: List<FastingSessionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FastingAnalyticsSummary {
        val closed = sessions.filter { s ->
            val end = s.endEpochMillis ?: return@filter false
            val archive = runCatching { LocalDate.parse(s.archiveDate) }
                .getOrElse { Instant.ofEpochMilli(end).atZone(zoneId).toLocalDate() }
            !archive.isBefore(startDate) && !archive.isAfter(endDate)
        }

        val total = closed.size
        val reached = closed.count { it.status == FastingSessionStatus.COMPLETED.name }
        val avgMin = if (closed.isNotEmpty()) {
            closed.mapNotNull { it.actualDurationMinutes }.average().roundToInt()
        } else 0

        val planCounts = closed.groupingBy { it.planCode }.eachCount()

        val startMinutes = closed.map {
            val t = Instant.ofEpochMilli(it.startEpochMillis).atZone(zoneId).toLocalTime()
            t.hour * 60 + t.minute
        }
        val endMinutes = closed.mapNotNull { s ->
            s.endEpochMillis?.let { end ->
                val t = Instant.ofEpochMilli(end).atZone(zoneId).toLocalTime()
                t.hour * 60 + t.minute
            }
        }

        // Daily chart buckets (latest 7..14 visible buckets or full window)
        val byDate = closed.groupBy { it.archiveDate }
        val spanDays = (endDate.toEpochDay() - startDate.toEpochDay()).coerceIn(0L, 13L)
        val chartStart = endDate.minusDays(spanDays)
        val dailyBars = (0..spanDays).map { offset ->
            val day = chartStart.plusDays(offset)
            val totalMins = byDate[day.toString()]?.sumOf { it.actualDurationMinutes ?: 0 } ?: 0
            day to (totalMins / 60f)
        }

        return FastingAnalyticsSummary(
            totalCompletedSessions = total,
            goalReachedSessions = reached,
            averageDurationMinutes = avgMin,
            planCounts = planCounts,
            typicalStartMinuteOfDay = circularMeanMinute(startMinutes),
            typicalEndMinuteOfDay = circularMeanMinute(endMinutes),
            dailyDurationsHours = dailyBars
        )
    }

    fun summarizeWaterByDay(
        records: List<WaterRecordEntity>,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<Pair<LocalDate, Int>> {
        val grouped = records.groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.amountMl } }
        val spanDays = (endDate.toEpochDay() - startDate.toEpochDay()).coerceIn(0L, 13L)
        val chartStart = endDate.minusDays(spanDays)
        return (0..spanDays).map { offset ->
            val d = chartStart.plusDays(offset)
            d to (grouped[d.toString()] ?: 0)
        }
    }

    /**
     * Circular average for clock times (e.g., 23:30 and 00:30 average cleanly to 00:00).
     */
    private fun circularMeanMinute(minutesList: List<Int>): Int? {
        if (minutesList.isEmpty()) return null
        var sinSum = 0.0
        var cosSum = 0.0
        minutesList.forEach { m ->
            val rad = (m / 1440.0) * 2.0 * Math.PI
            sinSum += sin(rad)
            cosSum += cos(rad)
        }
        var avgRad = atan2(sinSum / minutesList.size, cosSum / minutesList.size)
        if (avgRad < 0) avgRad += 2.0 * Math.PI
        return ((avgRad / (2.0 * Math.PI)) * 1440.0).roundToInt() % 1440
    }
}
