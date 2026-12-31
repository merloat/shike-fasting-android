package com.shike.fasting

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.repository.BackupParseResult
import com.shike.fasting.data.repository.BackupRepository
import com.shike.fasting.data.repository.FastingRepository
import com.shike.fasting.data.repository.HealthRepository
import com.shike.fasting.data.repository.RepoResult
import com.shike.fasting.data.repository.RestoreMode
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.model.BeverageType
import com.shike.fasting.domain.model.FastingSessionStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShikeInstrumentedTests {

    private lateinit var db: ShikeDatabase
    private lateinit var fastingRepo: FastingRepository
    private lateinit var healthRepo: HealthRepository
    private lateinit var backupRepo: BackupRepository

    @Before
    fun setUp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, ShikeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ShikeDatabase.seedInitialStaticData(db)
        fastingRepo = FastingRepository(db)
        healthRepo = HealthRepository(db)
        backupRepo = BackupRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun test07_waterTwoCups250MlAndUndoRestores250Ml() = runBlocking {
        val r1 = healthRepo.addWaterRecord(250, BeverageType.PLAIN_WATER)
        val r2 = healthRepo.addWaterRecord(250, BeverageType.PLAIN_WATER)
        assertEquals(500, healthRepo.getWaterTotalForDate(r1.dateKey))

        // Undo second 250mL entry
        healthRepo.deleteWaterRecord(r2)
        assertEquals(250, healthRepo.getWaterTotalForDate(r1.dateKey))
    }

    @Test
    fun test02_04_05_realRoomFastingLifecycleAndRecovery() = runBlocking {
        val now = System.currentTimeMillis()
        val tenHoursAgo = now - 10L * 3_600_000L

        // Start 14:10 fast
        val started = fastingRepo.startFast(tenHoursAgo, planCode = "14:10", nowEpochMillis = now)
        assertTrue(started is RepoResult.Success)
        val active = fastingRepo.getActiveSession()
        assertNotNull(active)
        assertEquals("14:10", active!!.planCode)

        // Duplicate start must be rejected
        val dup = fastingRepo.startFast(now, planCode = "14:10", nowEpochMillis = now)
        assertTrue(dup is RepoResult.Error)

        // Modify start time to 11 hours ago -> elapsed and predicted end synchronize
        val elevenHoursAgo = now - 11L * 3_600_000L
        val updated = fastingRepo.updateActiveStartTime(elevenHoursAgo, nowEpochMillis = now)
        assertTrue(updated is RepoResult.Success)
        val reloaded = fastingRepo.getActiveSession()!!
        val snap = FastingTimerEngine.computeSnapshot(reloaded.startEpochMillis, reloaded.targetDurationMinutes, now)
        assertEquals("11:00:00", snap.elapsedFormattedHms)

        // End early at 11h on 14h plan -> saved cleanly as ENDED_EARLY with no duplicate active session
        val ended = fastingRepo.endActiveFast(endEpochMillis = now, feelingTag = "轻松舒适", nowEpochMillis = now)
        assertTrue(ended is RepoResult.Success)
        assertNull(fastingRepo.getActiveSession())
        val all = fastingRepo.getAllSessions()
        assertEquals(1, all.size)
        assertEquals(FastingSessionStatus.ENDED_EARLY.name, all.first().status)
        assertEquals(11 * 60, all.first().actualDurationMinutes)
    }

    @Test
    fun test10_emptyInitialStateHasZeroFakeHealthRecordsAnd20OfflineArticles() = runBlocking {
        assertEquals(0, fastingRepo.getAllSessions().size)
        assertEquals(0, db.weightRecordDao().getAll().size)
        assertEquals(0, db.waterRecordDao().getAll().size)
        assertEquals(20, db.healthArticleDao().getAll().size)
        assertEquals(4, db.fastingPlanDao().getAll().size)
        assertEquals(8, db.reminderSettingDao().getAll().size)
        assertEquals(6, db.achievementDao().getAll().size)
    }

    @Test
    fun test14_realRoomBackupExportClearAndRestoreWithDeduplication() = runBlocking {
        val now = System.currentTimeMillis()
        healthRepo.addWeightRecord(70.0, recordedAtMillis = now, note = "晨起")
        healthRepo.addWaterRecord(250, BeverageType.PLAIN_WATER, recordedAtMillis = now)

        val json = backupRepo.exportJsonString()

        // Inspect against current DB should detect 1 duplicate weight & 1 duplicate water
        val dupCheck = backupRepo.inspectBackupJson(json)
        assertTrue(dupCheck is BackupParseResult.Valid)
        val preview = (dupCheck as BackupParseResult.Valid).preview
        assertEquals(1, preview.duplicateWeights)
        assertEquals(1, preview.duplicateWaters)

        // Clear all user data, then restore
        backupRepo.clearAllUserHealthData()
        assertEquals(0, db.weightRecordDao().getAll().size)
        assertEquals(0, db.waterRecordDao().getAll().size)

        backupRepo.applyBackup(preview.bundle, RestoreMode.MERGE_DEDUPLICATE)
        assertEquals(1, db.weightRecordDao().getAll().size)
        assertEquals(70.0, db.weightRecordDao().getAll().first().weightKg, 0.001)
        assertEquals(1, db.waterRecordDao().getAll().size)
        assertEquals(250, db.waterRecordDao().getAll().first().amountMl)
    }
}
