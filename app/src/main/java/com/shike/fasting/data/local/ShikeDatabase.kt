package com.shike.fasting.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shike.fasting.data.local.dao.AchievementDao
import com.shike.fasting.data.local.dao.AppPreferencesDao
import com.shike.fasting.data.local.dao.ArticleBookmarkDao
import com.shike.fasting.data.local.dao.DailyCheckInDao
import com.shike.fasting.data.local.dao.FastingPlanDao
import com.shike.fasting.data.local.dao.FastingSessionDao
import com.shike.fasting.data.local.dao.HealthArticleDao
import com.shike.fasting.data.local.dao.MoodRecordDao
import com.shike.fasting.data.local.dao.ReminderSettingDao
import com.shike.fasting.data.local.dao.SleepRecordDao
import com.shike.fasting.data.local.dao.UserProfileDao
import com.shike.fasting.data.local.dao.WaterRecordDao
import com.shike.fasting.data.local.dao.WeightRecordDao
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
import com.shike.fasting.data.seed.DefaultSeedFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserProfileEntity::class,
        FastingPlanEntity::class,
        FastingSessionEntity::class,
        DailyCheckInEntity::class,
        WeightRecordEntity::class,
        WaterRecordEntity::class,
        MoodRecordEntity::class,
        SleepRecordEntity::class,
        ReminderSettingEntity::class,
        HealthArticleEntity::class,
        ArticleBookmarkEntity::class,
        AchievementEntity::class,
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ShikeDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun fastingPlanDao(): FastingPlanDao
    abstract fun fastingSessionDao(): FastingSessionDao
    abstract fun dailyCheckInDao(): DailyCheckInDao
    abstract fun weightRecordDao(): WeightRecordDao
    abstract fun waterRecordDao(): WaterRecordDao
    abstract fun moodRecordDao(): MoodRecordDao
    abstract fun sleepRecordDao(): SleepRecordDao
    abstract fun reminderSettingDao(): ReminderSettingDao
    abstract fun healthArticleDao(): HealthArticleDao
    abstract fun articleBookmarkDao(): ArticleBookmarkDao
    abstract fun achievementDao(): AchievementDao
    abstract fun appPreferencesDao(): AppPreferencesDao

    companion object {
        const val DB_NAME = "shike_fasting_local.db"

        /**
         * Explicit forward-only migration registry. Never use fallbackToDestructiveMigration
         * so user health history is strictly preserved across app upgrades.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            // Future migrations (e.g., MIGRATION_1_2) are registered here without dropping user data.
        )

        @Volatile
        private var instance: ShikeDatabase? = null

        fun getInstance(context: Context): ShikeDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): ShikeDatabase {
            return Room.databaseBuilder(context, ShikeDatabase::class.java, DB_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialStaticData(getInstance(context))
                        }
                    }
                })
                .build()
        }

        /**
         * Seeds only static reference data (plans, 20 knowledge articles, reminder defaults,
         * achievements, default profile & preferences) — NEVER fake user health records!
         */
        suspend fun seedInitialStaticData(db: ShikeDatabase) {
            if (db.userProfileDao().getProfile() == null) {
                db.userProfileDao().upsert(UserProfileEntity())
            }
            if (db.appPreferencesDao().getPreferences() == null) {
                db.appPreferencesDao().upsert(AppPreferencesEntity())
            }
            if (db.fastingPlanDao().getAll().isEmpty()) {
                db.fastingPlanDao().upsertAll(DefaultSeedFactory.defaultPlans())
            }
            if (db.reminderSettingDao().getAll().isEmpty()) {
                db.reminderSettingDao().upsertAll(DefaultSeedFactory.defaultReminders())
            }
            if (db.achievementDao().getAll().isEmpty()) {
                db.achievementDao().upsertAll(DefaultSeedFactory.defaultAchievements())
            }
            // Always ensure all 20 built-in offline articles are present
            db.healthArticleDao().upsertAll(DefaultSeedFactory.defaultArticles())
        }
    }
}
