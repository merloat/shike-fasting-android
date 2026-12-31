package com.shike.fasting.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.repository.RepoResult
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.theme.ExpressiveShapes
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.FastingSessionStatus
import com.shike.fasting.domain.model.MoodLevel
import com.shike.fasting.ui.shared.MainTabsUiState
import com.shike.fasting.ui.today.DailyFeelingBottomSheet
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

private enum class CalendarViewMode(val label: String) {
    MONTH("月视图"),
    WEEK("周视图")
}

private enum class DayVisualStatus {
    COMPLETED,
    ENDED_EARLY,
    ACTIVE,
    REST_DAY,
    EMPTY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    container: AppContainer,
    sharedState: MainTabsUiState
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val ext = ShikeThemeDefaults.extendedColors

    val activeSession = sharedState.activeSession
    val achievements = sharedState.achievements
    val prefs = sharedState.prefs
    val sessionsByDate = sharedState.sessionsByDate
    val checkInByDate = sharedState.checkInByDate

    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var showBackfillDialog by remember { mutableStateOf(false) }
    var showFeelingSheet by remember { mutableStateOf(false) }

    fun statusForDate(date: LocalDate): DayVisualStatus {
        val key = DateTimeUtils.localDateKey(date)
        val daySessions = sessionsByDate[key].orEmpty()
        val checkIn = checkInByDate[key]
        return when {
            daySessions.any { it.status == FastingSessionStatus.ACTIVE.name } -> DayVisualStatus.ACTIVE
            daySessions.any { it.status == FastingSessionStatus.COMPLETED.name } -> DayVisualStatus.COMPLETED
            daySessions.any { it.status == FastingSessionStatus.ENDED_EARLY.name } -> DayVisualStatus.ENDED_EARLY
            checkIn?.isRestDay == true -> DayVisualStatus.REST_DAY
            else -> DayVisualStatus.EMPTY
        }
    }

