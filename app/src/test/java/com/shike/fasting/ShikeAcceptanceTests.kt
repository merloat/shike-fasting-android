package com.shike.fasting

import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import com.shike.fasting.data.repository.BackupCodec
import com.shike.fasting.data.repository.ShikeBackupBundle
import com.shike.fasting.data.seed.BodyStageSeed
import com.shike.fasting.data.seed.KnowledgeContentSeed
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.SafetyAdvisor
import com.shike.fasting.domain.engine.SessionTimeInterval
import com.shike.fasting.domain.engine.SessionValidationResult
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.engine.WeeklySessionInput
import com.shike.fasting.domain.engine.WeeklySummaryEngine
import com.shike.fasting.domain.engine.WeightAnalytics
import com.shike.fasting.domain.engine.WeightSampleInput
import com.shike.fasting.domain.engine.WeightTimeRange
import com.shike.fasting.domain.model.DiscomfortSymptom
import com.shike.fasting.domain.model.FastingSessionStatus
import com.shike.fasting.domain.model.SafetyAlertLevel
import com.shike.fasting.domain.model.WeightUnit
import com.shike.fasting.notification.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ShikeAcceptanceTests {

    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun test01_plan14_10_elapsedRemainingAndTargetEnd() {
        // Test 1: 14:10 plan, started yesterday 20:30, opened today 07:00
        // Expected: elapsed 10h 30m, remaining 3h 30m, target end 10:30
        val start = LocalDateTime.of(2026, 12, 30, 20, 30).atZone(zone).toInstant().toEpochMilli()
        val now = LocalDateTime.of(2026, 12, 31, 7, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedTargetEnd = LocalDateTime.of(2026, 12, 31, 10, 30).atZone(zone).toInstant().toEpochMilli()

        val snap = FastingTimerEngine.computeSnapshot(
            startEpochMillis = start,
            targetDurationMinutes = 14 * 60,
            nowEpochMillis = now
        )

        assertEquals("10:30:00", snap.elapsedFormattedHms)
        assertEquals("3小时30分钟", snap.remainingFormattedZh)
        assertEquals(expectedTargetEnd, snap.targetEndEpochMillis)
        assertEquals(10.5f / 14.0f, snap.progress, 0.001f)
        assertFalse(snap.goalReached)
    }

    @Test
    fun test02_progressCappedAt100AfterGoalReached() {
        val start = LocalDateTime.of(2026, 12, 30, 18, 0).atZone(zone).toInstant().toEpochMilli()
        val now = LocalDateTime.of(2026, 12, 31, 10, 0).atZone(zone).toInstant().toEpochMilli() // 16h elapsed on 14h plan

        val snap = FastingTimerEngine.computeSnapshot(start, 14 * 60, now)
        assertEquals(1.0f, snap.progress, 0.0001f)
        assertTrue(snap.goalReached)
        assertEquals(0L, snap.remainingMillis)
    }

    @Test
    fun test04_modifyStartTimeUpdatesEndAndElapsed() {
        val now = LocalDateTime.of(2026, 12, 31, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val startOriginal = LocalDateTime.of(2026, 12, 30, 20, 0).atZone(zone).toInstant().toEpochMilli()
        val startModified = LocalDateTime.of(2026, 12, 30, 19, 0).atZone(zone).toInstant().toEpochMilli()

        val before = FastingTimerEngine.computeSnapshot(startOriginal, 14 * 60, now)
        val after = FastingTimerEngine.computeSnapshot(startModified, 14 * 60, now)

        assertEquals("12:00:00", before.elapsedFormattedHms)
        assertEquals("13:00:00", after.elapsedFormattedHms)
        assertEquals(before.targetEndEpochMillis - 3_600_000L, after.targetEndEpochMillis)
    }

    @Test
    fun test05_earlyEndAndOverlapValidation() {
        val start = LocalDateTime.of(2026, 12, 30, 20, 0).atZone(zone).toInstant().toEpochMilli()
        val endEarly = LocalDateTime.of(2026, 12, 31, 6, 0).atZone(zone).toInstant().toEpochMilli() // 10h on 14h plan
        val now = endEarly + 60_000L

        assertEquals(
            FastingSessionStatus.ENDED_EARLY,
            FastingTimerEngine.determineFinalStatus(actualDurationMinutes = 10 * 60, targetDurationMinutes = 14 * 60)
        )

        // Reject duplicate active session
        val activeList = listOf(SessionTimeInterval("s1", start, null))
        assertTrue(FastingTimerEngine.validateStartSession(now, now, activeList) is SessionValidationResult.Invalid)

        // Reject end before start
        assertTrue(
            FastingTimerEngine.validateClosedSession("s1", start, start - 60_000L, now, emptyList())
                is SessionValidationResult.Invalid
        )

        // Reject overlapping closed intervals
        val closedList = listOf(SessionTimeInterval("s1", start, endEarly))
        assertTrue(
            FastingTimerEngine.validateClosedSession("s2", start + 3_600_000L, endEarly + 3_600_000L, now + 3_600_000L, closedList)
                is SessionValidationResult.Invalid
        )
    }

    @Test
    fun test06_crossMidnightArchivedStrictlyOnEndDateWithoutDuplication() {
        val start = LocalDateTime.of(2026, 12, 30, 20, 30).atZone(zone).toInstant().toEpochMilli()
        val end = LocalDateTime.of(2026, 12, 31, 10, 30).atZone(zone).toInstant().toEpochMilli()

        val archiveDate = FastingTimerEngine.archiveLocalDateForSession(start, end, zone)
        assertEquals(LocalDate.of(2026, 12, 31), archiveDate)
    }

    @Test
    fun test08_weightUnitConversionRoundTrip70KgTo140JinAndBack() {
        val kg = 70.0
        val jin = UnitConverter.kgToDisplay(kg, WeightUnit.JIN)
        assertEquals(140.0, jin, 0.0001)
        assertEquals("140 斤", UnitConverter.formatWeight(kg, WeightUnit.JIN))

        val backToKg = UnitConverter.displayToKg(jin, WeightUnit.JIN)
        assertEquals(70.0, backToKg, 0.0001)
        assertEquals("70 kg", UnitConverter.formatWeight(backToKg, WeightUnit.KG))
    }

    @Test
    fun test09_weightTrendMissingDaysNeverFilledWithZeroAndLatestOfDayUsed() {
        val d1 = LocalDateTime.of(2026, 12, 25, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val d1Later = LocalDateTime.of(2026, 12, 25, 20, 0).atZone(zone).toInstant().toEpochMilli()
        // d2 (Dec 26) & d3 (Dec 27) intentionally missing!
        val d4 = LocalDateTime.of(2026, 12, 28, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val d5 = LocalDateTime.of(2026, 12, 31, 8, 0).atZone(zone).toInstant().toEpochMilli()

        val records = listOf(
            WeightSampleInput("w1", d1, 70.6),
            WeightSampleInput("w2", d1Later, 70.2), // later entry on Dec 25 -> must win
            WeightSampleInput("w3", d4, 69.8),
            WeightSampleInput("w4", d5, 69.5)
        )

        val summary = WeightAnalytics.buildSummary(
            allRecords = records,
            range = WeightTimeRange.DAYS_7,
            unit = WeightUnit.KG,
            targetWeightKg = 68.0,
            today = LocalDate.of(2026, 12, 31),
            zoneId = zone
        )

        // Only 3 real days present — missing days must NOT be filled with 0
        assertEquals(3, summary.chartPoints.size)
        assertTrue(summary.chartPoints.all { it.valueDisplay > 60.0 })
        assertEquals(70.2, summary.chartPoints[0].valueDisplay, 0.001)
        assertEquals(69.8, summary.chartPoints[1].valueDisplay, 0.001)
        assertEquals(69.5, summary.chartPoints[2].valueDisplay, 0.001)
        // Moving average on Dec 28 uses real points (70.2, 69.8) = 70.0
        assertEquals(70.0, summary.chartPoints[1].movingAvgDisplay!!, 0.001)
        // Y axis must not exaggerate small fluctuation
        assertTrue(summary.maxYDisplay - summary.minYDisplay >= 4.0)
    }

    @Test
    fun test14_backupJsonAndCsvRoundTripAndValidation() {
        val start = LocalDateTime.of(2026, 12, 30, 20, 0).atZone(zone).toInstant().toEpochMilli()
        val end = LocalDateTime.of(2026, 12, 31, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val bundle = ShikeBackupBundle(
            fastingSessions = listOf(
                FastingSessionEntity(
                    id = "fs1",
                    planCode = "14:10",
                    startEpochMillis = start,
                    targetDurationMinutes = 14 * 60,
                    endEpochMillis = end,
                    actualDurationMinutes = 14 * 60,
                    status = FastingSessionStatus.COMPLETED.name,
                    archiveDate = "2026-12-31"
                )
            ),
            weightRecords = listOf(
                WeightRecordEntity(id = "wt1", dateKey = "2026-12-31", recordedAtMillis = end, weightKg = 70.0)
            ),
            waterRecords = listOf(
                WaterRecordEntity(id = "wa1", dateKey = "2026-12-31", recordedAtMillis = end, amountMl = 250, beverageType = "PLAIN_WATER")
            )
        )

        val json = BackupCodec.encode(bundle)
        val decoded = BackupCodec.decode(json).getOrThrow()
        assertEquals(1, decoded.fastingSessions.size)
        assertEquals(70.0, decoded.weightRecords.first().weightKg, 0.0001)
        assertEquals(250, decoded.waterRecords.first().amountMl)

        val csv = BackupCodec.exportToCsv(bundle)
        assertTrue(csv.contains("FASTING,2026-12-31"))
        assertTrue(csv.contains("WEIGHT,2026-12-31"))
        assertTrue(csv.contains("WATER,2026-12-31"))

        // Malformed / foreign JSON must fail validation
        assertTrue(BackupCodec.decode("""{"formatVersion":1,"appId":"other.app"}""").isFailure)
    }

    @Test
    fun test15_healthContentAuditHasNoUnverifiedMedicalAssertions() {
        assertEquals(20, KnowledgeContentSeed.articles.size)
        assertEquals(6, BodyStageSeed.topics.size)

        val forbiddenAssertions = listOf(
            "你已经开始燃烧脂肪",
            "你的糖原已经耗尽",
            "你已经进入酮症",
            "已经消耗多少克脂肪",
            "体内毒素正在排出",
            "保证减重",
            "医学审核通过"
        )

        val allCorpus = buildString {
            BodyStageSeed.topics.forEach { t ->
                append(t.title).append(t.oneLineSummary).append(t.scientificExplanation)
            }
            KnowledgeContentSeed.articles.forEach { a ->
                append(a.title).append(a.summary).append(a.keyPointsJoined).append(a.bodyText)
            }
        }

        forbiddenAssertions.forEach { phrase ->
            assertFalse("Found forbidden unverified assertion: $phrase", allCorpus.contains(phrase))
        }
    }

    @Test
    fun testSafetyAdvisorAndWeeklySummaryAndDnd() {
        val urgent = SafetyAdvisor.evaluateSymptoms(setOf(DiscomfortSymptom.DIZZINESS))
        assertEquals(SafetyAlertLevel.STOP_FAST_RECOMMENDED, urgent.level)

        val emergency = SafetyAdvisor.evaluateSymptoms(setOf(DiscomfortSymptom.FAINTING))
        assertEquals(SafetyAlertLevel.EMERGENCY_HELP, emergency.level)

        // Overnight DND window 22:30 -> 07:30
        assertTrue(ReminderScheduler.isWithinDnd(23 * 60, true, 22 * 60 + 30, 7 * 60 + 30))
        assertTrue(ReminderScheduler.isWithinDnd(6 * 60, true, 22 * 60 + 30, 7 * 60 + 30))
        assertFalse(ReminderScheduler.isWithinDnd(14 * 60, true, 22 * 60 + 30, 7 * 60 + 30))

        // Weekly summary uses real inputs and attaches calculation basis
        val sStart = LocalDateTime.of(2026, 12, 30, 20, 0).atZone(zone).toInstant().toEpochMilli()
        val sEnd = LocalDateTime.of(2026, 12, 31, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val insights = WeeklySummaryEngine.generateInsights(
            sessionsThisWeek = listOf(WeeklySessionInput("14:10", sStart, sEnd, 14 * 60, true)),
            weightsAll = emptyList(),
            waterTotalsThisWeekMl = listOf(1800, 1600),
            waterGoalMl = 1800,
            checkInsThisWeek = emptyList(),
            plannedStartMinuteOfDay = 19 * 60,
            weightUnit = WeightUnit.KG,
            today = LocalDate.of(2026, 12, 31),
            zoneId = zone
        )
        assertTrue(insights.any { it.id == "fasting_cadence" && it.calculationBasis.isNotBlank() })
        assertNotNull(insights.firstOrNull { it.id == "hydration_trend" })
    }
}
