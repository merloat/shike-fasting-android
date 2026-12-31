package com.shike.fasting.domain.engine

import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.domain.model.VolumeUnit
import com.shike.fasting.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure unit conversion utilities. Weight is always canonically persisted in kilograms (kg).
 */
object UnitConverter {
    const val JIN_PER_KG = 2.0
    const val LB_PER_KG = 2.20462262185

    fun kgToDisplay(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.JIN -> kg * JIN_PER_KG
        WeightUnit.LB -> kg * LB_PER_KG
    }

    fun displayToKg(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> value
        WeightUnit.JIN -> value / JIN_PER_KG
        WeightUnit.LB -> value / LB_PER_KG
    }

    fun formatWeight(kg: Double, unit: WeightUnit, includeUnit: Boolean = true): String {
        val converted = kgToDisplay(kg, unit)
        val formatted = if (kotlin.math.abs(converted - converted.roundToInt()) < 0.005) {
            String.format(Locale.US, "%.1f", converted).removeSuffix(".0")
        } else {
            String.format(Locale.US, "%.1f", converted)
        }
        return if (includeUnit) "$formatted ${unit.symbol}" else formatted
    }

    fun formatWeightDelta(deltaKg: Double, unit: WeightUnit): String {
        val converted = kgToDisplay(deltaKg, unit)
        val sign = when {
            converted > 0.05 -> "+"
            converted < -0.05 -> "-"
            else -> ""
        }
        val absVal = kotlin.math.abs(converted)
        val formatted = String.format(Locale.US, "%.1f", absVal)
        return "$sign$formatted ${unit.symbol}"
    }

    fun formatVolume(ml: Int, unit: VolumeUnit): String = when (unit) {
        VolumeUnit.ML -> "$ml mL"
        VolumeUnit.L -> String.format(Locale.US, "%.2f L", ml / 1000.0)
    }

    fun formatMinuteOfDay(minuteOfDay: Int, format: ClockFormat): String {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        val hour = normalized / 60
        val minute = normalized % 60
        return when (format) {
            ClockFormat.H24 -> String.format(Locale.US, "%02d:%02d", hour, minute)
            ClockFormat.H12 -> {
                val period = if (hour < 12) "上午" else "下午"
                val h12 = when {
                    hour == 0 -> 12
                    hour > 12 -> hour - 12
                    else -> hour
                }
                String.format(Locale.US, "%s %d:%02d", period, h12, minute)
            }
        }
    }
}
