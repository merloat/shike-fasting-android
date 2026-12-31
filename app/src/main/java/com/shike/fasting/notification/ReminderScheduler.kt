package com.shike.fasting.notification

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shike.fasting.MainActivity
import com.shike.fasting.R
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.ReminderSettingEntity
import com.shike.fasting.domain.model.ReminderType
import com.shike.fasting.domain.model.RepeatPattern
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Schedules gentle local reminders using AlarmManager.setAndAllowWhileIdle without requesting
 * intrusive SCHEDULE_EXACT_ALARM permissions. Cancels obsolete alarms whenever plans or sessions change.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun syncAll(db: ShikeDatabase, prefs: QuickPrefsSnapshot) {
        val activeSession = db.fastingSessionDao().getActiveSession()
        val settings = db.reminderSettingDao().getAll()

        OngoingFastNotificationManager.sync(
            context = context,
            activeSession = activeSession,
            enabled = prefs.ongoingTimerNotificationEnabled,
            hideSensitiveOnLockScreen = prefs.hideSensitiveNotifications,
            clockFormat = prefs.clockFormat
        )

        settings.forEach { setting ->
            val type = runCatching { ReminderType.valueOf(setting.reminderType) }.getOrNull() ?: return@forEach
            cancelReminder(type)
            if (!setting.enabled) return@forEach

            val triggerMillis = computeNextTriggerMillis(type, setting, activeSession)
            if (triggerMillis != null && triggerMillis > System.currentTimeMillis()) {
                scheduleInexactAlarm(type, triggerMillis)
            }
        }
    }

    fun scheduleSnooze(type: ReminderType, delayMinutes: Int = 15) {
        val trigger = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleInexactAlarm(type, trigger)
    }

    fun cancelReminder(type: ReminderType) {
        val pi = buildAlarmPendingIntent(type)
        alarmManager.cancel(pi)
    }

    private fun scheduleInexactAlarm(type: ReminderType, triggerAtMillis: Long) {
        val pi = buildAlarmPendingIntent(type)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    private fun buildAlarmPendingIntent(type: ReminderType): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "com.shike.fasting.REMINDER_${type.name}"
            putExtra(EXTRA_REMINDER_TYPE, type.name)
        }
        return PendingIntent.getBroadcast(
            context,
            300 + type.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun computeNextTriggerMillis(
        type: ReminderType,
        setting: ReminderSettingEntity,
        activeSession: FastingSessionEntity?
    ): Long? {
        val now = System.currentTimeMillis()
        if (type == ReminderType.FAST_GOAL_REACHED) {
            if (activeSession == null) return null
            val goalMillis = activeSession.startEpochMillis + activeSession.targetDurationMinutes * 60_000L
            return if (goalMillis > now) goalMillis else null
        }

        if (type == ReminderType.WATER_REMINDER) {
            val intervalMs = setting.intervalMinutes.coerceIn(30, 360) * 60_000L
            return now + intervalMs
        }

        val zone = ZoneId.systemDefault()
        val repeat = runCatching { RepeatPattern.valueOf(setting.repeatPattern) }.getOrDefault(RepeatPattern.DAILY)
        val baseMinutes = (setting.hour * 60 + setting.minute) - when (type) {
            ReminderType.FAST_UPCOMING, ReminderType.EATING_WINDOW_ENDING -> setting.leadTimeMinutes
            else -> 0
        }
        val normalizedMinutes = ((baseMinutes % 1440) + 1440) % 1440
        val targetTime = LocalTime.of(normalizedMinutes / 60, normalizedMinutes % 60)

        var candidateDate = LocalDate.now(zone)
        for (i in 0..7) {
            val dt = LocalDateTime.of(candidateDate, targetTime)
            val epoch = dt.atZone(zone).toInstant().toEpochMilli()
            if (epoch > now && matchesRepeat(candidateDate.dayOfWeek, repeat)) {
                return epoch
            }
            candidateDate = candidateDate.plusDays(1)
        }
        return null
    }

    private fun matchesRepeat(day: DayOfWeek, pattern: RepeatPattern): Boolean = when (pattern) {
        RepeatPattern.DAILY -> true
        RepeatPattern.WEEKDAYS -> day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY
        RepeatPattern.WEEKENDS -> day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
    }

    fun sendTestNotification(hideSensitive: Boolean): Boolean {
        if (!NotificationChannels.hasNotificationPermission(context)) return false
        NotificationChannels.ensureCreated(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            context,
            999,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_FASTING)
            .setSmallIcon(R.drawable.ic_notification_shike)
            .setContentTitle("食刻 · 提醒通道正常")
            .setContentText("这是一条温和的测试提醒，你的本地健康提醒已准备就绪。")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setVisibility(
                if (hideSensitive) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .build()
        manager.notify(NotificationChannels.NOTIF_ID_TEST, notification)
        return true
    }

    companion object {
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

        fun isWithinDnd(
            nowMinuteOfDay: Int,
            dndEnabled: Boolean,
            dndStartMinute: Int,
            dndEndMinute: Int
        ): Boolean {
            if (!dndEnabled) return false
            return if (dndStartMinute < dndEndMinute) {
                nowMinuteOfDay in dndStartMinute until dndEndMinute
            } else {
                nowMinuteOfDay >= dndStartMinute || nowMinuteOfDay < dndEndMinute
            }
        }
    }
}
