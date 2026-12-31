package com.shike.fasting.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shike.fasting.MainActivity
import com.shike.fasting.R
import com.shike.fasting.data.local.PreferencesStore
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.domain.model.ReminderType
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val typeName = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE) ?: return
        val type = runCatching { ReminderType.valueOf(typeName) }.getOrNull() ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureCreated(context)
                val db = ShikeDatabase.getInstance(context)
                val prefs = PreferencesStore(context).prefsFlow.first()
                val setting = db.reminderSettingDao().getById(type.name)

                if (setting != null && setting.enabled && NotificationChannels.hasNotificationPermission(context)) {
                    val nowTime = LocalTime.now()
                    val nowMin = nowTime.hour * 60 + nowTime.minute
                    val inDnd = ReminderScheduler.isWithinDnd(
                        nowMinuteOfDay = nowMin,
                        dndEnabled = prefs.dndEnabled,
                        dndStartMinute = prefs.dndStartMinute,
                        dndEndMinute = prefs.dndEndMinute
                    )

                    val skipForWaterGoal = if (type == ReminderType.WATER_REMINDER) {
                        val todayWater = db.waterRecordDao().getTotalForDate(DateTimeUtils.localDateKey())
                        todayWater >= prefs.waterGoalMl
                    } else false

                    val skipForNoActive = if (type == ReminderType.FAST_GOAL_REACHED) {
                        db.fastingSessionDao().getActiveSession() == null
                    } else false

                    if (!inDnd && !skipForWaterGoal && !skipForNoActive) {
                        postReminderNotification(context, type, prefs.hideSensitiveNotifications, setting.soundEnabled, setting.vibrationEnabled)
                    }
                }

                // Schedule next occurrence
                ReminderScheduler(context).syncAll(db, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postReminderNotification(
        context: Context,
        type: ReminderType,
        hideSensitive: Boolean,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val (channelId, targetRoute, title, body) = when (type) {
            ReminderType.FAST_UPCOMING -> Quad(
                NotificationChannels.CHANNEL_FASTING,
                "today",
                "即将进入断食时段",
                "还有片刻到达今日计划时间，从容享用完这餐后随时开始。"
            )
            ReminderType.FAST_START -> Quad(
                NotificationChannels.CHANNEL_FASTING,
                "start_fast",
                "到达计划断食时间",
                "记录最后一口，开启今天的温和空腹节奏。"
            )
            ReminderType.FAST_GOAL_REACHED -> Quad(
                NotificationChannels.CHANNEL_FASTING,
                "today",
                "已达到本次断食计划时长",
                "你已完成原定计划时间，准备进食时记得进入应用确认结束。"
            )
            ReminderType.EATING_WINDOW_ENDING -> Quad(
                NotificationChannels.CHANNEL_FASTING,
                "today",
                "进食窗口即将结束",
                "温和提醒：晚餐后留出舒适的消化时间，有助于夜间休息。"
            )
            ReminderType.WATER_REMINDER -> Quad(
                NotificationChannels.CHANNEL_WATER,
                "log_water",
                "记得温和补水",
                "喝几口温水润润喉，少量多次更舒适。"
            )
            ReminderType.WEIGHT_REMINDER -> Quad(
                NotificationChannels.CHANNEL_CHECKIN,
                "log_weight",
                "日常记录提醒",
                if (hideSensitive) "点击记录今日健康数据。" else "按平时习惯记录今日体重，关注长期平稳趋势。"
            )
            ReminderType.DAILY_CHECKIN -> Quad(
                NotificationChannels.CHANNEL_CHECKIN,
                "daily_checkin",
                "记录今天的身体感受",
                "花 10 秒记下今天的心情、精力与睡眠节奏。"
            )
            ReminderType.WEEKLY_REPORT -> Quad(
                NotificationChannels.CHANNEL_CHECKIN,
                "trends",
                "本周健康总结已生成",
                "来看看这一周基于你真实记录的节奏观察。"
            )
        }

        val openIntent = PendingIntent.getActivity(
            context,
            400 + type.ordinal,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_target", targetRoute)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            500 + type.ordinal,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_SNOOZE_15M
                putExtra(ReminderScheduler.EXTRA_REMINDER_TYPE, type.name)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_shike)
            .setContentTitle("食刻")
            .setContentText("有一条新的健康节奏提醒")
            .build()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_shike)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setVisibility(
                if (hideSensitive) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPublicVersion(publicVersion)

        if (!soundEnabled) builder.setSilent(true)
        if (!vibrationEnabled) builder.setVibrate(longArrayOf(0L))

        when (type) {
            ReminderType.WATER_REMINDER -> {
                val addWaterIntent = PendingIntent.getBroadcast(
                    context,
                    601,
                    Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_LOG_WATER
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "记录喝水 +250mL", addWaterIntent)
                builder.addAction(0, "稍后提醒", snoozeIntent)
            }
            ReminderType.FAST_GOAL_REACHED -> {
                val endFastIntent = PendingIntent.getBroadcast(
                    context,
                    602,
                    Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_END_FAST
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "查看断食状态", openIntent)
                builder.addAction(0, "结束断食", endFastIntent)
            }
            else -> {
                builder.addAction(0, "查看", openIntent)
                builder.addAction(0, "15分钟后提醒", snoozeIntent)
            }
        }

        manager.notify(1100 + type.ordinal, builder.build())
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}
