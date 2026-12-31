package com.shike.fasting.domain.engine

import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.WeeklyInsight
import com.shike.fasting.domain.model.WeightUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

data class WeeklySessionInput(
    val planCode: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val actualDurationMinutes: Int,
    val reachedGoal: Boolean
)

data class WeeklyCheckInInput(
    val localDate: LocalDate,
    val energyLevel: Int?,
    val sleepMinutes: Int?,
    val planCode: String?
)

/**
 * Pure local rule-based weekly health summary generator.
 * - Uses only real persisted records; never invents data.
 * - Never claims causation from correlation and never provides medical diagnoses.
 * - Always exposes the exact calculation basis ("计算依据") for transparency.
 */
object WeeklySummaryEngine {

    fun generateInsights(
        sessionsThisWeek: List<WeeklySessionInput>,
        weightsAll: List<WeightSampleInput>,
        waterTotalsThisWeekMl: List<Int>,
        waterGoalMl: Int,
        checkInsThisWeek: List<WeeklyCheckInInput>,
        plannedStartMinuteOfDay: Int,
        weightUnit: WeightUnit,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WeeklyInsight> {
        val insights = mutableListOf<WeeklyInsight>()

        // 1. Fasting cadence summary
        if (sessionsThisWeek.isNotEmpty()) {
            val count = sessionsThisWeek.size
            val avgMinutes = sessionsThisWeek.map { it.actualDurationMinutes }.average().roundToInt()
            val metCount = sessionsThisWeek.count { it.reachedGoal }
            insights += WeeklyInsight(
                id = "fasting_cadence",
                title = "本周断食节奏",
                statement = "本周你记录了 ${count} 次断食，平均时长为 ${FastingTimerEngine.formatMinutesZh(avgMinutes)}，其中 ${metCount} 次达到原计划时长。",
                calculationBasis = "统计近 7 天内已结束的 ${count} 条断食记录的实际起止时间差并取算术平均值（不重复统计跨日记录）。"
            )
        }

        // 2. Weight 7-day rolling comparison (only when both windows have real data)
        val weightSummary = WeightAnalytics.buildSummary(
            allRecords = weightsAll,
            range = WeightTimeRange.DAYS_7,
            unit = weightUnit,
            targetWeightKg = null,
            today = today,
            zoneId = zoneId
        )
        val avgKg = weightSummary.averageKg
        val deltaPrevKg = weightSummary.vsPreviousPeriodAvgDeltaKg
        if (avgKg != null && deltaPrevKg != null) {
            val absDelta = UnitConverter.formatWeight(abs(deltaPrevKg), weightUnit)
            val direction = when {
                deltaPrevKg > 0.05 -> "上升了 $absDelta"
                deltaPrevKg < -0.05 -> "变化了 -$absDelta"
                else -> "基本保持平稳"
            }
            insights += WeeklyInsight(
                id = "weight_trend",
                title = "体重周期对比",
                statement = "最近 7 天的平均体重为 ${UnitConverter.formatWeight(avgKg, weightUnit)}，相比上一个 7 天周期${direction}。",
                calculationBasis = "按每日最后一条体重记录计算近 7 天与前 7 天的有效数据均值，未记录日期不补零。"
            )
        }

        // 3. Evening start time regularity observation
        if (sessionsThisWeek.size >= 2) {
            val laterDays = sessionsThisWeek.count { s ->
                val localTime = Instant.ofEpochMilli(s.startEpochMillis).atZone(zoneId).toLocalTime()
                val startMin = localTime.hour * 60 + localTime.minute
                val diff = circularMinuteDiff(startMin, plannedStartMinuteOfDay)
                diff >= 45
            }
            if (laterDays >= 2) {
                insights += WeeklyInsight(
                    id = "dinner_timing",
                    title = "晚间开断时间观察",
                    statement = "本周有 ${laterDays} 次断食的开始时间比你的常规计划晚了 45 分钟以上，若夜间较忙可考虑微调窗口。",
                    calculationBasis = "将本周各次断食实际开始时刻与默认计划开始时刻做环形时间差对比。"
                )
            }
        }

        // 4. Hydration observation
        val activeWaterDays = waterTotalsThisWeekMl.filter { it > 0 }
        if (activeWaterDays.isNotEmpty()) {
            val avgMl = activeWaterDays.average().roundToInt()
            val metDays = activeWaterDays.count { it >= waterGoalMl }
            insights += WeeklyInsight(
                id = "hydration_trend",
                title = "饮水记录回顾",
                statement = "本周有 ${activeWaterDays.size} 天记录了饮水，有记录日的平均饮水量约 ${avgMl} mL，其中 ${metDays} 天达到当前目标。",
                calculationBasis = "仅统计实际有饮水记录的日期总量并除以记录天数（${activeWaterDays.size} 天），目标参考值 ${waterGoalMl} mL。"
            )
        }

        // 5. Energy rating paired with plan usage (explicitly phrased as observation, not causation)
        val ratedByPlan = checkInsThisWeek
            .filter { it.energyLevel != null && it.planCode != null }
            .groupBy { it.planCode!! }
            .filterValues { it.size >= 2 }
        if (ratedByPlan.isNotEmpty()) {
            val bestEntry = ratedByPlan.maxByOrNull { (_, list) ->
                list.mapNotNull { it.energyLevel }.average()
            }
            if (bestEntry != null) {
                val planLabel = FastingPlanType.fromCode(bestEntry.key).code
                val avgEnergy = bestEntry.value.mapNotNull { it.energyLevel }.average()
                insights += WeeklyInsight(
                    id = "energy_observation",
                    title = "主观精力记录观察",
                    statement = "最近几次记录中，你在 $planLabel 方案下填写的精力评分均值约 ${String.format("%.1f", avgEnergy)}/5（仅反映个人主观记录，受睡眠与工作负荷等多因素影响）。",
                    calculationBasis = "汇总本周同时填写了精力评分（1–5分）与对应方案的 ${bestEntry.value.size} 天记录计算均值。"
                )
            }
        }

        if (insights.isEmpty()) {
            insights += WeeklyInsight(
                id = "empty_weekly",
                title = "等待积累本周数据",
                statement = "目前本周记录还比较少，完成几次断食、饮水或身体感受记录后，这里会自动生成基于真实数据的周回顾。",
                calculationBasis = "当本周存在真实断食、饮水、体重或打卡记录时触发本地规则统计。"
            )
        }

        return insights
    }

    private fun circularMinuteDiff(actualMin: Int, plannedMin: Int): Int {
        var diff = actualMin - plannedMin
        if (diff < -720) diff += 1440
        if (diff > 720) diff -= 1440
        return diff
    }
}
