package com.shike.fasting.domain.engine

import com.shike.fasting.designSystem.components.WeightChartPoint
import com.shike.fasting.domain.model.WeightUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor

data class WeightSampleInput(
    val id: String,
    val recordedAtMillis: Long,
    val weightKg: Double
)

data class WeightRangeSummary(
    val chartPoints: List<WeightChartPoint>,
    val minYDisplay: Double,
    val maxYDisplay: Double,
    val latestKg: Double?,
    val averageKg: Double?,
    val minKg: Double?,
    val maxKg: Double?,
    val rangeChangeKg: Double?,
    val vsPreviousPeriodAvgDeltaKg: Double?
)

enum class WeightTimeRange(val label: String, val days: Long?) {
    DAYS_7("7天", 7L),
    DAYS_30("30天", 30L),
    DAYS_90("90天", 90L),
    YEAR_1("1年", 365L),
    ALL("全部", null)
}

/**
 * Pure weight trend computation.
 * - Multiple entries on the same day use the latest entry as the daily trend value (preserving raw records).
 * - Missing days are NEVER filled with 0.
 * - 7-day moving average strictly uses real existing data points within the 7-day window.
 * - Y-axis range keeps at least a 4kg (or equivalent) span so normal fluctuations are not exaggerated.
 */
object WeightAnalytics {

    private val shortLabelFmt = DateTimeFormatter.ofPattern("M/d")

    fun buildSummary(
        allRecords: List<WeightSampleInput>,
        range: WeightTimeRange,
        unit: WeightUnit,
        targetWeightKg: Double?,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WeightRangeSummary {
        if (allRecords.isEmpty()) {
            return WeightRangeSummary(
                chartPoints = emptyList(),
                minYDisplay = UnitConverter.kgToDisplay(50.0, unit),
                maxYDisplay = UnitConverter.kgToDisplay(75.0, unit),
                latestKg = null,
                averageKg = null,
                minKg = null,
                maxKg = null,
                rangeChangeKg = null,
                vsPreviousPeriodAvgDeltaKg = null
            )
        }

        // Collapse multiple entries per calendar day by choosing the latest recordedAtMillis
        val dailyMap: Map<LocalDate, WeightSampleInput> = allRecords
            .groupBy { Instant.ofEpochMilli(it.recordedAtMillis).atZone(zoneId).toLocalDate() }
            .mapValues { (_, list) -> list.maxBy { it.recordedAtMillis } }

        val sortedAllDays = dailyMap.entries.sortedBy { it.key }
        val cutoffStart: LocalDate? = range.days?.let { today.minusDays(it - 1) }

        val inRangeEntries = if (cutoffStart != null) {
            sortedAllDays.filter { !it.key.isBefore(cutoffStart) && !it.key.isAfter(today) }
        } else {
            sortedAllDays
        }

        // Previous period average for calm comparison
        val prevAvgKg: Double? = if (range.days != null && cutoffStart != null) {
            val prevStart = cutoffStart.minusDays(range.days)
            val prevEnd = cutoffStart.minusDays(1)
            val prevEntries = sortedAllDays.filter { !it.key.isBefore(prevStart) && !it.key.isAfter(prevEnd) }
            if (prevEntries.isNotEmpty()) prevEntries.map { it.value.weightKg }.average() else null
        } else null

        // Build points with real-data-only 7-day moving average
        val points = inRangeEntries.map { (date, sample) ->
            val windowStart = date.minusDays(6)
            val realWindowValues = sortedAllDays
                .filter { !it.key.isBefore(windowStart) && !it.key.isAfter(date) }
                .map { it.value.weightKg }
            val maKg = if (realWindowValues.size >= 2) realWindowValues.average() else null
            WeightChartPoint(
                epochDay = date.toEpochDay(),
                label = date.format(shortLabelFmt),
                valueDisplay = UnitConverter.kgToDisplay(sample.weightKg, unit),
                movingAvgDisplay = maKg?.let { UnitConverter.kgToDisplay(it, unit) }
            )
        }

        val rangeKgs = inRangeEntries.map { it.value.weightKg }
        val avgKg = if (rangeKgs.isNotEmpty()) rangeKgs.average() else null
        val minKg = rangeKgs.minOrNull()
        val maxKg = rangeKgs.maxOrNull()
        val changeKg = if (rangeKgs.size >= 2) rangeKgs.last() - rangeKgs.first() else null
        val vsPrev = if (avgKg != null && prevAvgKg != null) avgKg - prevAvgKg else null

        // Non-exaggerated Y axis: keep minimum visual span of 4 kg equivalent
        val minSpanDisplay = UnitConverter.kgToDisplay(4.0, unit)
        val candidates = buildList {
            points.forEach {
                add(it.valueDisplay)
                it.movingAvgDisplay?.let { ma -> add(ma) }
            }
            if (targetWeightKg != null && points.isNotEmpty()) {
                val t = UnitConverter.kgToDisplay(targetWeightKg, unit)
                val center = points.map { it.valueDisplay }.average()
                // Only pull axis to target if reasonably close so chart remains readable
                if (kotlin.math.abs(t - center) <= UnitConverter.kgToDisplay(12.0, unit)) {
                    add(t)
                }
            }
        }

        val rawMin = candidates.minOrNull() ?: UnitConverter.kgToDisplay(55.0, unit)
        val rawMax = candidates.maxOrNull() ?: UnitConverter.kgToDisplay(65.0, unit)
        val actualSpan = rawMax - rawMin
        val pad = if (actualSpan < minSpanDisplay) {
            (minSpanDisplay - actualSpan) / 2.0 + UnitConverter.kgToDisplay(0.5, unit)
        } else {
            actualSpan * 0.16
        }

        val minY = floor((rawMin - pad).coerceAtLeast(1.0))
        val maxY = ceil(rawMax + pad)

        return WeightRangeSummary(
            chartPoints = points,
            minYDisplay = minY,
            maxYDisplay = maxY,
            latestKg = sortedAllDays.lastOrNull()?.value?.weightKg,
            averageKg = avgKg,
            minKg = minKg,
            maxKg = maxKg,
            rangeChangeKg = changeKg,
            vsPreviousPeriodAvgDeltaKg = vsPrev
        )
    }
}
