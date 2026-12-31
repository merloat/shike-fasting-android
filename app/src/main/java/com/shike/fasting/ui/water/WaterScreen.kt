package com.shike.fasting.ui.water

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shike.fasting.analytics.LocalHealthAnalytics
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.designSystem.components.RollingMetricText
import com.shike.fasting.designSystem.components.RoundedBarChart
import com.shike.fasting.designSystem.components.WaterWaveOrb
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.BeverageType
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun WaterScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val ext = ShikeThemeDefaults.extendedColors

    val todayKey = remember { DateTimeUtils.localDateKey() }
    val todayRecords by container.healthRepository.observeWaterForDate(todayKey).collectAsState(initial = emptyList())
    val allRecords by container.healthRepository.allWaterFlow.collectAsState(initial = emptyList())
    val activeSession by container.fastingRepository.activeSessionFlow.collectAsState(initial = null)
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = QuickPrefsSnapshot())

    val todayTotal = remember(todayRecords) { todayRecords.sumOf { it.amountMl } }
    val remaining = (prefs.waterGoalMl - todayTotal).coerceAtLeast(0)
    val progress = (todayTotal.toFloat() / prefs.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    var selectedBeverage by remember { mutableStateOf(BeverageType.PLAIN_WATER) }
    var rippleTick by remember { mutableIntStateOf(0) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var askEndFastForCaloricDrink by remember { mutableStateOf(false) }

    val weeklyBars = remember(allRecords) {
        val today = LocalDate.now()
        LocalHealthAnalytics.summarizeWaterByDay(allRecords, today.minusDays(6), today)
    }

    fun logWater(amountMl: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val saved = container.healthRepository.addWaterRecord(amountMl, selectedBeverage)
            rippleTick += 1
            if (selectedBeverage.hasCalories && activeSession != null) {
                askEndFastForCaloricDrink = true
            }
            val res = snackbar.showSnackbar(
                "已记录 +${amountMl} mL ${selectedBeverage.label}",
                actionLabel = "撤销",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                container.healthRepository.deleteWaterRecord(saved)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("饮水记录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { showGoalDialog = true }) {
                        Text("设置目标")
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
            // Dynamic Fluid Orb Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(34.dp),
                    color = ext.waterContainer,
                    contentColor = ext.onWaterContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WaterWaveOrb(
                            progress = progress,
                            rippleTrigger = rippleTick,
                            waveColor = ext.waterAccent.copy(alpha = 0.75f),
                            backWaveColor = ext.waterAccent.copy(alpha = 0.34f),
                            trackColor = ext.waterAccent.copy(alpha = 0.16f),
                            size = 196.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("今日已饮", style = MaterialTheme.typography.labelMedium)
                                RollingMetricText(
                                    value = UnitConverter.formatVolume(todayTotal, prefs.volumeUnit),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ext.onWaterContainer
                                )
                                Text(
                                    text = if (remaining > 0) "距参考目标还差 ${UnitConverter.formatVolume(remaining, prefs.volumeUnit)}"
                                    else "已达到今日参考目标",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        // Beverage selector
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BeverageType.entries) { bev ->
                                FilterChip(
                                    selected = selectedBeverage == bev,
                                    onClick = { selectedBeverage = bev },
                                    label = { Text(bev.label) }
                                )
                            }
                        }

                        // Two-row immediate one-tap quick add grid (no horizontal scrolling required)
                        val row1 = listOf(100, 150, 200, 250)
                        val row2 = listOf(350, 500)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row1.forEach { ml ->
                                val isFav = ml == prefs.favoriteCupMl
                                Surface(
                                    onClick = { logWater(ml) },
                                    shape = CircleShape,
                                    color = if (isFav) ext.waterAccent else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isFav) ext.waterContainer else ext.onWaterContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text("+${ml}mL", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row2.forEach { ml ->
                                val isFav = ml == prefs.favoriteCupMl
                                Surface(
                                    onClick = { logWater(ml) },
                                    shape = CircleShape,
                                    color = if (isFav) ext.waterAccent else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isFav) ext.waterContainer else ext.onWaterContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text("+${ml}mL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showCustomDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 46.dp)
                            ) { Text("自定义") }
                        }
                    }
                }
            }

            // Gentle hydration safety note
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "温和补水提示：白水、气泡水与无糖茶不影响断食计时；饮水宜少量多次，不要短时间大量猛灌。如因肾脏、心脏等情况有医生限水要求，请严格遵医嘱设定目标。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // 7-day hydration bar chart
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("近 7 日饮水统计", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "参考线 ${UnitConverter.formatVolume(prefs.waterGoalMl, prefs.volumeUnit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.waterAccent
                            )
                        }
                        RoundedBarChart(
                            values = weeklyBars.map { it.second.toFloat() },
                            maxValue = (weeklyBars.maxOfOrNull { it.second } ?: prefs.waterGoalMl)
                                .coerceAtLeast(prefs.waterGoalMl).toFloat(),
                            barColor = ext.waterAccent.copy(alpha = 0.6f),
                            highlightBarColor = ext.waterAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            goalLineValue = prefs.waterGoalMl.toFloat(),
                            goalLineColor = ext.waterAccent
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            weeklyBars.forEach { (date, _) ->
                                Text("${date.monthValue}/${date.dayOfMonth}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Today's water entries
            item { Text("今日饮水明细", style = MaterialTheme.typography.titleMedium) }
            if (todayRecords.isEmpty()) {
                item {
                    Text(
                        "今天还没有饮水记录，点击上方杯量一键记录。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(todayRecords, key = { it.id }) { rec ->
                    val bevLabel = runCatching { BeverageType.valueOf(rec.beverageType).label }.getOrDefault(rec.beverageType)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${UnitConverter.formatVolume(rec.amountMl, prefs.volumeUnit)} · $bevLabel",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    DateTimeUtils.formatEpochTime(rec.recordedAtMillis, prefs.clockFormat),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    container.healthRepository.deleteWaterRecord(rec)
                                    val res = snackbar.showSnackbar("已删除饮水记录", actionLabel = "撤销", duration = SnackbarDuration.Short)
                                    if (res == SnackbarResult.ActionPerformed) {
                                        container.healthRepository.restoreWaterRecord(rec)
                                    }
                                }
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除饮水记录")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showCustomDialog) {
        var customText by remember { mutableStateOf("250") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("自定义饮水容量 (mL)") },
            text = {
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it.filter { c -> c.isDigit() } },
                    label = { Text("容量（10 - 2000 mL）") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = customText.toIntOrNull()
                    if (v != null && v in 10..2000) {
                        showCustomDialog = false
                        logWater(v)
                    }
                }) { Text("记录") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("取消") } }
        )
    }

    if (showGoalDialog) {
        var goalText by remember { mutableStateOf(prefs.waterGoalMl.toString()) }
        var cupText by remember { mutableStateOf(prefs.favoriteCupMl.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("自定义饮水目标与常用杯量") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter { c -> c.isDigit() } },
                        label = { Text("每日参考目标 (mL)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = cupText,
                        onValueChange = { cupText = it.filter { c -> c.isDigit() } },
                        label = { Text("常用水杯容量 (mL)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val g = goalText.toIntOrNull()?.coerceIn(500, 5000) ?: prefs.waterGoalMl
                    val c = cupText.toIntOrNull()?.coerceIn(50, 1000) ?: prefs.favoriteCupMl
                    showGoalDialog = false
                    scope.launch {
                        container.preferencesStore.update { it.copy(waterGoalMl = g, favoriteCupMl = c) }
                        snackbar.showSnackbar("已更新饮水目标与常用杯量")
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("取消") } }
        )
    }

    if (askEndFastForCaloricDrink) {
        AlertDialog(
            onDismissRequest = { askEndFastForCaloricDrink = false },
            title = { Text("记录了含热量饮品") },
            text = { Text("「其他饮品」可能含有热量，是否要顺便结束当前正在进行的断食并保存记录？") },
            confirmButton = {
                TextButton(onClick = {
                    askEndFastForCaloricDrink = false
                    scope.launch {
                        container.fastingRepository.endActiveFast(feelingTag = "饮用含热量饮品后结束")
                        snackbar.showSnackbar("已为你结束并保存本次断食")
                    }
                }) { Text("结束本次断食") }
            },
            dismissButton = {
                TextButton(onClick = { askEndFastForCaloricDrink = false }) { Text("仅记录饮品，继续计时") }
            }
        )
    }
}
