package com.shike.fasting.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shike.fasting.MainActivity
import com.shike.fasting.data.local.PreferencesStore
import com.shike.fasting.data.local.ShikeDatabase
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

data class WidgetSnapshot(
    val isFasting: Boolean,
    val planCode: String,
    val progressPercent: Int,
    val elapsedLabel: String,
    val remainingLabel: String,
    val startText: String,
    val endText: String,
    val waterMl: Int,
    val waterGoalMl: Int,
    val checkInDoneCount: Int
)

private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
    val db = ShikeDatabase.getInstance(context)
    val prefs = PreferencesStore(context).prefsFlow.first()
    val active = db.fastingSessionDao().getActiveSession()
    val selectedPlan = db.fastingPlanDao().getSelected()
    val todayKey = DateTimeUtils.localDateKey()
    val waterMl = db.waterRecordDao().getTotalForDate(todayKey)
    val checkIn = db.dailyCheckInDao().getByDate(todayKey)
    val doneCount = listOfNotNull(
        checkIn?.fastingDone,
        checkIn?.waterDone,
        checkIn?.feelingDone,
        checkIn?.weightDone
    ).count { it }

    return if (active != null) {
        val snap = FastingTimerEngine.computeSnapshot(
            startEpochMillis = active.startEpochMillis,
            targetDurationMinutes = active.targetDurationMinutes,
            nowEpochMillis = System.currentTimeMillis()
        )
        WidgetSnapshot(
            isFasting = true,
            planCode = active.planCode,
            progressPercent = (snap.progress * 100f).toInt(),
            elapsedLabel = FastingTimerEngine.formatDurationZh(snap.elapsedMillis),
            remainingLabel = if (snap.goalReached) "已达目标" else "剩余 ${snap.remainingFormattedZh}",
            startText = DateTimeUtils.formatRelativeDayTime(active.startEpochMillis, prefs.clockFormat),
            endText = DateTimeUtils.formatRelativeDayTime(snap.targetEndEpochMillis, prefs.clockFormat),
            waterMl = waterMl,
            waterGoalMl = prefs.waterGoalMl,
            checkInDoneCount = doneCount
        )
    } else {
        WidgetSnapshot(
            isFasting = false,
            planCode = selectedPlan?.code ?: "14:10",
            progressPercent = 0,
            elapsedLabel = "进食窗口",
            remainingLabel = "随时开启断食",
            startText = "待开始",
            endText = "计划 ${selectedPlan?.code ?: "14:10"}",
            waterMl = waterMl,
            waterGoalMl = prefs.waterGoalMl,
            checkInDoneCount = doneCount
        )
    }
}

private fun launchIntent(context: Context, target: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("shortcut_target", target)
    }

class ShikeWidget2x2 : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                Widget2x2Content(context, data)
            }
        }
    }
}

@Composable
private fun Widget2x2Content(context: Context, data: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .clickable(actionStartActivity(launchIntent(context, "today")))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (data.isFasting) "断食中 · ${data.planCode}" else "食刻 · ${data.planCode}",
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = if (data.isFasting) "${data.progressPercent}%" else "进食窗口",
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = if (data.isFasting) data.remainingLabel else "轻点开始记录",
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = 12.sp
            )
        )
    }
}

class ShikeWidget4x2 : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                Widget4x2Content(context, data)
            }
        }
    }
}

@Composable
private fun Widget4x2Content(context: Context, data: WidgetSnapshot) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .clickable(actionStartActivity(launchIntent(context, "today")))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = if (data.isFasting) "断食进行中 · ${data.planCode}" else "进食窗口 · ${data.planCode}",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = if (data.isFasting) "${data.elapsedLabel} (${data.progressPercent}%)" else "按自己的节奏开始",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = "开始 ${data.startText} · 预计 ${data.endText}",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 11.sp
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (data.isFasting) "查看进度" else "开始断食",
                modifier = GlanceModifier
                    .cornerRadius(16.dp)
                    .background(GlanceTheme.colors.primary)
                    .clickable(actionStartActivity(launchIntent(context, if (data.isFasting) "today" else "start_fast")))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

class ShikeWidget4x4 : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetSnapshot(context)
        provideContent {
            GlanceTheme {
                Widget4x4Content(context, data)
            }
        }
    }
}

@Composable
private fun Widget4x4Content(context: Context, data: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
            .background(GlanceTheme.colors.surface)
            .padding(16.dp)
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(20.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .clickable(actionStartActivity(launchIntent(context, "today")))
                .padding(14.dp)
        ) {
            Text(
                text = if (data.isFasting) "断食进行中 · ${data.planCode}" else "食刻 · ${data.planCode}",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = if (data.isFasting) "${data.elapsedLabel} · ${data.progressPercent}%" else "当前处于进食窗口",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = data.remainingLabel,
                style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 12.sp)
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(actionStartActivity(launchIntent(context, "log_water")))
                    .padding(12.dp)
            ) {
                Text(
                    text = "今日饮水",
                    style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 12.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${data.waterMl} mL",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "目标 ${data.waterGoalMl} mL",
                    style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp)
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.tertiaryContainer)
                    .clickable(actionStartActivity(launchIntent(context, "daily_checkin")))
                    .padding(12.dp)
            ) {
                Text(
                    text = "今日打卡",
                    style = TextStyle(color = GlanceTheme.colors.onTertiaryContainer, fontSize = 12.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "${data.checkInDoneCount} / 4 项",
                    style = TextStyle(
                        color = GlanceTheme.colors.onTertiaryContainer,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "轻点记录感受",
                    style = TextStyle(color = GlanceTheme.colors.onTertiaryContainer, fontSize = 11.sp)
                )
            }
        }
    }
}

class ShikeWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShikeWidget2x2()
}

class ShikeWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShikeWidget4x2()
}

class ShikeWidget4x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShikeWidget4x4()
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.refreshAll(applicationContext)
        return Result.success()
    }
}

object WidgetUpdater {
    private const val PERIODIC_WORK_NAME = "shike_widget_periodic_refresh"

    suspend fun refreshAll(context: Context) {
        runCatching {
            ShikeWidget2x2().updateAll(context)
            ShikeWidget4x2().updateAll(context)
            ShikeWidget4x4().updateAll(context)
        }
    }

    /**
     * Battery-friendly 30-minute periodic refresh complying with Android WorkManager limits.
     */
    fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
