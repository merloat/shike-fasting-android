package com.shike.fasting.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.shike.fasting.R

object NotificationChannels {
    const val CHANNEL_FASTING = "shike_fasting_milestones"
    const val CHANNEL_ONGOING = "shike_fasting_ongoing"
    const val CHANNEL_WATER = "shike_water_reminders"
    const val CHANNEL_CHECKIN = "shike_checkin_weight"

    const val NOTIF_ID_ONGOING = 1001
    const val NOTIF_ID_FAST_GOAL = 1002
    const val NOTIF_ID_WATER = 1003
    const val NOTIF_ID_CHECKIN = 1004
    const val NOTIF_ID_TEST = 1099

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                CHANNEL_FASTING,
                context.getString(R.string.channel_fasting_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_fasting_desc)
            },
            NotificationChannel(
                CHANNEL_ONGOING,
                context.getString(R.string.channel_ongoing_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_ongoing_desc)
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_WATER,
                context.getString(R.string.channel_water_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_water_desc)
            },
            NotificationChannel(
                CHANNEL_CHECKIN,
                context.getString(R.string.channel_checkin_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_checkin_desc)
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
