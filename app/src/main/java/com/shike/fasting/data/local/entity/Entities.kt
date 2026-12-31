package com.shike.fasting.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * All 13 core Room entities include unique id, createdAt, and updatedAt timestamps.
 */

@Serializable
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "default_profile",
    val nickname: String = "",
    val avatarColorHex: Long = 0xFF28634D,
    val ageBracket: String = "",
    val heightCm: Double? = null,
    val initialWeightKg: Double? = null,
    val targetWeightKg: Double? = null,
    val goalCodesCsv: String = "",
    val wakeTimeMinutes: Int = 7 * 60 + 30,
    val sleepTimeMinutes: Int = 23 * 60,
    val breakfastTimeMinutes: Int = 8 * 60 + 30,
    val dinnerEndTimeMinutes: Int = 19 * 60 + 30,
    val weekendScheduleDifferent: Boolean = false,
    val trackOnlyMode: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "fasting_plans")
data class FastingPlanEntity(
    @PrimaryKey val id: String,
    val code: String, // 12:12, 14:10, 16:8, CUSTOM
    val title: String,
    val fastingMinutes: Int,
    val eatingMinutes: Int,
    val defaultStartMinuteOfDay: Int, // e.g., 20*60 = 1200
    val weekendStartMinuteOfDay: Int,
    val weekendFastingMinutes: Int,
    val useWeekendSplit: Boolean = false,
    val restDaysCsv: String = "", // DayOfWeek ints e.g. "6,7"
    val isSelected: Boolean = false,
    val isSocialDiningOverride: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "fasting_sessions",
    indices = [Index(value = ["status"]), Index(value = ["archiveDate"]), Index(value = ["startEpochMillis"])]
)
data class FastingSessionEntity(
    @PrimaryKey val id: String,
    val planCode: String,
    val startEpochMillis: Long,
    val targetDurationMinutes: Int,
    val endEpochMillis: Long? = null, // null when ACTIVE
    val actualDurationMinutes: Int? = null,
    val status: String, // ACTIVE, COMPLETED, ENDED_EARLY
    val archiveDate: String, // yyyy-MM-dd (actual end date for closed sessions)
    val startElapsedRealtimeMs: Long? = null, // monotonic reference for clock anomaly check
    val feelingTag: String = "",
    val note: String = "",
    val isSocialMode: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "daily_check_ins",
    indices = [Index(value = ["dateKey"], unique = true)]
)
data class DailyCheckInEntity(
    @PrimaryKey val id: String,
    val dateKey: String, // yyyy-MM-dd
    val isRestDay: Boolean = false,
    val fastingDone: Boolean = false,
    val waterDone: Boolean = false,
    val weightDone: Boolean = false,
    val feelingDone: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "weight_records",
    indices = [Index(value = ["recordedAtMillis"]), Index(value = ["dateKey"])]
)
data class WeightRecordEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val recordedAtMillis: Long,
    val weightKg: Double, // canonical storage always in kg
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "water_records",
    indices = [Index(value = ["recordedAtMillis"]), Index(value = ["dateKey"])]
)
data class WaterRecordEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val recordedAtMillis: Long,
    val amountMl: Int,
    val beverageType: String, // BeverageType.name
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "mood_records",
    indices = [Index(value = ["dateKey"])]
)
data class MoodRecordEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val recordedAtMillis: Long,
    val moodLevel: String, // MoodLevel.name
    val hungerLevel: Int? = null, // 1..5
    val energyLevel: Int? = null, // 1..5
    val symptomsCsv: String = "", // DiscomfortSymptom names
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "sleep_records",
    indices = [Index(value = ["dateKey"])]
)
data class SleepRecordEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val durationMinutes: Int,
    val bedtimeMinuteOfDay: Int? = null,
    val wakeMinuteOfDay: Int? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "reminder_settings")
data class ReminderSettingEntity(
    @PrimaryKey val id: String, // ReminderType.name
    val reminderType: String,
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 0,
    val leadTimeMinutes: Int = 15, // 5, 15, 30, or custom
    val repeatPattern: String = "DAILY", // DAILY, WEEKDAYS, WEEKENDS
    val intervalMinutes: Int = 120, // for water reminders
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "health_articles",
    indices = [Index(value = ["category"])]
)
data class HealthArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val readTimeMinutes: Int,
    val artworkKey: String,
    val keyPointsJoined: String, // separated by \n
    val bodyText: String,
    val practicalTipsJoined: String,
    val precautionsText: String,
    val sourcesJoined: String,
    val relatedIdsCsv: String,
    val stageTag: String = "ALL",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "article_bookmarks")
data class ArticleBookmarkEntity(
    @PrimaryKey val id: String, // same as articleId
    val articleId: String,
    val isBookmarked: Boolean = false,
    val lastReadAtMillis: Long? = null,
    val readCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val targetCount: Int,
    val currentProgress: Int = 0,
    val unlockedAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey val id: String = "global_preferences",
    val weightUnit: String = "KG",
    val volumeUnit: String = "ML",
    val clockFormat: String = "H24",
    val themeMode: String = "SYSTEM",
    val useDynamicColor: Boolean = false,
    val brandPalette: String = "FOREST",
    val fontScaleMultiplier: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val waterGoalMl: Int = 1800,
    val favoriteCupMl: Int = 250,
    val hideWeightNumbers: Boolean = false,
    val hideSensitiveNotifications: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val ongoingTimerNotificationEnabled: Boolean = false,
    val dndEnabled: Boolean = true,
    val dndStartMinute: Int = 22 * 60 + 30,
    val dndEndMinute: Int = 7 * 60 + 30,
    val onboardingCompleted: Boolean = false,
    val articleFontScale: Float = 1.0f,
    val articleDarkReader: Boolean = false,
    val healthConnectSyncEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
