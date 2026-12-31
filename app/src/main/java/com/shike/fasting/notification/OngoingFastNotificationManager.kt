package com.shike.fasting.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shike.fasting.MainActivity
import com.shike.fasting.R
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.utils.DateTimeUtils

/**
 * Optional ongoing fasting timer notification powered by system Chronometer.
 * Updates live in the status bar with zero background polling or foreground service abuse.
 */
object OngoingFastNotificationManager {

    fun sync(
        context: Context,
        activeSession: FastingSessionEntity?,
        enabled: Boolean,
        hideSensitiveOnLockScreen: Boolean,
        clockFormat: ClockFormat
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!enabled || activeSession == null || !NotificationChannels.hasNotificationPermission(context)) {
            manager.cancel(NotificationChannels.NOTIF_ID_ONGOING)
            return
        }

        val targetEndMillis = activeSession.startEpochMillis + activeSession.targetDurationMinutes * 60_000L
        val endText = DateTimeUtils.formatRelativeDayTime(targetEndMillis, clockFormat)

        val openIntent = PendingIntent.getActivity(
            context,
            200,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_target", "today")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endFastIntent = PendingIntent.getBroadcast(
            context,
            201,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_END_FAST
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicFallback = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_notification_shike)
            .setContentTitle("食刻 · 计时进行中")
            .setContentText("解锁查看当前状态")
            .build()

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_notification_shike)
            .setContentTitle("断食进行中 · ${activeSession.planCode}")
            .setContentText("预计结束：$endText")
            .setWhen(activeSession.startEpochMillis)
            .setUsesChronometer(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setVisibility(
                if (hideSensitiveOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPublicVersion(publicFallback)
            .addAction(0, "查看状态", openIntent)
            .addAction(0, "结束断食", endFastIntent)
            .build()

        manager.notify(NotificationChannels.NOTIF_ID_ONGOING, notification)
    }
}
