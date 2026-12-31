package com.shike.fasting.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.shike.fasting.data.local.entity.AchievementEntity
import com.shike.fasting.data.local.entity.AppPreferencesEntity
import com.shike.fasting.data.local.entity.ArticleBookmarkEntity
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.HealthArticleEntity
import com.shike.fasting.data.local.entity.MoodRecordEntity
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.data.local.entity.SleepRecordEntity
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'default_profile' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'default_profile' LIMIT 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface FastingPlanDao {
    @Query("SELECT * FROM fasting_plans ORDER BY fastingMinutes ASC")
    fun observeAll(): Flow<List<FastingPlanEntity>>

    @Query("SELECT * FROM fasting_plans ORDER BY fastingMinutes ASC")
    suspend fun getAll(): List<FastingPlanEntity>

    @Query("SELECT * FROM fasting_plans WHERE isSelected = 1 LIMIT 1")
    fun observeSelected(): Flow<FastingPlanEntity?>

    @Query("SELECT * FROM fasting_plans WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelected(): FastingPlanEntity?

    @Query("SELECT * FROM fasting_plans WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): FastingPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plans: List<FastingPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: FastingPlanEntity)

    @Query("UPDATE fasting_plans SET isSelected = 0")
    suspend fun clearSelection()

    @Query("UPDATE fasting_plans SET isSelected = 1, updatedAt = :now WHERE code = :code")
    suspend fun selectByCode(code: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM fasting_plans")
    suspend fun deleteAll()
}

@Dao
interface FastingSessionDao {
    @Query("SELECT * FROM fasting_sessions WHERE status = 'ACTIVE' ORDER BY startEpochMillis DESC LIMIT 1")
    fun observeActiveSession(): Flow<FastingSessionEntity?>

    @Query("SELECT * FROM fasting_sessions WHERE status = 'ACTIVE' ORDER BY startEpochMillis DESC LIMIT 1")
    suspend fun getActiveSession(): FastingSessionEntity?

    @Query("SELECT * FROM fasting_sessions ORDER BY startEpochMillis DESC")
    fun observeAllSessions(): Flow<List<FastingSessionEntity>>

    @Query("SELECT * FROM fasting_sessions ORDER BY startEpochMillis DESC")
    suspend fun getAllSessions(): List<FastingSessionEntity>

    @Query("SELECT * FROM fasting_sessions WHERE archiveDate = :dateKey ORDER BY startEpochMillis DESC")
    fun observeByArchiveDate(dateKey: String): Flow<List<FastingSessionEntity>>

    @Query("SELECT * FROM fasting_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FastingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: FastingSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<FastingSessionEntity>)

    @Query("DELETE FROM fasting_sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM fasting_sessions")
    suspend fun deleteAll()
}

@Dao
interface DailyCheckInDao {
    @Query("SELECT * FROM daily_check_ins ORDER BY dateKey DESC")
    fun observeAll(): Flow<List<DailyCheckInEntity>>

    @Query("SELECT * FROM daily_check_ins ORDER BY dateKey DESC")
    suspend fun getAll(): List<DailyCheckInEntity>

    @Query("SELECT * FROM daily_check_ins WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<DailyCheckInEntity?>

    @Query("SELECT * FROM daily_check_ins WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DailyCheckInEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(checkIn: DailyCheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(checkIns: List<DailyCheckInEntity>)

    @Query("DELETE FROM daily_check_ins")
    suspend fun deleteAll()
}

@Dao
interface WeightRecordDao {
    @Query("SELECT * FROM weight_records ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<WeightRecordEntity>>

    @Query("SELECT * FROM weight_records ORDER BY recordedAtMillis DESC")
    suspend fun getAll(): List<WeightRecordEntity>

    @Query("SELECT * FROM weight_records WHERE dateKey = :dateKey ORDER BY recordedAtMillis DESC")
    fun observeByDate(dateKey: String): Flow<List<WeightRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: WeightRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<WeightRecordEntity>)

    @Query("DELETE FROM weight_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM weight_records")
    suspend fun deleteAll()
}

@Dao
interface WaterRecordDao {
    @Query("SELECT * FROM water_records ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<WaterRecordEntity>>

    @Query("SELECT * FROM water_records ORDER BY recordedAtMillis DESC")
    suspend fun getAll(): List<WaterRecordEntity>

    @Query("SELECT * FROM water_records WHERE dateKey = :dateKey ORDER BY recordedAtMillis DESC")
    fun observeByDate(dateKey: String): Flow<List<WaterRecordEntity>>

    @Query("SELECT * FROM water_records WHERE dateKey = :dateKey ORDER BY recordedAtMillis DESC")
    suspend fun getByDate(dateKey: String): List<WaterRecordEntity>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_records WHERE dateKey = :dateKey")
    fun observeTotalForDate(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_records WHERE dateKey = :dateKey")
    suspend fun getTotalForDate(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: WaterRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<WaterRecordEntity>)

    @Query("DELETE FROM water_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM water_records")
    suspend fun deleteAll()
}

@Dao
interface MoodRecordDao {
    @Query("SELECT * FROM mood_records ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<MoodRecordEntity>>

    @Query("SELECT * FROM mood_records ORDER BY recordedAtMillis DESC")
    suspend fun getAll(): List<MoodRecordEntity>

    @Query("SELECT * FROM mood_records WHERE dateKey = :dateKey ORDER BY recordedAtMillis DESC LIMIT 1")
    fun observeLatestByDate(dateKey: String): Flow<MoodRecordEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: MoodRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<MoodRecordEntity>)

    @Query("DELETE FROM mood_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM mood_records")
    suspend fun deleteAll()
}

@Dao
interface SleepRecordDao {
    @Query("SELECT * FROM sleep_records ORDER BY dateKey DESC")
    fun observeAll(): Flow<List<SleepRecordEntity>>

    @Query("SELECT * FROM sleep_records ORDER BY dateKey DESC")
    suspend fun getAll(): List<SleepRecordEntity>

    @Query("SELECT * FROM sleep_records WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<SleepRecordEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: SleepRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<SleepRecordEntity>)

    @Query("DELETE FROM sleep_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sleep_records")
    suspend fun deleteAll()
}

@Dao
interface ReminderSettingDao {
    @Query("SELECT * FROM reminder_settings")
    fun observeAll(): Flow<List<ReminderSettingEntity>>

    @Query("SELECT * FROM reminder_settings")
    suspend fun getAll(): List<ReminderSettingEntity>

    @Query("SELECT * FROM reminder_settings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: ReminderSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(settings: List<ReminderSettingEntity>)

    @Query("DELETE FROM reminder_settings")
    suspend fun deleteAll()
}

@Dao
interface HealthArticleDao {
    @Query("SELECT * FROM health_articles ORDER BY id ASC")
    fun observeAll(): Flow<List<HealthArticleEntity>>

    @Query("SELECT * FROM health_articles ORDER BY id ASC")
    suspend fun getAll(): List<HealthArticleEntity>

    @Query("SELECT * FROM health_articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): HealthArticleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<HealthArticleEntity>)
}

@Dao
interface ArticleBookmarkDao {
    @Query("SELECT * FROM article_bookmarks")
    fun observeAll(): Flow<List<ArticleBookmarkEntity>>

    @Query("SELECT * FROM article_bookmarks")
    suspend fun getAll(): List<ArticleBookmarkEntity>

    @Query("SELECT * FROM article_bookmarks WHERE articleId = :articleId LIMIT 1")
    suspend fun getByArticleId(articleId: String): ArticleBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: ArticleBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(bookmarks: List<ArticleBookmarkEntity>)

    @Query("DELETE FROM article_bookmarks")
    suspend fun deleteAll()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY targetCount ASC")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements ORDER BY targetCount ASC")
    suspend fun getAll(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AchievementEntity>)

    @Update
    suspend fun update(item: AchievementEntity)

    @Query("DELETE FROM achievements")
    suspend fun deleteAll()
}

@Dao
interface AppPreferencesDao {
    @Query("SELECT * FROM app_preferences WHERE id = 'global_preferences' LIMIT 1")
    fun observePreferences(): Flow<AppPreferencesEntity?>

    @Query("SELECT * FROM app_preferences WHERE id = 'global_preferences' LIMIT 1")
    suspend fun getPreferences(): AppPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preferences: AppPreferencesEntity)
}
