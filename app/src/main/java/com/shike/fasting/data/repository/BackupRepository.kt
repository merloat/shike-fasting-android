package com.shike.fasting.data.repository

import androidx.room.withTransaction
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.local.entity.AchievementEntity
import com.shike.fasting.data.local.entity.AppPreferencesEntity
import com.shike.fasting.data.local.entity.ArticleBookmarkEntity
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.MoodRecordEntity
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.data.local.entity.SleepRecordEntity
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class ShikeBackupBundle(
    val formatVersion: Int = 1,
    val appId: String = "com.shike.fasting",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val userProfile: UserProfileEntity? = null,
    val fastingPlans: List<FastingPlanEntity> = emptyList(),
    val fastingSessions: List<FastingSessionEntity> = emptyList(),
    val dailyCheckIns: List<DailyCheckInEntity> = emptyList(),
    val weightRecords: List<WeightRecordEntity> = emptyList(),
    val waterRecords: List<WaterRecordEntity> = emptyList(),
    val moodRecords: List<MoodRecordEntity> = emptyList(),
    val sleepRecords: List<SleepRecordEntity> = emptyList(),
    val reminderSettings: List<ReminderSettingEntity> = emptyList(),
    val articleBookmarks: List<ArticleBookmarkEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val appPreferences: AppPreferencesEntity? = null
)

data class BackupImportPreview(
    val bundle: ShikeBackupBundle,
    val totalIncomingSessions: Int,
    val duplicateSessions: Int,
    val totalIncomingWeights: Int,
    val duplicateWeights: Int,
    val totalIncomingWaters: Int,
    val duplicateWaters: Int,
    val totalIncomingCheckIns: Int
)

sealed interface BackupParseResult {
    data class Valid(val preview: BackupImportPreview) : BackupParseResult
    data class Invalid(val reason: String) : BackupParseResult
}

enum class RestoreMode {
    MERGE_DEDUPLICATE,
    REPLACE_ALL
}

object BackupCodec {
    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(bundle: ShikeBackupBundle): String = json.encodeToString(bundle)

    fun decode(rawJson: String): Result<ShikeBackupBundle> = runCatching {
        val parsed = json.decodeFromString<ShikeBackupBundle>(rawJson)
        require(parsed.formatVersion in 1..2) { "不支持的备份文件版本：v${parsed.formatVersion}" }
        require(parsed.appId == "com.shike.fasting") { "该 JSON 文件不是「食刻」导出的备份文件。" }
        // Sanity check records
        parsed.fastingSessions.forEach { s ->
            if (s.endEpochMillis != null) {
                require(s.endEpochMillis > s.startEpochMillis) { "备份文件中包含结束时间早于开始时间的异常断食记录。" }
            }
        }
        parsed.weightRecords.forEach { w ->
            require(w.weightKg in 15.0..350.0) { "备份文件中包含超出合理范围的体重记录。" }
        }
        parsed.waterRecords.forEach { w ->
            require(w.amountMl in 1..5000) { "备份文件中包含异常饮水容量。" }
        }
        parsed
    }

    fun exportToCsv(bundle: ShikeBackupBundle): String {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())
        val sb = StringBuilder()
        sb.appendLine("# Shike Health Data CSV Export")
        sb.appendLine("record_type,date,start_or_time,end_time,value_1,value_2,note")

        bundle.fastingSessions.forEach { s ->
            val startStr = fmt.format(Instant.ofEpochMilli(s.startEpochMillis))
            val endStr = s.endEpochMillis?.let { fmt.format(Instant.ofEpochMilli(it)) } ?: "ACTIVE"
            sb.appendLine("FASTING,${s.archiveDate},$startStr,$endStr,${s.planCode},${s.actualDurationMinutes ?: 0}min,${csvEscape(s.note)}")
        }
        bundle.weightRecords.forEach { w ->
            val t = fmt.format(Instant.ofEpochMilli(w.recordedAtMillis))
            sb.appendLine("WEIGHT,${w.dateKey},$t,,${w.weightKg}kg,,${csvEscape(w.note)}")
        }
        bundle.waterRecords.forEach { w ->
            val t = fmt.format(Instant.ofEpochMilli(w.recordedAtMillis))
            sb.appendLine("WATER,${w.dateKey},$t,,${w.amountMl}mL,${w.beverageType},${csvEscape(w.note)}")
        }
        bundle.moodRecords.forEach { m ->
            val t = fmt.format(Instant.ofEpochMilli(m.recordedAtMillis))
            sb.appendLine("MOOD,${m.dateKey},$t,,${m.moodLevel},hunger=${m.hungerLevel ?: ""}/energy=${m.energyLevel ?: ""},${csvEscape(m.note)}")
        }
        bundle.sleepRecords.forEach { sl ->
            sb.appendLine("SLEEP,${sl.dateKey},,,${sl.durationMinutes}min,,${csvEscape(sl.note)}")
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }
}

class BackupRepository(private val db: ShikeDatabase) {

