package com.shike.fasting.data.repository

import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.local.entity.AchievementEntity
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.MoodRecordEntity
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.data.local.entity.SleepRecordEntity
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import com.shike.fasting.domain.model.BeverageType
import com.shike.fasting.domain.model.DiscomfortSymptom
import com.shike.fasting.domain.model.MoodLevel
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class HealthRepository(
    private val db: ShikeDatabase,
    private val onHealthDataChanged: suspend () -> Unit = {}
) {
    private val profileDao = db.userProfileDao()
    private val weightDao = db.weightRecordDao()
    private val waterDao = db.waterRecordDao()
    private val moodDao = db.moodRecordDao()
    private val sleepDao = db.sleepRecordDao()
    private val checkInDao = db.dailyCheckInDao()
    private val reminderDao = db.reminderSettingDao()
    private val achievementDao = db.achievementDao()

    val profileFlow: Flow<UserProfileEntity?> = profileDao.observeProfile()
    val allWeightsFlow: Flow<List<WeightRecordEntity>> = weightDao.observeAll()
    val allWaterFlow: Flow<List<WaterRecordEntity>> = waterDao.observeAll()
    val allMoodsFlow: Flow<List<MoodRecordEntity>> = moodDao.observeAll()
    val allSleepsFlow: Flow<List<SleepRecordEntity>> = sleepDao.observeAll()
    val allCheckInsFlow: Flow<List<DailyCheckInEntity>> = checkInDao.observeAll()
    val remindersFlow: Flow<List<ReminderSettingEntity>> = reminderDao.observeAll()
    val achievementsFlow: Flow<List<AchievementEntity>> = achievementDao.observeAll()

    fun observeTodayWaterTotal(dateKey: String = DateTimeUtils.localDateKey()): Flow<Int> =
        waterDao.observeTotalForDate(dateKey)

    fun observeWaterForDate(dateKey: String): Flow<List<WaterRecordEntity>> =
        waterDao.observeByDate(dateKey)

    suspend fun getProfile(): UserProfileEntity =
        profileDao.getProfile() ?: UserProfileEntity().also { profileDao.upsert(it) }

    suspend fun saveProfile(profile: UserProfileEntity) {
        profileDao.upsert(profile.copy(updatedAt = System.currentTimeMillis()))
    }

    // --- Weight ---
    suspend fun addWeightRecord(
        weightKg: Double,
        recordedAtMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): WeightRecordEntity {
        val clampedKg = weightKg.coerceIn(20.0, 300.0)
        val date = Instant.ofEpochMilli(recordedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val dateKey = DateTimeUtils.localDateKey(date)
        val now = System.currentTimeMillis()
        val entity = WeightRecordEntity(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            recordedAtMillis = recordedAtMillis,
            weightKg = clampedKg,
            note = note,
            createdAt = now,
            updatedAt = now
        )
        weightDao.upsert(entity)
        val profile = getProfile()
        if (profile.initialWeightKg == null) {
            profileDao.upsert(profile.copy(initialWeightKg = clampedKg, updatedAt = now))
        }
        updateCheckInFlag(dateKey) { it.copy(weightDone = true) }
        refreshAchievements()
        onHealthDataChanged()
        return entity
    }

    suspend fun updateWeightRecord(record: WeightRecordEntity) {
        val date = Instant.ofEpochMilli(record.recordedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        weightDao.upsert(
            record.copy(
                dateKey = DateTimeUtils.localDateKey(date),
                weightKg = record.weightKg.coerceIn(20.0, 300.0),
                updatedAt = System.currentTimeMillis()
            )
        )
        onHealthDataChanged()
    }

    suspend fun deleteWeightRecord(record: WeightRecordEntity) {
        weightDao.deleteById(record.id)
        onHealthDataChanged()
    }

    suspend fun restoreWeightRecord(record: WeightRecordEntity) {
        weightDao.upsert(record)
        onHealthDataChanged()
    }

    // --- Water ---
    suspend fun addWaterRecord(
        amountMl: Int,
        beverageType: BeverageType = BeverageType.PLAIN_WATER,
        recordedAtMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ): WaterRecordEntity {
        val clamped = amountMl.coerceIn(10, 2000)
        val date = Instant.ofEpochMilli(recordedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val dateKey = DateTimeUtils.localDateKey(date)
        val now = System.currentTimeMillis()
        val entity = WaterRecordEntity(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            recordedAtMillis = recordedAtMillis,
            amountMl = clamped,
            beverageType = beverageType.name,
            note = note,
            createdAt = now,
            updatedAt = now
        )
        waterDao.upsert(entity)
        updateCheckInFlag(dateKey) { it.copy(waterDone = true) }
        refreshAchievements()
        onHealthDataChanged()
        return entity
    }

    suspend fun updateWaterRecord(record: WaterRecordEntity) {
        waterDao.upsert(
            record.copy(
                amountMl = record.amountMl.coerceIn(10, 2000),
                updatedAt = System.currentTimeMillis()
            )
        )
        onHealthDataChanged()
    }

    suspend fun deleteWaterRecord(record: WaterRecordEntity) {
        waterDao.deleteById(record.id)
        onHealthDataChanged()
    }

    suspend fun restoreWaterRecord(record: WaterRecordEntity) {
        waterDao.upsert(record)
        onHealthDataChanged()
    }

    suspend fun getWaterTotalForDate(dateKey: String = DateTimeUtils.localDateKey()): Int =
        waterDao.getTotalForDate(dateKey)

    // --- Daily Check-In, Mood & Sleep ---
    suspend fun saveBodyFeelingAndSleep(
        date: LocalDate = LocalDate.now(),
        mood: MoodLevel?,
        hungerLevel: Int?,
        energyLevel: Int?,
        symptoms: Set<DiscomfortSymptom>,
        sleepDurationMinutes: Int?,
        note: String
    ) {
        val dateKey = DateTimeUtils.localDateKey(date)
        val now = System.currentTimeMillis()
        if (mood != null || hungerLevel != null || energyLevel != null || symptoms.isNotEmpty() || note.isNotBlank()) {
            moodDao.upsert(
                MoodRecordEntity(
                    id = "mood_$dateKey",
                    dateKey = dateKey,
                    recordedAtMillis = now,
                    moodLevel = (mood ?: MoodLevel.NEUTRAL).name,
                    hungerLevel = hungerLevel?.coerceIn(1, 5),
                    energyLevel = energyLevel?.coerceIn(1, 5),
                    symptomsCsv = symptoms.joinToString(",") { it.name },
                    note = note,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        if (sleepDurationMinutes != null && sleepDurationMinutes > 0) {
            sleepDao.upsert(
                SleepRecordEntity(
                    id = "sleep_$dateKey",
                    dateKey = dateKey,
                    durationMinutes = sleepDurationMinutes.coerceIn(30, 20 * 60),
                    note = note,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        updateCheckInFlag(dateKey) {
            it.copy(
                feelingDone = true,
                note = if (note.isNotBlank()) note else it.note
            )
        }
        refreshAchievements()
        onHealthDataChanged()
    }

    suspend fun toggleRestDay(date: LocalDate) {
        val dateKey = DateTimeUtils.localDateKey(date)
        updateCheckInFlag(dateKey) { it.copy(isRestDay = !it.isRestDay) }
        onHealthDataChanged()
    }

    suspend fun saveDailyNote(date: LocalDate, note: String) {
        val dateKey = DateTimeUtils.localDateKey(date)
        updateCheckInFlag(dateKey) { it.copy(note = note) }
    }

    suspend fun saveReminderSetting(setting: ReminderSettingEntity) {
        reminderDao.upsert(setting.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun getAllReminders(): List<ReminderSettingEntity> = reminderDao.getAll()

    suspend fun markWeeklySummaryViewed() {
        val now = System.currentTimeMillis()
        val list = achievementDao.getAll()
        val target = list.firstOrNull { it.code == "WEEKLY_SUMMARY" } ?: return
        if (target.unlockedAtMillis == null) {
            achievementDao.update(
                target.copy(currentProgress = 1, unlockedAtMillis = now, updatedAt = now)
            )
        }
    }

    /**
     * Updates gentle habit achievements from real persisted data.
     */
    suspend fun refreshAchievements() {
        val now = System.currentTimeMillis()
        val sessions = db.fastingSessionDao().getAllSessions().filter { it.endEpochMillis != null }
        val waters = waterDao.getAll()
        val weights = weightDao.getAll()
        val moods = moodDao.getAll()
        val sleeps = sleepDao.getAll()

        val activeDates = buildSet {
            sessions.forEach { add(it.archiveDate) }
            waters.forEach { add(it.dateKey) }
            weights.forEach { add(it.dateKey) }
            moods.forEach { add(it.dateKey) }
            sleeps.forEach { add(it.dateKey) }
        }
        val waterDays = waters.map { it.dateKey }.distinct().size
        val rhythmDays = (moods.map { it.dateKey } + sleeps.map { it.dateKey }).distinct().size

        val current = achievementDao.getAll()
        current.forEach { ach ->
            val progress = when (ach.code) {
                "FIRST_RECORD" -> sessions.size.coerceAtMost(ach.targetCount)
                "DAYS_7", "DAYS_30" -> activeDates.size.coerceAtMost(ach.targetCount)
                "HYDRATION_5" -> waterDays.coerceAtMost(ach.targetCount)
                "REGULAR_RHYTHM" -> rhythmDays.coerceAtMost(ach.targetCount)
                else -> ach.currentProgress
            }
            val unlocked = ach.unlockedAtMillis ?: if (progress >= ach.targetCount) now else null
            if (progress != ach.currentProgress || unlocked != ach.unlockedAtMillis) {
                achievementDao.update(
                    ach.copy(currentProgress = progress, unlockedAtMillis = unlocked, updatedAt = now)
                )
            }
        }
    }

    private suspend fun updateCheckInFlag(
        dateKey: String,
        transform: (DailyCheckInEntity) -> DailyCheckInEntity
    ) {
        val now = System.currentTimeMillis()
        val existing = checkInDao.getByDate(dateKey) ?: DailyCheckInEntity(
            id = "checkin_$dateKey",
            dateKey = dateKey,
            createdAt = now,
            updatedAt = now
        )
        checkInDao.upsert(transform(existing).copy(updatedAt = now))
    }
}
