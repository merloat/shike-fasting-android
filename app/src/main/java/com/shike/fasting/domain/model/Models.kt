package com.shike.fasting.domain.model

import com.shike.fasting.designSystem.components.BodyStageArtworkType
import kotlinx.serialization.Serializable

@Serializable
enum class WeightUnit(val symbol: String, val label: String) {
    KG("kg", "公斤 (kg)"),
    JIN("斤", "斤"),
    LB("lb", "磅 (lb)")
}

@Serializable
enum class VolumeUnit(val symbol: String, val label: String) {
    ML("mL", "毫升 (mL)"),
    L("L", "升 (L)")
}

@Serializable
enum class ClockFormat(val label: String) {
    H24("24小时制"),
    H12("12小时制")
}

@Serializable
enum class FastingPlanType(
    val code: String,
    val displayName: String,
    val defaultFastMinutes: Int,
    val defaultEatingMinutes: Int
) {
    PLAN_12_12("12:12", "12:12 温和节律", 12 * 60, 12 * 60),
    PLAN_14_10("14:10", "14:10 平衡节律", 14 * 60, 10 * 60),
    PLAN_16_8("16:8", "16:8 经典限时", 16 * 60, 8 * 60),
    CUSTOM("CUSTOM", "自定义方案", 14 * 60, 10 * 60);

    companion object {
        fun fromCode(code: String): FastingPlanType =
            entries.firstOrNull { it.code == code } ?: PLAN_14_10
    }
}

@Serializable
enum class FastingSessionStatus {
    ACTIVE,
    COMPLETED,
    ENDED_EARLY
}

@Serializable
enum class BeverageType(
    val label: String,
    val hasCalories: Boolean,
    val hydrationFactor: Double
) {
    PLAIN_WATER("白水", false, 1.0),
    SPARKLING_WATER("气泡水", false, 1.0),
    UNSWEETENED_TEA("无糖茶", false, 1.0),
    BLACK_COFFEE("黑咖啡", false, 0.95),
    OTHER_DRINK("其他饮品", true, 0.85)
}

@Serializable
enum class MoodLevel(val label: String, val score: Int) {
    GREAT("很好", 5),
    GOOD("不错", 4),
    NEUTRAL("一般", 3),
    TIRED("疲惫", 2),
    UNCOMFORTABLE("不舒服", 1)
}

@Serializable
enum class DiscomfortSymptom(val label: String, val isSevereEmergency: Boolean = false) {
    MILD_HUNGER("轻微饥饿"),
    DIZZINESS("明显头晕"),
    TREMORS("手抖或乏力"),
    COLD_SWEAT("出冷汗"),
    NAUSEA("恶心或心慌"),
    FAINTING("意识模糊或晕厥倾向", isSevereEmergency = true)
}

@Serializable
enum class ReminderType(val title: String, val subtitle: String) {
    FAST_UPCOMING("断食即将开始", "在计划开始断食前温和提醒"),
    FAST_START("断食开始时间", "到达今日计划开始断食的时间"),
    FAST_GOAL_REACHED("断食目标完成", "达到本次断食计划时长后提醒确认"),
    EATING_WINDOW_ENDING("进食窗口即将结束", "在进食窗口结束前提前提醒"),
    WATER_REMINDER("饮水提醒", "间隔提醒补水，达标后当日自动暂停"),
    WEIGHT_REMINDER("称重提醒", "按你的习惯时间提醒记录体重"),
    DAILY_CHECKIN("每日打卡提醒", "记录身体感受、精力与睡眠"),
    WEEKLY_REPORT("每周健康报告", "每周定时查看基于真实记录的总结")
}

@Serializable
enum class RepeatPattern(val label: String) {
    DAILY("每天"),
    WEEKDAYS("工作日"),
    WEEKENDS("周末")
}

@Serializable
enum class GoalOption(val label: String, val description: String) {
    REGULAR_EATING("建立规律饮食习惯", "固定三餐与作息节奏"),
    WEIGHT_MANAGEMENT("管理体重", "关注长期平稳变化趋势"),
    REDUCE_LATE_EATING("减少夜间进食", "睡前留出更舒适的消化时间"),
    IMPROVE_RHYTHM("改善生活节奏", "让饮食与睡眠更协调"),
    LEARN_FASTING("了解轻断食", "先从温和方案和科普开始"),
    TRACK_ONLY("仅记录健康数据", "不开启断食计时，专注饮水体重与作息")
}

@Serializable
enum class AgeBracket(val label: String, val isMinor: Boolean = false) {
    UNDER_18("18岁以下", isMinor = true),
    AGE_18_29("18–29岁"),
    AGE_30_44("30–44岁"),
    AGE_45_59("45–59岁"),
    AGE_60_PLUS("60岁及以上")
}

data class BodyStageTopic(
    val id: String,
    val order: Int,
    val artwork: BodyStageArtworkType,
    val title: String,
    val typicalWindowLabel: String,
    val minReferenceHour: Float,
    val maxReferenceHour: Float,
    val oneLineSummary: String,
    val scientificExplanation: String,
    val possibleSensations: List<String>,
    val dailyPrecautions: List<String>,
    val sourceCitation: String
)

data class PlanCatalogItem(
    val type: FastingPlanType,
    val title: String,
    val fastingHoursLabel: String,
    val eatingHoursLabel: String,
    val defaultStartMinuteOfDay: Int,
    val fastingMinutes: Int,
    val sampleSchedule: String,
    val convenienceNote: String,
    val potentialBenefits: List<String>,
    val commonChallenges: List<String>,
    val precautions: List<String>,
    val scientificBasis: String
)

data class WeeklyInsight(
    val id: String,
    val title: String,
    val statement: String,
    val calculationBasis: String
)

enum class SafetyAlertLevel {
    NONE,
    GENTLE_CAUTION,
    STOP_FAST_RECOMMENDED,
    EMERGENCY_HELP
}

data class SafetyGuidance(
    val level: SafetyAlertLevel,
    val title: String,
    val message: String,
    val actions: List<String>
)