    suspend fun createBackupBundle(): ShikeBackupBundle {
        return ShikeBackupBundle(
            exportedAtMillis = System.currentTimeMillis(),
            userProfile = db.userProfileDao().getProfile(),
            fastingPlans = db.fastingPlanDao().getAll(),
            fastingSessions = db.fastingSessionDao().getAllSessions(),
            dailyCheckIns = db.dailyCheckInDao().getAll(),
            weightRecords = db.weightRecordDao().getAll(),
            waterRecords = db.waterRecordDao().getAll(),
            moodRecords = db.moodRecordDao().getAll(),
            sleepRecords = db.sleepRecordDao().getAll(),
            reminderSettings = db.reminderSettingDao().getAll(),
            articleBookmarks = db.articleBookmarkDao().getAll(),
            achievements = db.achievementDao().getAll(),
            appPreferences = db.appPreferencesDao().getPreferences()
        )
    }

    suspend fun exportJsonString(): String = BackupCodec.encode(createBackupBundle())

    suspend fun exportCsvString(): String = BackupCodec.exportToCsv(createBackupBundle())

    suspend fun inspectBackupJson(rawJson: String): BackupParseResult {
        val decoded = BackupCodec.decode(rawJson)
        val bundle = decoded.getOrElse { err ->
            return BackupParseResult.Invalid(err.message ?: "无法解析 JSON 备份文件，请确认文件格式正确。")
        }

        val existingSessionIds = db.fastingSessionDao().getAllSessions().map { it.id }.toSet()
        val existingWeightIds = db.weightRecordDao().getAll().map { it.id }.toSet()
        val existingWaterIds = db.waterRecordDao().getAll().map { it.id }.toSet()

        val dupSessions = bundle.fastingSessions.count { it.id in existingSessionIds }
        val dupWeights = bundle.weightRecords.count { it.id in existingWeightIds }
        val dupWaters = bundle.waterRecords.count { it.id in existingWaterIds }

        return BackupParseResult.Valid(
            BackupImportPreview(
                bundle = bundle,
                totalIncomingSessions = bundle.fastingSessions.size,
                duplicateSessions = dupSessions,
                totalIncomingWeights = bundle.weightRecords.size,
                duplicateWeights = dupWeights,
                totalIncomingWaters = bundle.waterRecords.size,
                duplicateWaters = dupWaters,
                totalIncomingCheckIns = bundle.dailyCheckIns.size
            )
        )
    }

    suspend fun applyBackup(bundle: ShikeBackupBundle, mode: RestoreMode) {
        db.withTransaction {
            if (mode == RestoreMode.REPLACE_ALL) {
                db.fastingSessionDao().deleteAll()
                db.weightRecordDao().deleteAll()
                db.waterRecordDao().deleteAll()
                db.moodRecordDao().deleteAll()
                db.sleepRecordDao().deleteAll()
                db.dailyCheckInDao().deleteAll()
                db.articleBookmarkDao().deleteAll()
            }

            bundle.userProfile?.let { db.userProfileDao().upsert(it) }
            if (bundle.fastingPlans.isNotEmpty()) db.fastingPlanDao().upsertAll(bundle.fastingPlans)

            // Deduplicate by unique ID & prevent multiple active sessions
            val existingSessions = db.fastingSessionDao().getAllSessions()
            val hasActive = existingSessions.any { it.endEpochMillis == null }
            val filteredSessions = bundle.fastingSessions.filter { incoming ->
                !(hasActive && incoming.endEpochMillis == null && existingSessions.none { it.id == incoming.id })
            }
            if (filteredSessions.isNotEmpty()) db.fastingSessionDao().upsertAll(filteredSessions)
            if (bundle.dailyCheckIns.isNotEmpty()) db.dailyCheckInDao().upsertAll(bundle.dailyCheckIns)
            if (bundle.weightRecords.isNotEmpty()) db.weightRecordDao().upsertAll(bundle.weightRecords)
            if (bundle.waterRecords.isNotEmpty()) db.waterRecordDao().upsertAll(bundle.waterRecords)
            if (bundle.moodRecords.isNotEmpty()) db.moodRecordDao().upsertAll(bundle.moodRecords)
            if (bundle.sleepRecords.isNotEmpty()) db.sleepRecordDao().upsertAll(bundle.sleepRecords)
            if (bundle.reminderSettings.isNotEmpty()) db.reminderSettingDao().upsertAll(bundle.reminderSettings)
            if (bundle.articleBookmarks.isNotEmpty()) db.articleBookmarkDao().upsertAll(bundle.articleBookmarks)
            if (bundle.achievements.isNotEmpty()) db.achievementDao().upsertAll(bundle.achievements)
            bundle.appPreferences?.let { db.appPreferencesDao().upsert(it) }
        }
    }

    suspend fun clearAllUserHealthData() {
        db.withTransaction {
            db.fastingSessionDao().deleteAll()
            db.weightRecordDao().deleteAll()
            db.waterRecordDao().deleteAll()
            db.moodRecordDao().deleteAll()
            db.sleepRecordDao().deleteAll()
            db.dailyCheckInDao().deleteAll()
            db.articleBookmarkDao().deleteAll()
            db.achievementDao().deleteAll()
            db.userProfileDao().deleteAll()
        }
        ShikeDatabase.seedInitialStaticData(db)
    }
}