    val selectedKey = DateTimeUtils.localDateKey(selectedDate)
    val selectedSessions = sessionsByDate[selectedKey].orEmpty()
    val selectedWaterTotal = sharedState.waterTotalByDate[selectedKey] ?: 0
    val selectedWeight = sharedState.latestWeightByDate[selectedKey]
    val selectedMood = sharedState.latestMoodByDate[selectedKey]
    val selectedSleep = sharedState.sleepByDate[selectedKey]
    val selectedCheckIn = checkInByDate[selectedKey]

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("打卡日历", style = MaterialTheme.typography.headlineLarge)
                    TextButton(onClick = {
                        selectedDate = today
                        visibleMonth = YearMonth.from(today)
                    }) {
                        Text("返回今天")
                    }
                }
            }

            // View Mode Switcher
            item {
                ConnectedSegmentedGroup(
                    items = CalendarViewMode.entries,
                    selectedItem = viewMode,
                    itemLabel = { it.label },
                    onSelect = { viewMode = it }
                )
            }

            // Custom M3 Calendar Card with swipe month navigation
            item {
                var dragAccum by remember { mutableStateOf(0f) }
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(visibleMonth) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragAccum < -60f) visibleMonth = visibleMonth.plusMonths(1)
                                    else if (dragAccum > 60f) visibleMonth = visibleMonth.minusMonths(1)
                                    dragAccum = 0f
                                },
                                onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "上个月")
                            }
                            Text(
                                "${visibleMonth.year}年 ${visibleMonth.monthValue}月",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "下个月")
                            }
                        }

                        // Weekday row (Mon..Sun)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("一", "二", "三", "四", "五", "六", "日").forEach { wd ->
                                Text(
                                    text = wd,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val daysToDisplay: List<LocalDate?> = if (viewMode == CalendarViewMode.MONTH) {
                            val firstDay = visibleMonth.atDay(1)
                            val leadingBlanks = firstDay.dayOfWeek.value - 1
                            val totalDays = visibleMonth.lengthOfMonth()
                            buildList {
                                repeat(leadingBlanks) { add(null) }
                                for (d in 1..totalDays) add(visibleMonth.atDay(d))
                                while (size % 7 != 0) add(null)
                            }
                        } else {
                            val monday = selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
                            (0..6).map { monday.plusDays(it.toLong()) }
                        }

                        daysToDisplay.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { date ->
                                    if (date == null) {
                                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val status = statusForDate(date)
                                        val isSelected = date == selectedDate
                                        val isToday = date == today
                                        val (bg, fg, shape) = when (status) {
                                            DayVisualStatus.COMPLETED -> Triple(ext.gentleSuccessContainer, ext.gentleSuccess, CircleShape)
                                            DayVisualStatus.ENDED_EARLY -> Triple(ext.eatingContainer, ext.onEatingContainer, RoundedCornerShape(14.dp))
                                            DayVisualStatus.ACTIVE -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, CircleShape)
                                            DayVisualStatus.REST_DAY -> Triple(ext.restDayContainer, ext.onRestDayContainer, RoundedCornerShape(10.dp))
                                            DayVisualStatus.EMPTY -> Triple(Color.Transparent, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(shape)
                                                .background(bg)
                                                .then(
                                                    if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                                                    else if (isToday) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
                                                    else Modifier
                                                )
                                                .clickable { selectedDate = date },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "${date.dayOfMonth}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = fg
                                                )
                                                when (status) {
                                                    DayVisualStatus.COMPLETED -> Icon(Icons.Rounded.Check, contentDescription = "已完成", tint = fg, modifier = Modifier.size(11.dp))
                                                    DayVisualStatus.ENDED_EARLY -> Icon(Icons.Rounded.Timelapse, contentDescription = "提前结束", tint = fg, modifier = Modifier.size(11.dp))
                                                    DayVisualStatus.ACTIVE -> Icon(Icons.Rounded.Schedule, contentDescription = "进行中", tint = fg, modifier = Modifier.size(11.dp))
                                                    DayVisualStatus.REST_DAY -> Icon(Icons.Outlined.BeachAccess, contentDescription = "休息日", tint = fg, modifier = Modifier.size(11.dp))
                                                    DayVisualStatus.EMPTY -> Spacer(modifier = Modifier.height(11.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Legend (shape + Material vector icon + color — zero Emoji, accessible)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { LegendDot("已完成", Icons.Rounded.Check, ext.gentleSuccessContainer, ext.gentleSuccess) }
                            item { LegendDot("提前结束", Icons.Rounded.Timelapse, ext.eatingContainer, ext.onEatingContainer) }
                            item { LegendDot("进行中", Icons.Rounded.Schedule, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary) }
                            item { LegendDot("休息日", Icons.Outlined.BeachAccess, ext.restDayContainer, ext.onRestDayContainer) }
                        }
                    }
                }
            }

            // Selected Day Detail Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(DateTimeUtils.formatFullDate(selectedDate), style = MaterialTheme.typography.titleLarge)
                                Text(
                                    if (selectedCheckIn?.isRestDay == true) "已标记为温和休息日" else "当日完整健康记录",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilterChip(
                                selected = selectedCheckIn?.isRestDay == true,
                                onClick = {
                                    scope.launch { container.healthRepository.toggleRestDay(selectedDate) }
                                },
                                label = { Text("休息日") }
                            )
                        }

                        // Fasting records archived on this date
                        if (selectedSessions.isEmpty()) {
                            Text(
                                "这一天暂无归档的断食记录（跨日断食按实际结束日期归档，不会重复统计）。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            selectedSessions.forEach { s ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                "方案 ${s.planCode} · ${
                                                    if (s.endEpochMillis == null) "进行中"
                                                    else FastingTimerEngine.formatMinutesZh(s.actualDurationMinutes ?: 0)
                                                }",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                "${DateTimeUtils.formatRelativeDayTime(s.startEpochMillis, prefs.clockFormat)} → ${
                                                    s.endEpochMillis?.let { DateTimeUtils.formatRelativeDayTime(it, prefs.clockFormat) } ?: "进行中"
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (s.feelingTag.isNotBlank() || s.note.isNotBlank()) {
                                                Text(
                                                    listOf(s.feelingTag, s.note).filter { it.isNotBlank() }.joinToString(" · "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (s.endEpochMillis != null) {
                                            IconButton(onClick = {
                                                scope.launch {
                                                    val deleted = container.fastingRepository.deleteSession(s.id)
                                                    if (deleted != null) {
                                                        val res = snackbar.showSnackbar(
                                                            "已删除该条断食记录",
                                                            actionLabel = "撤销",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            container.fastingRepository.restoreSession(deleted)
                                                        }
                                                    }
                                                }
                                            }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "删除记录")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Summary metrics grid for selected day
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DayMetricTile("饮水总量", UnitConverter.formatVolume(selectedWaterTotal, prefs.volumeUnit), Modifier.weight(1f))
                            DayMetricTile(
                                "当日体重",
                                when {
                                    prefs.hideWeightNumbers -> "已隐藏"
                                    selectedWeight != null -> UnitConverter.formatWeight(selectedWeight.weightKg, prefs.weightUnit)
                                    else -> "未记录"
                                },
                                Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val moodText = selectedMood?.let {
                                runCatching { MoodLevel.valueOf(it.moodLevel).label }.getOrDefault(it.moodLevel)
                            } ?: "未记录"
                            DayMetricTile(
                                "心情 · 饥饿/精力",
                                if (selectedMood != null) "$moodText · ${selectedMood.hungerLevel ?: "-"}/${selectedMood.energyLevel ?: "-"}" else "未记录",
                                Modifier.weight(1f)
                            )
                            DayMetricTile(
                                "昨晚睡眠",
                                selectedSleep?.let { FastingTimerEngine.formatMinutesZh(it.durationMinutes) } ?: "未记录",
                                Modifier.weight(1f)
                            )
                        }

                        if (!selectedCheckIn?.note.isNullOrBlank()) {
                            Text("备注：${selectedCheckIn?.note}", style = MaterialTheme.typography.bodySmall)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showBackfillDialog = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" 历史补打卡")
                            }
                            ExpressivePillButton(
                                text = "记录身体感受",
                                onClick = { showFeelingSheet = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Gentle Habit Achievements Gallery
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("温和习惯里程碑", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(achievements, key = { it.id }) { ach ->
                            val unlocked = ach.unlockedAtMillis != null
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.size(width = 164.dp, height = 136.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(ExpressiveShapes.ScallopBadge)
                                            .background(if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (unlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(ach.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        Text(
                                            if (unlocked) "已达成" else "进度 ${ach.currentProgress}/${ach.targetCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }

        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (showBackfillDialog) {
        BackfillFastDialog(
            targetDate = selectedDate,
            onDismiss = { showBackfillDialog = false },
            onSave = { planCode, startMillis, endMillis, note ->
                showBackfillDialog = false
                scope.launch {
                    val targetMin = FastingPlanType.fromCode(planCode).defaultFastMinutes
                    when (val res = container.fastingRepository.saveManualOrEditedSession(
                        sessionId = null,
                        planCode = planCode,
                        targetDurationMinutes = targetMin,
                        startEpochMillis = startMillis,
                        endEpochMillis = endMillis,
                        note = note
                    )) {
                        is RepoResult.Success -> {
                            container.healthRepository.refreshAchievements()
                            snackbar.showSnackbar("已保存补录断食记录")
                        }
                        is RepoResult.Error -> snackbar.showSnackbar(res.message)
                    }
                }
            }
        )
    }

    if (showFeelingSheet) {
        DailyFeelingBottomSheet(
            isFastingActive = activeSession != null,
            onDismiss = { showFeelingSheet = false },
            onImmediateEndFast = {
                showFeelingSheet = false
                scope.launch {
                    container.fastingRepository.endActiveFast(feelingTag = "不适提前结束")
                    snackbar.showSnackbar("已结束当前断食，请先休息补水")
                }
            },
            onSave = { mood, hunger, energy, symptoms, sleepMin, note ->
                showFeelingSheet = false
                scope.launch {
                    container.healthRepository.saveBodyFeelingAndSleep(
                        date = selectedDate,
                        mood = mood,
                        hungerLevel = hunger,
                        energyLevel = energy,
                        symptoms = symptoms,
                        sleepDurationMinutes = sleepMin,
                        note = note
                    )
                    snackbar.showSnackbar("已保存 ${DateTimeUtils.formatFullDate(selectedDate)} 的身体感受")
                }
            }
        )
    }
}

@Composable
private fun LegendDot(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color
) {
    Surface(shape = CircleShape, color = bg, contentColor = fg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DayMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun BackfillFastDialog(
    targetDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (planCode: String, startMillis: Long, endMillis: Long, note: String) -> Unit
) {
    var planCode by remember { mutableStateOf(FastingPlanType.PLAN_14_10.code) }
    var endHour by remember { mutableIntStateOf(10) }
    var durationHours by remember { mutableIntStateOf(14) }
    var note by remember { mutableStateOf("") }

    val endDt = LocalDateTime.of(targetDate, LocalTime.of(endHour, 0))
    val endMillis = endDt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val startMillis = endMillis - durationHours * 3_600_000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("补录断食 · ${DateTimeUtils.formatFullDate(targetDate)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("12:12", "14:10", "16:8").forEach { code ->
                        FilterChip(selected = planCode == code, onClick = { planCode = code }, label = { Text(code) })
                    }
                }
                Text("结束时间（当日）：${String.format("%02d:00", endHour)}", style = MaterialTheme.typography.labelLarge)
                Slider(value = endHour.toFloat(), onValueChange = { endHour = it.roundToInt() }, valueRange = 6f..22f, steps = 15)
                Text("实际断食时长：$durationHours 小时", style = MaterialTheme.typography.labelLarge)
                Slider(value = durationHours.toFloat(), onValueChange = { durationHours = it.roundToInt() }, valueRange = 4f..18f, steps = 13)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(planCode, startMillis, endMillis, note.trim()) }) { Text("保存补录") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
