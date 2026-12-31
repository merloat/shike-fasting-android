package com.shike.fasting.ui.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shike.fasting.core.brand.BrandConfig
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.WeightChartPoint
import com.shike.fasting.designSystem.components.WeightTrendChart
import com.shike.fasting.designSystem.theme.ExpressiveShapes
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.engine.WeightAnalytics
import com.shike.fasting.domain.engine.WeightSampleInput
import com.shike.fasting.domain.engine.WeightTimeRange
import com.shike.fasting.domain.model.WeightUnit
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val ext = ShikeThemeDefaults.extendedColors

    val records by container.healthRepository.allWeightsFlow.collectAsState(initial = emptyList())
    val profile by container.healthRepository.profileFlow.collectAsState(initial = UserProfileEntity())
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = QuickPrefsSnapshot())

    var selectedRange by remember { mutableStateOf(WeightTimeRange.DAYS_30) }
    var inspectedPoint by remember { mutableStateOf<WeightChartPoint?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val summary = remember(records, selectedRange, prefs.weightUnit, profile?.targetWeightKg) {
        WeightAnalytics.buildSummary(
            allRecords = records.map { WeightSampleInput(it.id, it.recordedAtMillis, it.weightKg) },
            range = selectedRange,
            unit = prefs.weightUnit,
            targetWeightKg = profile?.targetWeightKg
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("体重管理与趋势") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            container.preferencesStore.update { it.copy(hideWeightNumbers = !it.hideWeightNumbers) }
                        }
                    }) {
                        Icon(
                            if (prefs.hideWeightNumbers) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "隐藏或显示体重数字"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Unit switcher (canonical kg storage, instant accurate conversion)
            item {
                ConnectedSegmentedGroup(
                    items = WeightUnit.entries,
                    selectedItem = prefs.weightUnit,
                    itemLabel = { it.label },
                    onSelect = { u ->
                        scope.launch { container.preferencesStore.update { it.copy(weightUnit = u) } }
                    }
                )
            }

            // Hero Current Weight Summary Card (warm apricot palette — zero guilt red alerts)
            item {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = ext.weightContainer,
                    contentColor = ext.onWeightContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text("当前体重", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = when {
                                        prefs.hideWeightNumbers -> "••••"
                                        summary.latestKg != null -> UnitConverter.formatWeight(summary.latestKg, prefs.weightUnit)
                                        else -> "尚未记录"
                                    },
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            ExpressivePillButton(
                                text = "记录体重",
                                icon = Icons.Rounded.Add,
                                onClick = { showAddSheet = true },
                                containerColor = ext.weightAccent,
                                contentColor = MaterialTheme.colorScheme.surface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val initText = profile?.initialWeightKg?.let {
                                if (prefs.hideWeightNumbers) "已隐藏" else UnitConverter.formatWeight(it, prefs.weightUnit)
                            } ?: "未设置"
                            val targetText = profile?.targetWeightKg?.let {
                                if (prefs.hideWeightNumbers) "已隐藏" else UnitConverter.formatWeight(it, prefs.weightUnit)
                            } ?: "未设置"
                            Text("初始：$initText", style = MaterialTheme.typography.bodySmall)
                            Text("目标：$targetText", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Time range selector & interactive Weight Trend Chart
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ConnectedSegmentedGroup(
                            items = WeightTimeRange.entries,
                            selectedItem = selectedRange,
                            itemLabel = { it.label },
                            onSelect = {
                                selectedRange = it
                                inspectedPoint = null
                            }
                        )

                        if (summary.chartPoints.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("还没有这个时间段的体重记录", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "点击上方「记录体重」开始记录，系统会自动生成 7 日移动平均趋势线。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (prefs.hideWeightNumbers) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "已开启隐藏体重数字模式，点击右上角眼睛图标可随时恢复显示。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            inspectedPoint?.let { p ->
                                Text(
                                    "选中日期 ${p.label}：${String.format("%.1f", p.valueDisplay)} ${prefs.weightUnit.symbol}" +
                                        (p.movingAvgDisplay?.let { " · 7日均值 ${String.format("%.1f", it)}" } ?: ""),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.weightAccent
                                )
                            } ?: Text(
                                "拖动或轻点曲线可查看当日与 7 日移动均值（缺测日不补 0）",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            WeightTrendChart(
                                points = summary.chartPoints,
                                minY = summary.minYDisplay,
                                maxY = summary.maxYDisplay,
                                targetValueDisplay = profile?.targetWeightKg?.let { UnitConverter.kgToDisplay(it, prefs.weightUnit) },
                                lineColor = ext.weightAccent,
                                movingAvgColor = MaterialTheme.colorScheme.primary,
                                targetLineColor = MaterialTheme.colorScheme.secondary,
                                gridColor = MaterialTheme.colorScheme.outlineVariant,
                                onPointSelected = { inspectedPoint = it }
                            )

                            // Range statistics row (neutral calm tone regardless of up/down)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                WeightStatPill("区间变化", summary.rangeChangeKg?.let { UnitConverter.formatWeightDelta(it, prefs.weightUnit) } ?: "—")
                                WeightStatPill("平均", summary.averageKg?.let { UnitConverter.formatWeight(it, prefs.weightUnit) } ?: "—")
                                WeightStatPill("最低", summary.minKg?.let { UnitConverter.formatWeight(it, prefs.weightUnit) } ?: "—")
                                WeightStatPill("最高", summary.maxKg?.let { UnitConverter.formatWeight(it, prefs.weightUnit) } ?: "—")
                            }

                            summary.vsPreviousPeriodAvgDeltaKg?.let { deltaPrev ->
                                Text(
                                    "较上一周期平均变化：${UnitConverter.formatWeightDelta(deltaPrev, prefs.weightUnit)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Weight fluctuation scientific education note
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.knowledgeContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        BrandConfig.WEIGHT_FLUCTUATION_NOTE,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onKnowledgeContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Raw history list (preserves multiple entries per day!)
            item {
                Text("历史原始记录（同日多次记录全部保留）", style = MaterialTheme.typography.titleMedium)
            }

            if (records.isEmpty()) {
                item {
                    Text(
                        "暂无历史记录。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(records, key = { it.id }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (prefs.hideWeightNumbers) "已隐藏"
                                    else UnitConverter.formatWeight(rec.weightKg, prefs.weightUnit),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "${rec.dateKey} · ${DateTimeUtils.formatEpochTime(rec.recordedAtMillis, prefs.clockFormat)}" +
                                        if (rec.note.isNotBlank()) " · ${rec.note}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    container.healthRepository.deleteWeightRecord(rec)
                                    val res = snackbar.showSnackbar(
                                        "已删除该条体重记录",
                                        actionLabel = "撤销",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        container.healthRepository.restoreWeightRecord(rec)
                                    }
                                }
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除体重记录")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddSheet) {
        val baseKg = summary.latestKg ?: profile?.initialWeightKg ?: 62.0
        var sliderKg by remember { mutableFloatStateOf(baseKg.toFloat()) }
        var manualText by remember { mutableStateOf(String.format("%.1f", UnitConverter.kgToDisplay(baseKg, prefs.weightUnit))) }
        var note by remember { mutableStateOf("") }
        var lastTick by remember { mutableStateOf((baseKg * 2).roundToInt()) }

        ModalBottomSheet(onDismissRequest = { showAddSheet = false }, shape = ExpressiveShapes.BottomSheet) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("记录体重", style = MaterialTheme.typography.headlineSmall)
                Text(
                    UnitConverter.formatWeight(sliderKg.toDouble(), prefs.weightUnit),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = ext.weightAccent
                )
                // Tactile horizontal ruler slider with subtle haptic feedback
                Slider(
                    value = sliderKg,
                    onValueChange = { v ->
                        val snapped = (v * 10f).roundToInt() / 10f
                        sliderKg = snapped
                        manualText = String.format("%.1f", UnitConverter.kgToDisplay(snapped.toDouble(), prefs.weightUnit))
                        val tick = (snapped * 2f).roundToInt()
                        if (tick != lastTick) {
                            lastTick = tick
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    valueRange = 30f..160f
                )
                OutlinedTextField(
                    value = manualText,
                    onValueChange = { txt ->
                        if (txt.isEmpty() || txt.matches(Regex("^\\d{0,3}(\\.\\d{0,1})?$"))) {
                            manualText = txt
                            txt.toDoubleOrNull()?.let { d ->
                                val kg = UnitConverter.displayToKg(d, prefs.weightUnit)
                                if (kg in 30.0..160.0) sliderKg = kg.toFloat()
                            }
                        }
                    },
                    label = { Text("精确输入 (${prefs.weightUnit.symbol})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（如晨起空腹、运动后）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExpressivePillButton(
                    text = "保存体重记录",
                    onClick = {
                        val kgVal = manualText.toDoubleOrNull()
                            ?.let { UnitConverter.displayToKg(it, prefs.weightUnit) }
                            ?: sliderKg.toDouble()
                        showAddSheet = false
                        scope.launch {
                            container.healthRepository.addWeightRecord(kgVal, note = note.trim())
                            snackbar.showSnackbar("已保存体重 ${UnitConverter.formatWeight(kgVal, prefs.weightUnit)}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun WeightStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
    }
}
