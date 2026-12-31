package com.shike.fasting.data.repository

import android.os.SystemClock
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.SessionTimeInterval
import com.shike.fasting.domain.engine.SessionValidationResult
import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.FastingSessionStatus
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Error(val message: String) : RepoResult<Nothing>
}

class FastingRepository(
    private val db: ShikeDatabase,
    private val onFastingStateChanged: suspend () -> Unit = {}
) {
    private val planDao = db.fastingPlanDao()
    private val sessionDao = db.fastingSessionDao()
    private val checkInDao = db.dailyCheckInDao()

    val plansFlow: Flow<List<FastingPlanEntity>> = planDao.observeAll()
    val selectedPlanFlow: Flow<FastingPlanEntity?> = planDao.observeSelected()
    val activeSessionFlow: Flow<FastingSessionEntity?> = sessionDao.observeActiveSession()
    val allSessionsFlow: Flow<List<FastingSessionEntity>> = sessionDao.observeAllSessions()

    suspend fun getActiveSession(): FastingSessionEntity? = sessionDao.getActiveSession()
    suspend fun getSelectedPlan(): FastingPlanEntity? = planDao.getSelected()
    suspend fun getAllSessions(): List<FastingSessionEntity> = sessionDao.getAllSessions()

    suspend fun selectPlan(planCode: String) {
        val now = System.currentTimeMillis()
        planDao.clearSelection()
        planDao.selectByCode(planCode, now)
        onFastingStateChanged()
    }

    suspend fun updatePlanSchedule(
        planCode: String,
        fastingMinutes: Int,
        defaultStartMinuteOfDay: Int,
        weekendFastingMinutes: Int = fastingMinutes,
        weekendStartMinuteOfDay: Int = defaultStartMinuteOfDay,
        useWeekendSplit: Boolean = false,
        restDaysCsv: String = "",
        applyToCurrentActive: Boolean = false
    ) {
        val existing = planDao.getByCode(planCode) ?: return
        val clampedFast = if (planCode == FastingPlanType.CUSTOM.code) {
            fastingMinutes.coerceIn(12 * 60, 16 * 60)
        } else {
            fastingMinutes.coerceIn(12 * 60, 16 * 60)
        }
        val now = System.currentTimeMillis()
        planDao.upsert(
            existing.copy(
                fastingMinutes = clampedFast,
                eatingMinutes = (24 * 60 - clampedFast).coerceAtLeast(8 * 60),
                defaultStartMinuteOfDay = ((defaultStartMinuteOfDay % 1440) + 1440) % 1440,
                weekendFastingMinutes = weekendFastingMinutes.coerceIn(12 * 60, 16 * 60),
                weekendStartMinuteOfDay = ((weekendStartMinuteOfDay % 1440) + 1440) % 1440,
                useWeekendSplit = useWeekendSplit,
                restDaysCsv = restDaysCsv,
                updatedAt = now
            )
        )
        if (applyToCurrentActive) {
            val active = sessionDao.getActiveSession()
            if (active != null) {
                sessionDao.upsert(
                    active.copy(
                        planCode = planCode,
                        targetDurationMinutes = clampedFast,
                        updatedAt = now
                    )
                )
            }
        }
        onFastingStateChanged()
    }

    suspend fun startFast(
        startEpochMillis: Long,
        planCode: String? = null,
        customTargetMinutes: Int? = null,
        isSocialMode: Boolean = false,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): RepoResult<FastingSessionEntity> {
        val existing = sessionDao.getAllSessions().map {
            SessionTimeInterval(it.id, it.startEpochMillis, it.endEpochMillis)
        }
        when (val validation = FastingTimerEngine.validateStartSession(startEpochMillis, nowEpochMillis, existing)) {
            is SessionValidationResult.Invalid -> return RepoResult.Error(validation.reason)
            SessionValidationResult.Valid -> Unit
        }

        val selectedPlan = planCode?.let { planDao.getByCode(it) } ?: planDao.getSelected()
        val effectiveCode = selectedPlan?.code ?: FastingPlanType.PLAN_14_10.code
        val startDate = Instant.ofEpochMilli(startEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val isWeekend = startDate.dayOfWeek == DayOfWeek.SATURDAY || startDate.dayOfWeek == DayOfWeek.SUNDAY
        val defaultMinutes = if (selectedPlan != null && selectedPlan.useWeekendSplit && isWeekend) {
            selectedPlan.weekendFastingMinutes
        } else {
            selectedPlan?.fastingMinutes ?: (14 * 60)
        }
        val targetMin = (customTargetMinutes ?: defaultMinutes).coerceIn(12 * 60, 16 * 60)

        val entity = FastingSessionEntity(
            id = UUID.randomUUID().toString(),
            planCode = effectiveCode,
            startEpochMillis = startEpochMillis,
            targetDurationMinutes = targetMin,
            endEpochMillis = null,
            actualDurationMinutes = null,
            status = FastingSessionStatus.ACTIVE.name,
            archiveDate = DateTimeUtils.localDateKey(startDate),
            startElapsedRealtimeMs = runCatching { SystemClock.elapsedRealtime() }.getOrNull(),
            isSocialMode = isSocialMode,
            createdAt = nowEpochMillis,
            updatedAt = nowEpochMillis
        )
        sessionDao.upsert(entity)
        onFastingStateChanged()
        return RepoResult.Success(entity)
    }

    suspend fun updateActiveStartTime(
        newStartEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): RepoResult<FastingSessionEntity> {
        val active = sessionDao.getActiveSession()
            ?: return RepoResult.Error("当前没有进行中的断食。")
        val others = sessionDao.getAllSessions()
            .filter { it.id != active.id }
            .map { SessionTimeInterval(it.id, it.startEpochMillis, it.endEpochMillis) }
        when (val validation = FastingTimerEngine.validateStartSession(newStartEpochMillis, nowEpochMillis, others)) {
            is SessionValidationResult.Invalid -> return RepoResult.Error(validation.reason)
            SessionValidationResult.Valid -> Unit
        }
        val updated = active.copy(
            startEpochMillis = newStartEpochMillis,
            archiveDate = DateTimeUtils.localDateKey(
                FastingTimerEngine.archiveLocalDateForSession(newStartEpochMillis, null)
            ),
            updatedAt = nowEpochMillis
        )
        sessionDao.upsert(updated)
        onFastingStateChanged()
        return RepoResult.Success(updated)
    }

    suspend fun updateActiveTargetPlan(planCode: String, targetMinutes: Int): RepoResult<FastingSessionEntity> {
        val active = sessionDao.getActiveSession()
            ?: return RepoResult.Error("当前没有进行中的断食。")
        val updated = active.copy(
            planCode = planCode,
            targetDurationMinutes = targetMinutes.coerceIn(12 * 60, 16 * 60),
            updatedAt = System.currentTimeMillis()
        )
        sessionDao.upsert(updated)
        onFastingStateChanged()
        return RepoResult.Success(updated)
    }

    suspend fun endActiveFast(
        endEpochMillis: Long = System.currentTimeMillis(),
        feelingTag: String = "",
        note: String = "",
        nowEpochMillis: Long = System.currentTimeMillis()
    ): RepoResult<FastingSessionEntity> {
        val active = sessionDao.getActiveSession()
            ?: return RepoResult.Error("当前没有正在进行的断食。")
        val existing = sessionDao.getAllSessions().map {
            SessionTimeInterval(it.id, it.startEpochMillis, it.endEpochMillis)
        }
        when (val validation = FastingTimerEngine.validateClosedSession(
            sessionId = active.id,
            startEpochMillis = active.startEpochMillis,
            endEpochMillis = endEpochMillis,
            nowEpochMillis = nowEpochMillis,
            existingSessions = existing
        )) {
            is SessionValidationResult.Invalid -> return RepoResult.Error(validation.reason)
            SessionValidationResult.Valid -> Unit
        }

        val actualMin = ((endEpochMillis - active.startEpochMillis) / 60_000L).toInt().coerceAtLeast(1)
        val status = FastingTimerEngine.determineFinalStatus(actualMin, active.targetDurationMinutes)
        val archiveDateKey = DateTimeUtils.localDateKey(
            FastingTimerEngine.archiveLocalDateForSession(active.startEpochMillis, endEpochMillis)
        )
        val finished = active.copy(
            endEpochMillis = endEpochMillis,
            actualDurationMinutes = actualMin,
            status = status.name,
            archiveDate = archiveDateKey,
            feelingTag = feelingTag,
            note = note,
            updatedAt = nowEpochMillis
        )
        sessionDao.upsert(finished)
        markCheckInFastingDone(archiveDateKey, nowEpochMillis)
        onFastingStateChanged()
        return RepoResult.Success(finished)
    }

    suspend fun saveManualOrEditedSession(
        sessionId: String?,
        planCode: String,
        targetDurationMinutes: Int,
        startEpochMillis: Long,
        endEpochMillis: Long,
        feelingTag: String = "",
        note: String = "",
        nowEpochMillis: Long = System.currentTimeMillis()
    ): RepoResult<FastingSessionEntity> {
        val existing = sessionDao.getAllSessions().map {
            SessionTimeInterval(it.id, it.startEpochMillis, it.endEpochMillis)
        }
        when (val validation = FastingTimerEngine.validateClosedSession(
            sessionId = sessionId,
            startEpochMillis = startEpochMillis,
            endEpochMillis = endEpochMillis,
            nowEpochMillis = nowEpochMillis,
            existingSessions = existing
        )) {
            is SessionValidationResult.Invalid -> return RepoResult.Error(validation.reason)
            SessionValidationResult.Valid -> Unit
        }

        val actualMin = ((endEpochMillis - startEpochMillis) / 60_000L).toInt().coerceAtLeast(1)
        val status = FastingTimerEngine.determineFinalStatus(actualMin, targetDurationMinutes)
        val archiveDateKey = DateTimeUtils.localDateKey(
            FastingTimerEngine.archiveLocalDateForSession(startEpochMillis, endEpochMillis)
        )
        val prev = sessionId?.let { sessionDao.getById(it) }
        val saved = FastingSessionEntity(
            id = sessionId ?: UUID.randomUUID().toString(),
            planCode = planCode,
            startEpochMillis = startEpochMillis,
            targetDurationMinutes = targetDurationMinutes,
            endEpochMillis = endEpochMillis,
            actualDurationMinutes = actualMin,
            status = status.name,
            archiveDate = archiveDateKey,
            feelingTag = feelingTag,
            note = note,
            createdAt = prev?.createdAt ?: nowEpochMillis,
            updatedAt = nowEpochMillis
        )
        sessionDao.upsert(saved)
        markCheckInFastingDone(archiveDateKey, nowEpochMillis)
        onFastingStateChanged()
        return RepoResult.Success(saved)
    }

    suspend fun deleteSession(sessionId: String): FastingSessionEntity? {
        val existing = sessionDao.getById(sessionId) ?: return null
        sessionDao.deleteById(sessionId)
        onFastingStateChanged()
        return existing
    }

    suspend fun restoreSession(session: FastingSessionEntity) {
        sessionDao.upsert(session)
        onFastingStateChanged()
    }

    private suspend fun markCheckInFastingDone(dateKey: String, now: Long) {
        val current = checkInDao.getByDate(dateKey)
        if (current != null) {
            checkInDao.upsert(current.copy(fastingDone = true, updatedAt = now))
        } else {
            checkInDao.upsert(
                DailyCheckInEntity(
                    id = "checkin_$dateKey",
                    dateKey = dateKey,
                    fastingDone = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }
}
