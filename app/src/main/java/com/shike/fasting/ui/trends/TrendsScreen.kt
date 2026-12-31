package com.shike.fasting.ui.trends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shike.fasting.analytics.LocalHealthAnalytics
import com.shike.fasting.analytics.TrendsPeriod
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.components.DonutSlice
import com.shike.fasting.designSystem.components.MiniSparkline
import com.shike.fasting.designSystem.components.PlanDistributionDonut
import com.shike.fasting.designSystem.components.RoundedBarChart
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.engine.WeeklyCheckInInput
import com.shike.fasting.domain.engine.WeeklySessionInput
import com.shike.fasting.domain.engine.WeeklySummaryEngine
import com.shike.fasting.domain.engine.WeightSampleInput
import com.shike.fasting.domain.model.FastingSessionStatus
import com.shike.fasting.ui.shared.MainTabsUiState
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun TrendsScreen(
    container: AppContainer,
    sharedState: MainTabsUiState,
    onOpenWeight: () -> Unit,
    onOpenWater: () -> Unit
) {
    val sessions = sharedState.sessions
    val selectedPlan = sharedState.selectedPlan
    val weights = sharedState.weights
    val waters = sharedState.waters
    val moods = sharedState.moods
    val sleeps = sharedState.sleeps
    val checkIns = sharedState.checkIns
    val prefs = sharedState.prefs
    val ext = ShikeThemeDefaults.extendedColors

    var period by remember { mutableStateOf(TrendsPeriod.WEEK) }
    val today = remember { LocalDate.now() }
    val startDate = remember(period, today) {
        val days = period.days ?: 14L
        today.minusDays(days - 1)
    }

    val fastingSummary = remember(sessions, startDate, today) {
        LocalHealthAnalytics.summarizeFasting(sessions, startDate, today)
    }
    val waterSummary = remember(waters, startDate, today) {
        LocalHealthAnalytics.summarizeWaterByDay(waters, startDate, today)
    }

    // Local rule-based weekly health report
    val weeklyInsights = remember(sessions, weights, waters, moods, sleeps, prefs, selectedPlan) {
        val weekStart = today.minusDays(6)
        val weekSessions = sessions.filter { s ->
            val end = s.endEpochMillis ?: return@filter false
            val archive = runCatching { LocalDate.parse(s.archiveDate) }.getOrNull() ?: return@filter false
            !archive.isBefore(weekStart) && !archive.isAfter(today)
        }.map { s ->
            WeeklySessionInput(
                planCode = s.planCode,
                startEpochMillis = s.startEpochMillis,
                endEpochMillis = s.endEpochMillis!!,
                actualDurationMinutes = s.actualDurationMinutes ?: 0,
                reachedGoal = s.status == FastingSessionStatus.COMPLETED.name
            )
        }

        val waterDailyWeek = LocalHealthAnalytics.summarizeWaterByDay(waters, weekStart, today).map { it.second }
        val sessionByDate = sessions.groupBy { it.archiveDate }
        val sleepByDate = sleeps.associateBy { it.dateKey }
        val checkInInputs = moods.filter { m ->
            val d = runCatching { LocalDate.parse(m.dateKey) }.getOrNull() ?: return@filter false
            !d.isBefore(weekStart) && !d.isAfter(today)
        }.map { m ->
            WeeklyCheckInInput(
                localDate = LocalDate.parse(m.dateKey),
                energyLevel = m.energyLevel,
                sleepMinutes = sleepByDate[m.dateKey]?.durationMinutes,
                planCode = sessionByDate[m.dateKey]?.firstOrNull()?.planCode
            )
        }

        WeeklySummaryEngine.generateInsights(
            sessionsThisWeek = weekSessions,
            weightsAll = weights.map { WeightSampleInput(it.id, it.recordedAtMillis, it.weightKg) },
            waterTotalsThisWeekMl = waterDailyWeek,
            waterGoalMl = prefs.waterGoalMl,
            checkInsThisWeek = checkInInputs,
            plannedStartMinuteOfDay = selectedPlan?.defaultStartMinuteOfDay ?: (19 * 60),
            weightUnit = prefs.weightUnit,
            today = today
        )
    }

    LaunchedEffect(weeklyInsights.size) {
        if (weeklyInsights.isNotEmpty() && weeklyInsights.first().id != "empty_weekly") {
            container.healthRepository.markWeeklySummaryViewed()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("健康趋势报告", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "全部基于本机真实记录生成，帮助你温和观察长期节奏。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Time Range Selector
        item {
            ConnectedSegmentedGroup(
                items = TrendsPeriod.entries,
                selectedItem = period,
                itemLabel = { it.label },
                onSelect = { period = it }
            )
        }

        // Local Rule-Based Weekly Health Summary with transparent "计算依据"
        item {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = ext.heroContainer,
                contentColor = ext.onHeroContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ext.heroAccent)
                        Text("每周健康总结（本地规则分析）", style = MaterialTheme.typography.titleMedium, color = ext.heroAccent)
                    }
                    weeklyInsights.forEach { insight ->
                        var expanded by remember(insight.id) { mutableStateOf(false) }
                        Surface(
                            onClick = { expanded = !expanded },
                            shape = RoundedCornerShape(20.dp),
                            color = ext.heroTrack.copy(alpha = 0.72f),
                            contentColor = ext.onHeroContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(insight.title, style = MaterialTheme.typography.labelLarge, color = ext.heroAccent)
                                    Icon(
                                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "查看计算依据",
                                        tint = ext.heroSubtleText
                                    )
                                }
                                Text(insight.statement, style = MaterialTheme.typography.bodyMedium)
                                if (expanded) {
                                    Text(
                                        "计算依据：${insight.calculationBasis}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.heroSubtleText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Fasting Trend Module (Bar chart + Typical Start/End + Plan Donut)
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("断食趋势 · ${period.label}", style = MaterialTheme.typography.titleLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ReportMetric("记录次数", "${fastingSummary.totalCompletedSessions} 次")
                        ReportMetric("平均时长", FastingTimerEngine.formatMinutesZh(fastingSummary.averageDurationMinutes))
                        ReportMetric("达成计划", "${fastingSummary.goalReachedSessions} 次")
                    }
                    RoundedBarChart(
                        values = fastingSummary.dailyDurationsHours.map { it.second },
                        maxValue = 18f,
                        barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        highlightBarColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        goalLineValue = 14f,
                        goalLineColor = MaterialTheme.colorScheme.primary
                    )
                    if (fastingSummary.dailyDurationsHours.isNotEmpty()) {
                        val step = if (fastingSummary.dailyDurationsHours.size > 7) 2 else 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            fastingSummary.dailyDurationsHours.forEachIndexed { idx, (d, _) ->
                                if (idx % step == 0 || idx == fastingSummary.dailyDurationsHours.lastIndex) {
                                    Text(
                                        "${d.monthValue}/${d.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val typStart = fastingSummary.typicalStartMinuteOfDay?.let {
                            UnitConverter.formatMinuteOfDay(it, prefs.clockFormat)
                        } ?: "—"
                        val typEnd = fastingSummary.typicalEndMinuteOfDay?.let {
                            UnitConverter.formatMinuteOfDay(it, prefs.clockFormat)
                        } ?: "—"
                        Text("通常开始：$typStart", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("通常结束：$typEnd", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Plan Distribution Donut with centered total count
                    val donutSlices = listOf(
                        DonutSlice("12:12", (fastingSummary.planCounts["12:12"] ?: 0).toFloat(), MaterialTheme.colorScheme.primary),
                        DonutSlice("14:10", (fastingSummary.planCounts["14:10"] ?: 0).toFloat(), ext.knowledgeAccent),
                        DonutSlice("16:8", (fastingSummary.planCounts["16:8"] ?: 0).toFloat(), ext.eatingAccent),
                        DonutSlice("自定义", (fastingSummary.planCounts["CUSTOM"] ?: 0).toFloat(), ext.waterAccent)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        PlanDistributionDonut(
                            slices = donutSlices,
                            emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            size = 112.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${fastingSummary.totalCompletedSessions}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "总次数",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("各方案使用分布", style = MaterialTheme.typography.titleSmall)
                            donutSlices.forEach { s ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(s.color))
                                    Text("${s.label}：${s.value.toInt()} 次", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2 & 3. Weight & Water Dual Summary Modules (matched height & balanced metadata)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    onClick = onOpenWeight,
                    shape = RoundedCornerShape(26.dp),
                    color = ext.weightContainer,
                    contentColor = ext.onWeightContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(162.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("体重趋势", style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val latestW = weights.firstOrNull()?.weightKg
                            Text(
                                text = when {
                                    prefs.hideWeightNumbers -> "已隐藏"
                                    latestW != null -> UnitConverter.formatWeight(latestW, prefs.weightUnit)
                                    else -> "暂无数据"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            if (weights.size >= 2 && !prefs.hideWeightNumbers) {
                                MiniSparkline(
                                    values = weights.take(10).reversed().map { it.weightKg },
                                    lineColor = ext.weightAccent,
                                    modifier = Modifier.fillMaxWidth().height(26.dp)
                                )
                            } else {
                                Text(
                                    "共 ${weights.size} 条记录",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Text("进入详细图表 →", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Surface(
                    onClick = onOpenWater,
                    shape = RoundedCornerShape(26.dp),
                    color = ext.waterContainer,
                    contentColor = ext.onWaterContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(162.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("饮水趋势", style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val activeWaterDays = waterSummary.map { it.second }.filter { it > 0 }
                            val avgWater = if (activeWaterDays.isNotEmpty()) activeWaterDays.average().roundToInt() else 0
                            Text(
                                text = if (avgWater > 0) "${avgWater} mL/天" else "暂无数据",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "共 ${activeWaterDays.size} 天有记录",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("进入饮水管理 →", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 4. 28-Day Check-In Activity Heatmap
        item {
            val checkInMap = sharedState.checkInByDate
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("近 28 天打卡热力图", style = MaterialTheme.typography.titleMedium)
                    val days28 = (27 downTo 0).map { today.minusDays(it.toLong()) }
                    days28.chunked(7).forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowDays.forEach { d ->
                                val c = checkInMap[d.toString()]
                                val score = listOf(c?.fastingDone == true, c?.waterDone == true, c?.feelingDone == true, c?.weightDone == true).count { it }
                                val cellColor = when {
                                    c?.isRestDay == true -> ext.restDayContainer
                                    score == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    score == 1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    score == 2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                    score == 3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.25f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cellColor)
                                )
                            }
                        }
                    }
                    Text(
                        "颜色深浅反映当日记录的健康维度数量（断食、饮水、感受、体重），休息日单独柔和显示。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 5 & 6. Body Feeling & Sleep Overview
        item {
            val recentMoods = moods.take(14)
            val recentSleeps = sleeps.take(14)
            val avgEnergy = recentMoods.mapNotNull { it.energyLevel }.takeIf { it.isNotEmpty() }?.average()
            val avgHunger = recentMoods.mapNotNull { it.hungerLevel }.takeIf { it.isNotEmpty() }?.average()
            val avgSleepMin = recentSleeps.map { it.durationMinutes }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("身体感受与睡眠观察", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ReportMetric("平均精力", avgEnergy?.let { String.format("%.1f / 5", it) } ?: "待记录")
                        ReportMetric("平均饥饿感", avgHunger?.let { String.format("%.1f / 5", it) } ?: "待记录")
                        ReportMetric("平均睡眠", avgSleepMin?.let { FastingTimerEngine.formatMinutesZh(it) } ?: "待记录")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun ReportMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}
