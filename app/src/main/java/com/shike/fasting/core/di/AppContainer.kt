package com.shike.fasting.core.di

import android.content.Context
import androidx.compose.runtime.Stable
import com.shike.fasting.core.healthconnect.HealthConnectBridge
import com.shike.fasting.core.healthconnect.LocalHealthConnectBridge
import com.shike.fasting.data.local.PreferencesStore
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.data.repository.BackupRepository
import com.shike.fasting.data.repository.FastingRepository
import com.shike.fasting.data.repository.HealthRepository
import com.shike.fasting.data.repository.KnowledgeRepository
import com.shike.fasting.notification.ReminderScheduler
import com.shike.fasting.widget.WidgetUpdater
import kotlinx.coroutines.flow.first

@Stable
class AppContainer(private val appContext: Context) {
    val database: ShikeDatabase by lazy { ShikeDatabase.getInstance(appContext) }
    val preferencesStore: PreferencesStore by lazy { PreferencesStore(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }
    val healthConnectBridge: HealthConnectBridge by lazy { LocalHealthConnectBridge(appContext) }

    private suspend fun onStateMutated() {
        val prefs = preferencesStore.prefsFlow.first()
        reminderScheduler.syncAll(database, prefs)
        WidgetUpdater.refreshAll(appContext)
    }

    val fastingRepository: FastingRepository by lazy {
        FastingRepository(database) { onStateMutated() }
    }

    val healthRepository: HealthRepository by lazy {
        HealthRepository(database) { onStateMutated() }
    }

    val knowledgeRepository: KnowledgeRepository by lazy {
        KnowledgeRepository(database)
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(database)
    }

    suspend fun syncRemindersAndWidgets() {
        onStateMutated()
    }
}
