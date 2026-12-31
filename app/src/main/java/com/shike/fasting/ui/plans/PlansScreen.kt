package com.shike.fasting.ui.plans

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.seed.PlanCatalogSeed
import com.shike.fasting.designSystem.components.DayRhythmBar24h
import com.shike.fasting.designSystem.components.Draggable24HourClockPicker
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.FastingPlanType
import kotlinx.coroutines.launch

@Composable
fun PlansScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenAdvancedKnowledge: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val plans by container.fastingRepository.plansFlow.collectAsState(initial = emptyList())
    val activeSession by container.fastingRepository.activeSessionFlow.collectAsState(initial = null)
    val prefs by container.preferencesStore.prefsFlow.collectAsState(initial = com.shike.fasting.data.local.QuickPrefsSnapshot())
    val ext = ShikeThemeDefaults.extendedColors

    val selectedPlan = plans.firstOrNull { it.isSelected }
    val customPlan = plans.firstOrNull { it.code == FastingPlanType.CUSTOM.code }

    var customStartMin by remember(customPlan) { mutableIntStateOf(customPlan?.defaultStartMinuteOfDay ?: (19 * 60 + 30)) }
    var customFastMin by remember(customPlan) { mutableIntStateOf(customPlan?.fastingMinutes ?: (13 * 60)) }
    var useWeekendSplit by remember(customPlan) { mutableStateOf(customPlan?.useWeekendSplit ?: false) }
    var weekendStartMin by remember(customPlan) { mutableIntStateOf(customPlan?.weekendStartMinuteOfDay ?: (20 * 60 + 30)) }
    var restDays by remember(customPlan) {
        mutableStateOf(
            customPlan?.restDaysCsv.orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
        )
    }

    var pendingApplyChoice by remember { mutableStateOf<Pair<String, Int>?>(null) }

    fun triggerSelectPlan(code: String, fastMinutes: Int) {
        if (activeSession != null) {
            pendingApplyChoice = code to fastMinutes
        } else {
            scope.launch {
                container.fastingRepository.selectPlan(code)
                snackbar.showSnackbar("已选择 $code 作为默认计划")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("轻断食方案与节奏") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    "根据日常作息与身体舒适度挑选方案，无需追求更长时间。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Standard Plans: 12:12, 14:10, 16:8 (concise scannable card + expandable scientific details)
            items(PlanCatalogSeed.items, key = { it.type.code }) { item ->
                val isSelected = selectedPlan?.code == item.type.code
                var detailsExpanded by remember(item.type.code) { mutableStateOf(false) }
                val cardColor = when (item.type) {
                    FastingPlanType.PLAN_12_12 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    FastingPlanType.PLAN_14_10 -> ext.knowledgeContainer.copy(alpha = 0.72f)
                    FastingPlanType.PLAN_16_8 -> ext.eatingContainer.copy(alpha = 0.58f)
                    FastingPlanType.CUSTOM -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = cardColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(item.title, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "${item.fastingHoursLabel} · ${item.eatingHoursLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isSelected) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.height(16.dp))
                                        Text("当前方案", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // 24h visual distribution bar with bright eating-window contrast & 00..24h ticks
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DayRhythmBar24h(
                                startMinuteOfDay = item.defaultStartMinuteOfDay,
                                fastingMinutes = item.fastingMinutes,
                                fastingColor = MaterialTheme.colorScheme.primary,
                                eatingColor = ext.eatingAccent.copy(alpha = 0.55f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { tick ->
                                    Text(
                                        text = tick,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                        Text(item.sampleSchedule, style = MaterialTheme.typography.labelMedium)
                        Text(item.convenienceNote, style = MaterialTheme.typography.bodySmall)

                        TextButton(
                            onClick = { detailsExpanded = !detailsExpanded },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (detailsExpanded) "收起详细对比与科学依据" else "查看好处、难点与科学依据",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Icon(
                                if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = detailsExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("可能的好处（区分生活便利性与研究观察）：", style = MaterialTheme.typography.labelLarge)
                                item.potentialBenefits.forEach { b ->
                                    Text("• $b", style = MaterialTheme.typography.bodySmall)
                                }

                                Text("常见难点：", style = MaterialTheme.typography.labelLarge)
                                item.commonChallenges.forEach { c ->
                                    Text("• $c", style = MaterialTheme.typography.bodySmall)
                                }

                                Text("注意事项：", style = MaterialTheme.typography.labelLarge)
                                item.precautions.forEach { p ->
                                    Text("• $p", style = MaterialTheme.typography.bodySmall)
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "科学依据参考：${item.scientificBasis}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        ExpressivePillButton(
                            text = if (isSelected) "已选择 ${item.type.code}" else "选择 ${item.type.code}",
                            onClick = { triggerSelectPlan(item.type.code, item.fastingMinutes) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Custom Mode (12-16h in 30-min increments + draggable 24h circular clock + calculators)
            item(key = "custom_plan_card") {
                val endMin = (customStartMin + customFastMin) % 1440
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("自定义温和模式（12–16小时）", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "按 30 分钟步进微调，拖动圆环起止点或用下方快捷推算工具。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Draggable24HourClockPicker(
                            startMinuteOfDay = customStartMin,
                            fastingMinutes = customFastMin,
                            onScheduleChanged = { newStart, newDur ->
                                customStartMin = newStart
                                customFastMin = newDur
                            },
                            fastingArcColor = MaterialTheme.colorScheme.primary,
                            eatingArcColor = ext.eatingAccent.copy(alpha = 0.45f),
                            handleColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )

                        // Bidirectional Time Calculators
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("晚餐结束（开始断食）", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    UnitConverter.formatMinuteOfDay(customStartMin, prefs.clockFormat),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { customStartMin = (customStartMin - 30 + 1440) % 1440 }) { Text("-30分") }
                                    TextButton(onClick = { customStartMin = (customStartMin + 30) % 1440 }) { Text("+30分") }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("次日开餐（反推起点）", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    UnitConverter.formatMinuteOfDay(endMin, prefs.clockFormat),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ext.eatingAccent
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // Moving next morning breakfast shifts previous dinner end accordingly
                                    TextButton(onClick = { customStartMin = (customStartMin - 30 + 1440) % 1440 }) { Text("早30分") }
                                    TextButton(onClick = { customStartMin = (customStartMin + 30) % 1440 }) { Text("晚30分") }
                                }
                            }
                        }

                        // Duration steppers (12h..16h by 30m)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("断食时长：${FastingTimerEngine.formatMinutesZh(customFastMin)}", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { customFastMin = (customFastMin - 30).coerceAtLeast(12 * 60) }
                                ) { Text("-30分") }
                                OutlinedButton(
                                    onClick = { customFastMin = (customFastMin + 30).coerceAtMost(16 * 60) }
                                ) { Text("+30分") }
                            }
                        }

                        // Weekday vs Weekend split
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("工作日与周末分别设置", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (useWeekendSplit) "周末从 ${UnitConverter.formatMinuteOfDay(weekendStartMin, prefs.clockFormat)} 开始" else "每天使用相同时间节奏",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = useWeekendSplit, onCheckedChange = { useWeekendSplit = it })
                        }
                        if (useWeekendSplit) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("周末晚餐结束时间：${UnitConverter.formatMinuteOfDay(weekendStartMin, prefs.clockFormat)}")
                                Row {
                                    TextButton(onClick = { weekendStartMin = (weekendStartMin - 30 + 1440) % 1440 }) { Text("-30分") }
                                    TextButton(onClick = { weekendStartMin = (weekendStartMin + 30) % 1440 }) { Text("+30分") }
                                }
                            }
                        }

                        // Weekly Rest Days
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("自定义每周休息日（不计为未完成）", style = MaterialTheme.typography.titleSmall)
                            val dayLabels = listOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(dayLabels) { (dayNum, name) ->
                                    val picked = dayNum in restDays
                                    FilterChip(
                                        selected = picked,
                                        onClick = {
                                            restDays = if (picked) restDays - dayNum else restDays + dayNum
                                        },
                                        label = { Text("周$name") }
                                    )
                                }
                            }
                        }

                        ExpressivePillButton(
                            text = "保存并使用自定义方案",
                            onClick = {
                                scope.launch {
                                    container.fastingRepository.updatePlanSchedule(
                                        planCode = FastingPlanType.CUSTOM.code,
                                        fastingMinutes = customFastMin,
                                        defaultStartMinuteOfDay = customStartMin,
                                        weekendFastingMinutes = customFastMin,
                                        weekendStartMinuteOfDay = weekendStartMin,
                                        useWeekendSplit = useWeekendSplit,
                                        restDaysCsv = restDays.sorted().joinToString(","),
                                        applyToCurrentActive = false
                                    )
                                    triggerSelectPlan(FastingPlanType.CUSTOM.code, customFastMin)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Educational link for advanced modes (18:6, 20:4, 5:2) — informational only
            item {
                Surface(
                    onClick = onOpenAdvancedKnowledge,
                    shape = RoundedCornerShape(24.dp),
                    color = ext.knowledgeContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("想了解 18:6、20:4 或 5:2 等方式？", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "更长时间的断食方式并不适合作为默认起点，点击前往健康知识库了解它们的特点、研究证据与潜在风险。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.onKnowledgeContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    pendingApplyChoice?.let { (code, fastMin) ->
        AlertDialog(
            onDismissRequest = { pendingApplyChoice = null },
            title = { Text("应用新方案 $code") },
            text = { Text("你当前正有进行中的断食，希望如何应用这项调整？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingApplyChoice = null
                    scope.launch {
                        container.fastingRepository.updateActiveTargetPlan(code, fastMin)
                        snackbar.showSnackbar("已仅修改本次进行中的计划为 $code")
                    }
                }) { Text("仅修改本次计划") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingApplyChoice = null
                    scope.launch {
                        container.fastingRepository.selectPlan(code)
                        snackbar.showSnackbar("已设为默认方案，将从下一次开始生效")
                    }
                }) { Text("从下一次开始使用") }
            }
        )
    }
}
