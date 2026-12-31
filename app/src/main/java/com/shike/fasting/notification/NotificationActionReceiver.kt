package com.shike.fasting.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shike.fasting.data.local.PreferencesStore
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.repository.FastingRepository
import com.shike.fasting.data.repository.HealthRepository
import com.shike.fasting.domain.model.BeverageType
import com.shike.fasting.domain.model.ReminderType
import com.shike.fasting.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = ShikeDatabase.getInstance(context)
                val prefs = PreferencesStore(context).prefsFlow.first()
                val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                when (intent.action) {
                    ACTION_LOG_WATER -> {
                        val healthRepo = HealthRepository(db)
                        healthRepo.addWaterRecord(prefs.favoriteCupMl, BeverageType.PLAIN_WATER)
                        notifManager.cancel(1100 + ReminderType.WATER_REMINDER.ordinal)
                        WidgetUpdater.refreshAll(context)
                    }
                    ACTION_END_FAST -> {
                        val fastingRepo = FastingRepository(db)
                        fastingRepo.endActiveFast()
                        notifManager.cancel(NotificationChannels.NOTIF_ID_ONGOING)
                        notifManager.cancel(1100 + ReminderType.FAST_GOAL_REACHED.ordinal)
                        ReminderScheduler(context).syncAll(db, prefs)
                        WidgetUpdater.refreshAll(context)
                    }
                    ACTION_SNOOZE_15M -> {
                        val typeName = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE)
                        val type = typeName?.let { runCatching { ReminderType.valueOf(it) }.getOrNull() }
                        if (type != null) {
                            ReminderScheduler(context).scheduleSnooze(type, 15)
                            notifManager.cancel(1100 + type.ordinal)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOG_WATER = "com.shike.fasting.ACTION_NOTIF_LOG_WATER"
        const val ACTION_END_FAST = "com.shike.fasting.ACTION_NOTIF_END_FAST"
        const val ACTION_SNOOZE_15M = "com.shike.fasting.ACTION_NOTIF_SNOOZE_15M"
    }
}
