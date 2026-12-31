package com.shike.fasting.domain.engine

import com.shike.fasting.domain.model.FastingSessionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

data class FastingTimerSnapshot(
    val startEpochMillis: Long,
    val targetDurationMinutes: Int,
    val targetEndEpochMillis: Long,
    val elapsedMillis: Long,
    val remainingMillis: Long,
    val progress: Float, // Strictly capped in [0f, 1f]
    val goalReached: Boolean,
    val clockAnomalyDetected: Boolean,
    val elapsedFormattedHms: String,
    val remainingFormattedZh: String
)

data class SessionTimeInterval(
    val id: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long? // null means currently active
)

sealed interface SessionValidationResult {
    data object Valid : SessionValidationResult
    data class Invalid(val reason: String) : SessionValidationResult
}

/**
 * Pure timestamp-based fasting calculation and integrity validator.
 * Never depends on a live countdown service; derives state strictly from persisted epoch timestamps.
 */
object FastingTimerEngine {

    /**
     * Computes live progress snapshot from absolute start timestamp and target minutes.
     * Detects clock anomalies if wall-clock jumps backward relative to start or relative to monotonic delta.
     */
    fun computeSnapshot(
        startEpochMillis: Long,
        targetDurationMinutes: Int,
        nowEpochMillis: Long,
        expectedMinElapsedMillis: Long? = null
    ): FastingTimerSnapshot {
        val safeTargetMin = targetDurationMinutes.coerceAtLeast(60)
        val targetDurationMillis = safeTargetMin * 60_000L
        val targetEndMillis = startEpochMillis + targetDurationMillis

        val rawElapsed = nowEpochMillis - startEpochMillis
        val anomalyBackward = rawElapsed < -60_000L // >1 minute behind start
        val anomalyDrift = expectedMinElapsedMillis != null &&
            kotlin.math.abs(rawElapsed - expectedMinElapsedMillis) > 15 * 60_000L

        val elapsed = rawElapsed.coerceAtLeast(0L)
        val remaining = (targetEndMillis - nowEpochMillis).coerceAtLeast(0L)
        val progress = (elapsed.toDouble() / targetDurationMillis.toDouble()).toFloat().coerceIn(0f, 1f)
        val goalReached = elapsed >= targetDurationMillis

        return FastingTimerSnapshot(
            startEpochMillis = startEpochMillis,
            targetDurationMinutes = safeTargetMin,
            targetEndEpochMillis = targetEndMillis,
            elapsedMillis = elapsed,
            remainingMillis = remaining,
            progress = progress,
            goalReached = goalReached,
            clockAnomalyDetected = anomalyBackward || anomalyDrift,
            elapsedFormattedHms = formatHms(elapsed),
            remainingFormattedZh = formatDurationZh(remaining)
        )
    }

    fun formatHms(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationZh(millis: Long): String {
        val totalMinutes = (millis.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}小时${minutes}分钟"
            hours > 0L -> "${hours}小时"
            else -> "${minutes}分钟"
        }
    }

    fun formatMinutesZh(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}小时${m}分钟"
            h > 0 -> "${h}小时"
            else -> "${m}分钟"
        }
    }

    /**
     * Validates starting a new active fast: no existing active session, start not in the future,
     * and start doesn't fall inside an existing completed session.
     */
    fun validateStartSession(
        startEpochMillis: Long,
        nowEpochMillis: Long,
        existingSessions: List<SessionTimeInterval>
    ): SessionValidationResult {
        if (existingSessions.any { it.endEpochMillis == null }) {
            return SessionValidationResult.Invalid("当前已有正在进行的断食，请先结束或编辑当前记录。")
        }
        if (startEpochMillis > nowEpochMillis + 60_000L) {
            return SessionValidationResult.Invalid("开始时间不能晚于当前时间。")
        }
        if (nowEpochMillis - startEpochMillis > 72L * 3600_000L) {
            return SessionValidationResult.Invalid("开始时间距今过长，请通过历史补录保存以往记录。")
        }
        val overlapping = existingSessions.any { s ->
            val end = s.endEpochMillis ?: return@any false
            startEpochMillis >= s.startEpochMillis && startEpochMillis < end
        }
        if (overlapping) {
            return SessionValidationResult.Invalid("开始时间与已保存的历史断食记录重叠。")
        }
        return SessionValidationResult.Valid
    }

    /**
     * Validates finishing, editing, or backfilling a closed fasting session.
     */
    fun validateClosedSession(
        sessionId: String?,
        startEpochMillis: Long,
        endEpochMillis: Long,
        nowEpochMillis: Long,
        existingSessions: List<SessionTimeInterval>
    ): SessionValidationResult {
        if (endEpochMillis <= startEpochMillis) {
            return SessionValidationResult.Invalid("结束时间必须晚于开始时间。")
        }
        if (endEpochMillis > nowEpochMillis + 5 * 60_000L) {
            return SessionValidationResult.Invalid("实际结束时间不能晚于当前时间。")
        }
        if (endEpochMillis - startEpochMillis > 48L * 3600_000L) {
            return SessionValidationResult.Invalid("单次记录时长超过 48 小时，请核对起止时间。")
        }
        val overlap = existingSessions.any { other ->
            if (sessionId != null && other.id == sessionId) return@any false
            val otherEnd = other.endEpochMillis ?: nowEpochMillis
            startEpochMillis < otherEnd && endEpochMillis > other.startEpochMillis
        }
        if (overlap) {
            return SessionValidationResult.Invalid("该时间范围与已有断食记录存在重叠，请调整时间。")
        }
        return SessionValidationResult.Valid
    }

    fun determineFinalStatus(
        actualDurationMinutes: Int,
        targetDurationMinutes: Int
    ): FastingSessionStatus {
        return if (actualDurationMinutes >= targetDurationMinutes) {
            FastingSessionStatus.COMPLETED
        } else {
            FastingSessionStatus.ENDED_EARLY
        }
    }

    /**
     * Cross-midnight sessions are archived strictly under their actual end date (never double-counted).
     */
    fun archiveLocalDateForSession(
        startEpochMillis: Long,
        endEpochMillis: Long?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDate {
        val anchor = endEpochMillis ?: startEpochMillis
        return Instant.ofEpochMilli(anchor).atZone(zoneId).toLocalDate()
    }
}
