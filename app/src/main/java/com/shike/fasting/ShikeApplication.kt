package com.shike.fasting

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.notification.NotificationChannels
import com.shike.fasting.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ShikeApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureCreated(this)
        WidgetUpdater.schedulePeriodicRefresh(this)
        registerDynamicShortcuts()

        appScope.launch {
            ShikeDatabase.seedInitialStaticData(container.database)
            container.syncRemindersAndWidgets()
        }
    }

    private fun registerDynamicShortcuts() {
        val shortcuts = listOf(
            buildShortcut("dyn_start_fast", R.string.shortcut_start_fast_short, R.string.shortcut_start_fast_long, R.drawable.ic_shortcut_fast, "start_fast"),
            buildShortcut("dyn_log_water", R.string.shortcut_log_water_short, R.string.shortcut_log_water_long, R.drawable.ic_shortcut_water, "log_water"),
            buildShortcut("dyn_log_weight", R.string.shortcut_log_weight_short, R.string.shortcut_log_weight_long, R.drawable.ic_shortcut_weight, "log_weight"),
            buildShortcut("dyn_checkin", R.string.shortcut_checkin_short, R.string.shortcut_checkin_long, R.drawable.ic_shortcut_checkin, "daily_checkin")
        )
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts)
        }
    }

    private fun buildShortcut(
        id: String,
        shortLabelRes: Int,
        longLabelRes: Int,
        iconRes: Int,
        target: String
    ): ShortcutInfoCompat {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "com.shike.fasting.ACTION_SHORTCUT"
            putExtra("shortcut_target", target)
        }
        return ShortcutInfoCompat.Builder(this, id)
            .setShortLabel(getString(shortLabelRes))
            .setLongLabel(getString(longLabelRes))
            .setIcon(IconCompat.createWithResource(this, iconRes))
            .setIntent(intent)
            .build()
    }
}
