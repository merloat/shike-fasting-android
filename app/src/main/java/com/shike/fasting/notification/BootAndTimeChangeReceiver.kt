package com.shike.fasting.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shike.fasting.data.local.PreferencesStore
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores ongoing fasting status notification, scheduled reminders, and home screen widgets
 * after device reboot, manual clock adjustment, timezone change, or app update.
 */
class BootAndTimeChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED
            )
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureCreated(context)
                val db = ShikeDatabase.getInstance(context)
                val prefs = PreferencesStore(context).prefsFlow.first()
                ReminderScheduler(context).syncAll(db, prefs)
                WidgetUpdater.refreshAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
