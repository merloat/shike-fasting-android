package com.shike.fasting.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.seed.BodyStageSeed
import com.shike.fasting.designSystem.components.BodyStageIllustration
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.FastingProgressRing
import com.shike.fasting.designSystem.components.MiniSparkline
import com.shike.fasting.designSystem.components.RollingMetricText
import com.shike.fasting.designSystem.components.StatusPillBadge
import com.shike.fasting.designSystem.components.TonalCircleIconButton
import com.shike.fasting.designSystem.components.WaterWaveOrb
import com.shike.fasting.designSystem.theme.ExpressiveShapes
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.designSystem.theme.timerNumberStyle
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.SafetyAdvisor
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.domain.model.DiscomfortSymptom
import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.MoodLevel
import com.shike.fasting.domain.model.SafetyAlertLevel
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    isVisibleProvider: () -> Boolean = { true },
    initialAction: String? = null,
    onConsumeInitialAction: () -> Unit = {},
    onOpenPlans: () -> Unit,
    onOpenBodyStages: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val ext = ShikeThemeDefaults.extendedColors

    var showStartSheet by remember { mutableStateOf(false) }
    var showEditStartSheet by remember { mutableStateOf(false) }
    var showEndConfirmSheet by remember { mutableStateOf(false) }
    var showQuickWeightSheet by remember { mutableStateOf(false) }
    var showFeelingSheet by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialAction) {
        when (initialAction) {
            "start_fast" -> {
                if (state.activeSession == null) showStartSheet = true
                onConsumeInitialAction()
            }
            "daily_checkin" -> {
                showFeelingSheet = true
                onConsumeInitialAction()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { ev ->
            when (ev) {
                is TodayEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = ev.message,
                        actionLabel = if (ev.undoWaterRecord != null) "撤销" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && ev.undoWaterRecord != null) {
                        viewModel.undoWaterRecord(ev.undoWaterRecord)
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Top Greeting Header with ample whitespace
            item(key = "header") {
                TodayGreetingHeader(
                    nickname = state.profile.nickname,
                    onOpenNotifications = onOpenNotifications,
                    onOpenSettings = onOpenSettings
                )
            }

            // 2. Core Fasting Timer Hero Container (deep pine expressive card)
            item(key = "hero_timer") {
                if (state.profile.trackOnlyMode) {
                    TrackOnlyHeroCard(
                        onEnableFasting = { viewModel.enableFastingModeFromTrackOnly() },
                        onOpenCheckIn = { showFeelingSheet = true }
                    )
                } else {
                    HeroFastingTimerCard(
                        activeSession = state.activeSession,
                        isVisibleProvider = isVisibleProvider,
                        selectedPlanCode = state.selectedPlan?.code ?: FastingPlanType.PLAN_14_10.code,
                        selectedPlanFastMinutes = state.selectedPlan?.fastingMinutes ?: 14 * 60,
                        clockFormat = state.prefs.clockFormat,
                        onSelectPlanChip = { code ->
                            if (code == FastingPlanType.CUSTOM.code) {
                                onOpenPlans()
                            } else {
                                viewModel.selectPlanQuick(code)
                            }
                        },
                        onStartFastClick = { showStartSheet = true },
                        onEndFastClick = { showEndConfirmSheet = true },
                        onEditStartTimeClick = { showEditStartSheet = true },
                        onChangePlanClick = onOpenPlans,
                        onViewScheduleClick = { showScheduleSheet = true },
                        onOpenBodyStages = onOpenBodyStages
                    )
                }
            }

            // 3. Body Changes Educational Card
            item(key = "body_stage") {
                BodyStageDynamicCard(
                    activeSession = state.activeSession,
                    onClick = onOpenBodyStages
                )
            }

            // 4. Quick Record Asymmetric Dual Cards (Water & Weight)
            item(key = "quick_records") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickWaterCard(
                        todayWaterMl = state.todayWaterMl,
                        goalMl = state.prefs.waterGoalMl,
                        favoriteCupMl = state.prefs.favoriteCupMl,
                        volumeUnit = state.prefs.volumeUnit,
                        rippleTick = state.waterRippleTick,
                        onQuickAdd = { viewModel.quickAddWater(state.prefs.favoriteCupMl) },
                        onOpenDetail = onOpenWater,
                        modifier = Modifier.weight(1f)
                    )
                    QuickWeightCard(
                        recentWeights = state.recentWeights,
                        weightUnit = state.prefs.weightUnit,
                        hideWeight = state.prefs.hideWeightNumbers,
                        onQuickRecord = { showQuickWeightSheet = true },
                        onOpenDetail = onOpenWeight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5. Today's Gentle Check-in Row
            item(key = "today_checkin") {
                TodayCheckInCard(
                    fastingDone = state.todayCheckIn?.fastingDone == true || state.activeSession != null,
                    waterDone = state.todayWaterMl > 0,
                    feelingDone = state.todayCheckIn?.feelingDone == true,
                    weightDone = state.todayCheckIn?.weightDone == true,
                    note = state.todayCheckIn?.note.orEmpty(),
                    onOpenFeeling = { showFeelingSheet = true },
                    onOpenNote = { showNoteDialog = true },
                    onOpenWater = onOpenWater,
                    onOpenWeight = { showQuickWeightSheet = true }
                )
            }

            // 6. Daily Rotating Contextual Health Knowledge Card
            state.dailyArticle?.let { article ->
                item(key = "daily_knowledge") {
                    Surface(
                        onClick = { onOpenArticle(article.id) },
                        shape = ExpressiveShapes.AsymmetricBanner,
                        color = ext.knowledgeContainer,
                        contentColor = ext.onKnowledgeContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = ext.knowledgeAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "今日健康知识 · ${article.category}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.knowledgeAccent
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "约 ${article.readTimeMinutes} 分钟",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.onKnowledgeContainer.copy(alpha = 0.72f)
                                )
                            }
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.onKnowledgeContainer
                            )
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.onKnowledgeContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "阅读全文",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.knowledgeAccent
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = ext.knowledgeAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
    }

    // --- Modal Bottom Sheets ---
    if (showStartSheet) {
        StartFastBottomSheet(
            planCode = state.selectedPlan?.code ?: "14:10",
            targetMinutes = state.selectedPlan?.fastingMinutes ?: 14 * 60,
            clockFormat = state.prefs.clockFormat,
            onDismiss = { showStartSheet = false },
            onConfirmStart = { startMillis, isSocial ->
                showStartSheet = false
                viewModel.startFast(startMillis, isSocialMode = isSocial)
            }
        )
    }

    if (showEditStartSheet && state.activeSession != null) {
        EditStartTimeBottomSheet(
            currentStartMillis = state.activeSession!!.startEpochMillis,
            targetMinutes = state.activeSession!!.targetDurationMinutes,
            clockFormat = state.prefs.clockFormat,
            onDismiss = { showEditStartSheet = false },
            onSave = { newStart ->
                showEditStartSheet = false
                viewModel.updateStartTime(newStart)
            }
        )
    }

    if (showEndConfirmSheet && state.activeSession != null) {
        EndFastConfirmationSheet(
            session = state.activeSession!!,
            clockFormat = state.prefs.clockFormat,
            onDismiss = { showEndConfirmSheet = false },
            onConfirmEnd = { endMillis ->
                showEndConfirmSheet = false
                viewModel.endFast(endMillis)
            }
        )
    }

    state.completedCelebration?.let { finished ->
        FastCompletionCelebrationDialog(
            session = finished,
            nextPlanCode = state.selectedPlan?.code ?: finished.planCode,
            clockFormat = state.prefs.clockFormat,
            onSaveFeedback = { tag, note ->
                viewModel.updateFinishedSessionFeedback(finished, tag, note)
            },
            onDismiss = { viewModel.dismissCelebration() }
        )
    }

    if (showQuickWeightSheet) {
        QuickWeightBottomSheet(
            initialKg = state.recentWeights.firstOrNull()?.weightKg ?: state.profile.initialWeightKg ?: 62.0,
            unit = state.prefs.weightUnit,
            onDismiss = { showQuickWeightSheet = false },
            onSave = { kg, note ->
                showQuickWeightSheet = false
                viewModel.quickAddWeight(kg, note)
            }
        )
    }

    if (showFeelingSheet) {
        DailyFeelingBottomSheet(
            isFastingActive = state.activeSession != null,
            onDismiss = { showFeelingSheet = false },
            onImmediateEndFast = {
                showFeelingSheet = false
                viewModel.endFast(System.currentTimeMillis(), feelingTag = "不适提前结束")
            },
            onSave = { mood, hunger, energy, symptoms, sleepMin, note ->
                showFeelingSheet = false
                viewModel.saveTodayFeeling(mood, hunger, energy, symptoms, sleepMin, note)
            }
        )
    }

    if (showNoteDialog) {
        var noteInput by remember(state.todayCheckIn?.note) { mutableStateOf(state.todayCheckIn?.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("今日备注") },
            text = {
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = { Text("记录今天的饮食、运动或作息小观察…") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNoteDialog = false
                    viewModel.saveTodayNote(noteInput.trim())
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("取消") }
            }
        )
    }

    if (showScheduleSheet) {
        val plan = state.selectedPlan
        val startMin = plan?.defaultStartMinuteOfDay ?: 19 * 60
        val fastMin = plan?.fastingMinutes ?: 14 * 60
        val endMin = (startMin + fastMin) % 1440
        AlertDialog(
            onDismissRequest = { showScheduleSheet = false },
            title = { Text("当前时间安排 · ${plan?.code ?: "14:10"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "断食窗口：${UnitConverter.formatMinuteOfDay(startMin, state.prefs.clockFormat)} — 次日 ${UnitConverter.formatMinuteOfDay(endMin, state.prefs.clockFormat)}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "进食窗口：${UnitConverter.formatMinuteOfDay(endMin, state.prefs.clockFormat)} — ${UnitConverter.formatMinuteOfDay(startMin, state.prefs.clockFormat)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (plan?.useWeekendSplit == true) {
                        Text(
                            "周末单独节奏：${UnitConverter.formatMinuteOfDay(plan.weekendStartMinuteOfDay, state.prefs.clockFormat)} 开始（${FastingTimerEngine.formatMinutesZh(plan.weekendFastingMinutes)}）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showScheduleSheet = false
                    onOpenPlans()
                }) { Text("调整方案") }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleSheet = false }) { Text("知道了") }
            }
        )
    }
}

@Composable
private fun TodayGreetingHeader(
    nickname: String,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val nowTime = remember { LocalTime.now() }
    val greeting = remember(nowTime.hour, nickname) {
        val base = DateTimeUtils.greetingForHour(nowTime.hour)
        if (nickname.isNotBlank()) "$base，$nickname" else base
    }
    val dateLabel = remember { DateTimeUtils.formatHeaderDate(LocalDate.now()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TonalCircleIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = "通知与提醒设置",
                onClick = onOpenNotifications
            )
            TonalCircleIconButton(
                icon = Icons.Outlined.Person,
                contentDescription = "个人中心与设置",
                onClick = onOpenSettings,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Isolated per-second clock ticker inside the Hero Timer Container ONLY,
 * ensuring the rest of TodayScreen never recomposes every second.
 */
@Composable
private fun HeroFastingTimerCard(
    activeSession: FastingSessionEntity?,
    isVisibleProvider: () -> Boolean,
    selectedPlanCode: String,
    selectedPlanFastMinutes: Int,
    clockFormat: ClockFormat,
    onSelectPlanChip: (String) -> Unit,
    onStartFastClick: () -> Unit,
    onEndFastClick: () -> Unit,
    onEditStartTimeClick: () -> Unit,
    onChangePlanClick: () -> Unit,
    onViewScheduleClick: () -> Unit,
    onOpenBodyStages: () -> Unit
) {
    val ext = ShikeThemeDefaults.extendedColors
    var nowMillis by remember(activeSession?.id) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeSession?.id) {
        if (activeSession != null) {
            while (true) {
                if (isVisibleProvider()) {
                    nowMillis = System.currentTimeMillis()
                }
                delay(1000L)
            }
        }
    }

    val snapshot = remember(activeSession, nowMillis) {
        activeSession?.let {
            FastingTimerEngine.computeSnapshot(
                startEpochMillis = it.startEpochMillis,
                targetDurationMinutes = it.targetDurationMinutes,
                nowEpochMillis = nowMillis
            )
        }
    }

    val planChips = listOf(
        FastingPlanType.PLAN_12_12.code to "12:12",
        FastingPlanType.PLAN_14_10.code to "14:10",
        FastingPlanType.PLAN_16_8.code to "16:8",
        FastingPlanType.CUSTOM.code to "自定义"
    )
    val currentCode = activeSession?.planCode ?: selectedPlanCode

    Surface(
        shape = ExpressiveShapes.HeroContainer,
        color = ext.heroContainer,
        contentColor = ext.onHeroContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Hardware-friendly soft botanical glow (CircleShape avoids non-convex GPU stencil clip)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 42.dp, y = (-38).dp)
                    .size(164.dp)
                    .clip(CircleShape)
                    .background(ext.heroAccent.copy(alpha = 0.06f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Top Plan Selector Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                planChips.forEach { (code, label) ->
                    val isSelected = currentCode == code
                    Surface(
                        onClick = { onSelectPlanChip(code) },
                        shape = CircleShape,
                        color = if (isSelected) ext.heroAccent else ext.heroTrack.copy(alpha = 0.72f),
                        contentColor = if (isSelected) ext.heroContainer else ext.onHeroContainer,
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Oversized Circular Progress Ring with generous inner breathing room
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val compact = maxWidth < 330.dp
                val ringDiameter = if (compact) 244.dp else 276.dp
                val timerStyle = timerNumberStyle(compactScreen = compact)

                FastingProgressRing(
                    progress = snapshot?.progress ?: 0f,
                    progressColor = ext.heroAccent,
                    trackColor = ext.heroTrack,
                    tickColor = ext.onHeroContainer,
                    ringSize = ringDiameter,
                    strokeWidth = 18.dp,
                    endpointDotColor = ext.heroContainer
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        val statusTitle = when {
                            snapshot == null -> "进食窗口"
                            snapshot.goalReached -> "已达成原计划"
                            else -> "断食进行中"
                        }
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.heroAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = snapshot?.elapsedFormattedHms ?: FastingTimerEngine.formatHms(0L),
                            style = timerStyle,
                            color = ext.onHeroContainer,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val subtitle = when {
                            snapshot == null -> "当前方案 ${FastingTimerEngine.formatMinutesZh(selectedPlanFastMinutes)}"
                            snapshot.goalReached -> "已达目标 · 随时可确认结束"
                            else -> "距离目标还有 ${snapshot.remainingFormattedZh}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.heroSubtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (snapshot != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val elapsedH = snapshot.elapsedMillis / 3_600_000f
                            val topic = BodyStageSeed.topicForElapsedHours(elapsedH)
                            Surface(
                                onClick = onOpenBodyStages,
                                shape = CircleShape,
                                color = ext.heroTrack.copy(alpha = 0.85f),
                                contentColor = ext.onHeroContainer
                            ) {
                                Text(
                                    text = topic.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot?.clockAnomalyDetected == true) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.calmCautionContainer,
                    contentColor = ext.calmCaution
                ) {
                    Text(
                        text = "检测到系统时间发生调整，请核对开始时间以确保记录准确。",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Start & Predicted End Time Row with crisp center hairline divider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ext.heroTrack.copy(alpha = 0.52f))
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = activeSession != null) { onEditStartTimeClick() }
                ) {
                    Text(
                        text = "开始时间",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.heroSubtleText
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (activeSession != null) {
                            DateTimeUtils.formatRelativeDayTime(activeSession.startEpochMillis, clockFormat)
                        } else {
                            "尚未开始"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.onHeroContainer
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(1.dp)
                        .height(28.dp)
                        .background(ext.onHeroContainer.copy(alpha = 0.16f))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "预计结束",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.heroSubtleText
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (snapshot != null) {
                            DateTimeUtils.formatRelativeDayTime(snapshot.targetEndEpochMillis, clockFormat)
                        } else {
                            val predictedEnd = System.currentTimeMillis() + selectedPlanFastMinutes * 60_000L
                            DateTimeUtils.formatRelativeDayTime(predictedEnd, clockFormat)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ext.onHeroContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Contextual Action CTA
            val primaryLabel = when {
                activeSession == null -> "开始断食"
                snapshot?.goalReached == true -> "确认结束并保存"
                else -> "结束断食"
            }
            ExpressivePillButton(
                text = primaryLabel,
                icon = if (activeSession == null) Icons.Rounded.PlayArrow else Icons.Rounded.Stop,
                onClick = { if (activeSession == null) onStartFastClick() else onEndFastClick() },
                containerColor = ext.heroAccent,
                contentColor = ext.heroContainer,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Tactile Secondary Actions Pill Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeSession != null) {
                    HeroSecondaryPill(
                        label = "改开始",
                        icon = Icons.Outlined.EditCalendar,
                        onClick = onEditStartTimeClick,
                        containerColor = ext.heroTrack.copy(alpha = 0.45f),
                        contentColor = ext.onHeroContainer.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f)
                    )
                }
                HeroSecondaryPill(
                    label = "更换计划",
                    icon = Icons.Outlined.SwapHoriz,
                    onClick = onChangePlanClick,
                    containerColor = ext.heroTrack.copy(alpha = 0.45f),
                    contentColor = ext.onHeroContainer.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
                HeroSecondaryPill(
                    label = "时间安排",
                    icon = Icons.Outlined.Schedule,
                    onClick = onViewScheduleClick,
                    containerColor = ext.heroTrack.copy(alpha = 0.45f),
                    contentColor = ext.onHeroContainer.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
            }
            }
        }
    }
}

@Composable
private fun HeroSecondaryPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.defaultMinSize(minHeight = 40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TrackOnlyHeroCard(
    onEnableFasting: () -> Unit,
    onOpenCheckIn: () -> Unit
) {
    val ext = ShikeThemeDefaults.extendedColors
    Surface(
        shape = ExpressiveShapes.HeroContainer,
        color = ext.heroContainer,
        contentColor = ext.onHeroContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusPillBadge(
                label = "仅记录健康数据模式",
                icon = Icons.Rounded.HealthAndSafety,
                containerColor = ext.heroTrack,
                contentColor = ext.heroAccent
            )
            Text(
                text = "专注规律三餐、饮水、睡眠与身体感受",
                style = MaterialTheme.typography.headlineSmall,
                color = ext.onHeroContainer
            )
            Text(
                text = "你当前选择了不开启断食计时，依然可以完整使用饮水、体重趋势、月历打卡与全部健康知识库。",
                style = MaterialTheme.typography.bodyMedium,
                color = ext.heroSubtleText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressivePillButton(
                    text = "今日身体打卡",
                    onClick = onOpenCheckIn,
                    containerColor = ext.heroAccent,
                    contentColor = ext.heroContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEnableFasting) {
                    Text("开启断食计时", color = ext.heroSubtleText)
                }
            }
        }
    }
}

@Composable
private fun BodyStageDynamicCard(
    activeSession: FastingSessionEntity?,
    onClick: () -> Unit
) {
    val elapsedHours = activeSession?.let {
        ((System.currentTimeMillis() - it.startEpochMillis).coerceAtLeast(0L) / 3_600_000f)
    } ?: 0f
    val topic = BodyStageSeed.topicForElapsedHours(elapsedHours)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BodyStageIllustration(
                type = topic.artwork,
                size = 74.dp,
                primaryTint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeSession != null) "身体变化科普 · 当前参考阶段" else "身体正在发生什么 · 科普",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = topic.oneLineSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "查看完整时间轴与科学说明 →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun QuickWaterCard(
    todayWaterMl: Int,
    goalMl: Int,
    favoriteCupMl: Int,
    volumeUnit: com.shike.fasting.domain.model.VolumeUnit,
    rippleTick: Int,
    onQuickAdd: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ShikeThemeDefaults.extendedColors
    val haptic = LocalHapticFeedback.current
    val progress = (todayWaterMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        onClick = onOpenDetail,
        shape = ExpressiveShapes.QuickCardLeft,
        color = ext.waterContainer,
        contentColor = ext.onWaterContainer,
        modifier = modifier.height(198.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = ext.waterAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("今日饮水", style = MaterialTheme.typography.labelLarge)
                }
                WaterWaveOrb(
                    progress = progress,
                    rippleTrigger = rippleTick,
                    waveColor = ext.waterAccent.copy(alpha = 0.78f),
                    backWaveColor = ext.waterAccent.copy(alpha = 0.34f),
                    trackColor = ext.waterAccent.copy(alpha = 0.16f),
                    size = 40.dp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RollingMetricText(
                    value = UnitConverter.formatVolume(todayWaterMl, volumeUnit),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = ext.onWaterContainer
                )
                Text(
                    text = "目标 ${UnitConverter.formatVolume(goalMl, volumeUnit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.onWaterContainer.copy(alpha = 0.75f)
                )
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickAdd()
                },
                shape = CircleShape,
                color = ext.waterAccent,
                contentColor = ext.waterContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${favoriteCupMl} mL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun QuickWeightCard(
    recentWeights: List<com.shike.fasting.data.local.entity.WeightRecordEntity>,
    weightUnit: com.shike.fasting.domain.model.WeightUnit,
    hideWeight: Boolean,
    onQuickRecord: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ShikeThemeDefaults.extendedColors
    val latest = recentWeights.firstOrNull()
    val previous = recentWeights.getOrNull(1)
    val deltaKg = if (latest != null && previous != null) latest.weightKg - previous.weightKg else null
    val sparkValues = remember(recentWeights) { recentWeights.take(7).reversed().map { it.weightKg } }

    Surface(
        onClick = onOpenDetail,
        shape = ExpressiveShapes.QuickCardRight,
        color = ext.weightContainer,
        contentColor = ext.onWeightContainer,
        modifier = modifier.height(198.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorWeight,
                        contentDescription = null,
                        tint = ext.weightAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("体重管理", style = MaterialTheme.typography.labelLarge)
                }
                if (sparkValues.size >= 2 && !hideWeight) {
                    MiniSparkline(
                        values = sparkValues,
                        lineColor = ext.weightAccent,
                        modifier = Modifier
                            .width(48.dp)
                            .height(24.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val mainValue = when {
                    hideWeight -> "已隐藏"
                    latest != null -> UnitConverter.formatWeight(latest.weightKg, weightUnit)
                    else -> "待记录"
                }
                Text(
                    text = mainValue,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = ext.onWeightContainer,
                    maxLines = 1
                )

                val subLabel = when {
                    hideWeight -> "点击查看隐私趋势"
                    deltaKg != null -> "较上次 ${UnitConverter.formatWeightDelta(deltaKg, weightUnit)}"
                    latest != null -> "已记录 1 次"
                    else -> "记录关注长期趋势"
                }
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.onWeightContainer.copy(alpha = 0.75f),
                    maxLines = 1
                )
            }

            Surface(
                onClick = onQuickRecord,
                shape = CircleShape,
                color = ext.weightAccent,
                contentColor = ext.weightContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("记录体重", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun TodayCheckInCard(
    fastingDone: Boolean,
    waterDone: Boolean,
    feelingDone: Boolean,
    weightDone: Boolean,
    note: String,
    onOpenFeeling: () -> Unit,
    onOpenNote: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenWeight: () -> Unit
) {
    val ext = ShikeThemeDefaults.extendedColors
    val items = listOf(
        Triple("断食记录", fastingDone, {}),
        Triple("饮水记录", waterDone, onOpenWater),
        Triple("身体感受", feelingDone, onOpenFeeling),
        Triple("体重记录", weightDone, onOpenWeight)
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val doneCount = items.count { it.second }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("今日打卡", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = CircleShape,
                        color = if (doneCount > 0) ext.gentleSuccessContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (doneCount > 0) ext.gentleSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            "$doneCount / 4",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                TextButton(onClick = onOpenNote) {
                    Text(if (note.isBlank()) "添加备注" else "编辑备注")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { (label, done, action) ->
                    Surface(
                        onClick = action,
                        shape = RoundedCornerShape(18.dp),
                        color = if (done) ext.gentleSuccessContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (done) ext.gentleSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = if (done) "${label}已记录" else "${label}待记录",
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (note.isNotBlank()) {
                Text(
                    text = "今日备注：$note",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartFastBottomSheet(
    planCode: String,
    targetMinutes: Int,
    clockFormat: ClockFormat,
    onDismiss: () -> Unit,
    onConfirmStart: (startEpochMillis: Long, isSocialMode: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = now, 1 = last meal (-30m..-4h), 2 = custom yesterday/today
    var offsetMinutesBack by remember { mutableFloatStateOf(0f) }
    var customDayYesterday by remember { mutableStateOf(false) }
    var customHour by remember { mutableIntStateOf(20) }
    var customMinute by remember { mutableIntStateOf(0) }
    var isSocialMode by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val startMillis = when (selectedMode) {
        0 -> now
        1 -> now - (offsetMinutesBack.roundToInt() * 60_000L)
        else -> {
            val baseDate = if (customDayYesterday) LocalDate.now().minusDays(1) else LocalDate.now()
            val dt = LocalDateTime.of(baseDate, LocalTime.of(customHour, customMinute))
            dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
    val predictedEnd = startMillis + targetMinutes * 60_000L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ExpressiveShapes.BottomSheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("开始断食 · $planCode", style = MaterialTheme.typography.headlineSmall)
            Text(
                "选择开始时刻，确认预计结束时间后即可开始。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedMode == 0, onClick = { selectedMode = 0 }, label = { Text("从现在开始") })
                FilterChip(selected = selectedMode == 1, onClick = { selectedMode = 1; offsetMinutesBack = 30f }, label = { Text("最后一口") })
                FilterChip(selected = selectedMode == 2, onClick = { selectedMode = 2 }, label = { Text("自定义过去") })
            }

            if (selectedMode == 1) {
                Text(
                    "大约在 ${offsetMinutesBack.roundToInt()} 分钟前结束进食",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = offsetMinutesBack,
                    onValueChange = { offsetMinutesBack = it },
                    valueRange = 5f..240f,
                    steps = 46
                )
            } else if (selectedMode == 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !customDayYesterday, onClick = { customDayYesterday = false }, label = { Text("今天") })
                    FilterChip(selected = customDayYesterday, onClick = { customDayYesterday = true }, label = { Text("昨天") })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("小时：$customHour 点", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = customHour.toFloat(),
                            onValueChange = { customHour = it.roundToInt() },
                            valueRange = 0f..23f,
                            steps = 22
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("分钟：$customMinute 分", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = customMinute.toFloat(),
                            onValueChange = { customMinute = (it.roundToInt() / 5) * 5 },
                            valueRange = 0f..55f,
                            steps = 10
                        )
                    }
                }
            }

            FilterChip(
                selected = isSocialMode,
                onClick = { isSocialMode = !isSocialMode },
                label = { Text("标记为临时聚餐弹性调整") }
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("开始时间", style = MaterialTheme.typography.labelSmall)
                        Text(
                            DateTimeUtils.formatRelativeDayTime(startMillis, clockFormat),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("预计结束", style = MaterialTheme.typography.labelSmall)
                        Text(
                            DateTimeUtils.formatRelativeDayTime(predictedEnd, clockFormat),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            ExpressivePillButton(
                text = "确认开始断食",
                onClick = { onConfirmStart(startMillis, isSocialMode) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStartTimeBottomSheet(
    currentStartMillis: Long,
    targetMinutes: Int,
    clockFormat: ClockFormat,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val initZdt = remember(currentStartMillis) {
        Instant.ofEpochMilli(currentStartMillis).atZone(ZoneId.systemDefault())
    }
    var isYesterday by remember { mutableStateOf(initZdt.toLocalDate().isBefore(LocalDate.now())) }
    var hour by remember { mutableIntStateOf(initZdt.hour) }
    var minute by remember { mutableIntStateOf(initZdt.minute) }

    val candidateDate = if (isYesterday) LocalDate.now().minusDays(1) else LocalDate.now()
    val newStartMillis = LocalDateTime.of(candidateDate, LocalTime.of(hour, minute))
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val predictedEnd = newStartMillis + targetMinutes * 60_000L

    ModalBottomSheet(onDismissRequest = onDismiss, shape = ExpressiveShapes.BottomSheet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("修改开始时间", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !isYesterday, onClick = { isYesterday = false }, label = { Text("今天") })
                FilterChip(selected = isYesterday, onClick = { isYesterday = true }, label = { Text("昨天") })
            }
            Text("开始时刻：${String.format("%02d:%02d", hour, minute)}", style = MaterialTheme.typography.titleMedium)
            Slider(value = hour.toFloat(), onValueChange = { hour = it.roundToInt() }, valueRange = 0f..23f, steps = 22)
            Slider(value = minute.toFloat(), onValueChange = { minute = it.roundToInt() }, valueRange = 0f..59f)

            Text(
                "修改后预计结束：${DateTimeUtils.formatRelativeDayTime(predictedEnd, clockFormat)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            ExpressivePillButton(
                text = "保存修改并同步提醒",
                onClick = { onSave(newStartMillis) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndFastConfirmationSheet(
    session: FastingSessionEntity,
    clockFormat: ClockFormat,
    onDismiss: () -> Unit,
    onConfirmEnd: (Long) -> Unit
) {
    val now = System.currentTimeMillis()
    val elapsedMs = (now - session.startEpochMillis).coerceAtLeast(0L)
    val reached = elapsedMs >= session.targetDurationMinutes * 60_000L

    ModalBottomSheet(onDismissRequest = onDismiss, shape = ExpressiveShapes.BottomSheet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (reached) "确认结束并保存记录" else "现在结束本次断食？",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (reached) {
                    "你已完成本次计划时长，确认实际结束时间后会完整保存。"
                } else {
                    "随时都可以结束断食，我们会真实保存本次已断食的 ${FastingTimerEngine.formatDurationZh(elapsedMs)}，不会有任何负面评价。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("开始：${DateTimeUtils.formatRelativeDayTime(session.startEpochMillis, clockFormat)}")
                    Text("结束：${DateTimeUtils.formatRelativeDayTime(now, clockFormat)}")
                    Text(
                        "实际时长：${FastingTimerEngine.formatDurationZh(elapsedMs)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            ExpressivePillButton(
                text = "确认结束断食",
                onClick = { onConfirmEnd(now) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text("继续保持")
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun FastCompletionCelebrationDialog(
    session: FastingSessionEntity,
    nextPlanCode: String,
    clockFormat: ClockFormat,
    onSaveFeedback: (feelingTag: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tags = listOf("轻松舒适", "状态平稳", "略感饥饿", "提前照顾身体")
    var selectedTag by remember { mutableStateOf(tags.first()) }
    var note by remember { mutableStateOf("") }
    val actualText = FastingTimerEngine.formatMinutesZh(session.actualDurationMinutes ?: 0)
    val plannedText = FastingTimerEngine.formatMinutesZh(session.targetDurationMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("本次记录已保存", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "细嚼慢咽享用温和均衡的第一餐吧",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("实际断食：$actualText", style = MaterialTheme.typography.titleMedium)
                        Text("原计划：$plannedText · 方案 ${session.planCode}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "时段：${DateTimeUtils.formatRelativeDayTime(session.startEpochMillis, clockFormat)} → ${DateTimeUtils.formatRelativeDayTime(session.endEpochMillis ?: System.currentTimeMillis(), clockFormat)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("下一次默认方案：$nextPlanCode", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("这次身体感受如何？", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("可选备注（如开餐食物、精力感受）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSaveFeedback(selectedTag, note.trim()) }) {
                Text("完成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("跳过备注") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickWeightBottomSheet(
    initialKg: Double,
    unit: com.shike.fasting.domain.model.WeightUnit,
    onDismiss: () -> Unit,
    onSave: (weightKg: Double, note: String) -> Unit
) {
    val initDisplay = remember(initialKg, unit) { UnitConverter.kgToDisplay(initialKg, unit) }
    var textValue by remember { mutableStateOf(String.format("%.1f", initDisplay)) }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = ExpressiveShapes.BottomSheet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("快速记录体重 (${unit.symbol})", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = textValue,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,3}(\\.\\d{0,1})?$"))) {
                        textValue = input
                    }
                },
                label = { Text("当前体重 (${unit.symbol})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注（可选，如晨起空腹）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ExpressivePillButton(
                text = "保存体重",
                onClick = {
                    val v = textValue.toDoubleOrNull()
                    if (v != null && v > 10.0) {
                        onSave(UnitConverter.displayToKg(v, unit), note.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyFeelingBottomSheet(
    isFastingActive: Boolean,
    onDismiss: () -> Unit,
    onImmediateEndFast: () -> Unit,
    onSave: (MoodLevel?, Int?, Int?, Set<DiscomfortSymptom>, Int?, String) -> Unit
) {
    var selectedMood by remember { mutableStateOf<MoodLevel?>(MoodLevel.GOOD) }
    var hunger by remember { mutableIntStateOf(2) }
    var energy by remember { mutableIntStateOf(4) }
    var sleepHours by remember { mutableFloatStateOf(7.5f) }
    var includeSleep by remember { mutableStateOf(true) }
    var selectedSymptoms by remember { mutableStateOf(setOf<DiscomfortSymptom>()) }
    var note by remember { mutableStateOf("") }

    val safety = remember(selectedSymptoms, selectedMood) {
        SafetyAdvisor.evaluateSymptoms(selectedSymptoms, selectedMood)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = ExpressiveShapes.BottomSheet) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { Text("记录今日身体感受", style = MaterialTheme.typography.headlineSmall) }

            item {
                Text("今天心情", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MoodLevel.entries) { m ->
                        FilterChip(
                            selected = selectedMood == m,
                            onClick = { selectedMood = m },
                            label = { Text(m.label) }
                        )
                    }
                }
            }

            item {
                Text("饥饿感（1 很轻松 — 5 非常饿）：$hunger 级", style = MaterialTheme.typography.labelLarge)
                Slider(value = hunger.toFloat(), onValueChange = { hunger = it.roundToInt() }, valueRange = 1f..5f, steps = 3)
            }

            item {
                Text("精力水平（1 疲惫 — 5 充沛）：$energy 级", style = MaterialTheme.typography.labelLarge)
                Slider(value = energy.toFloat(), onValueChange = { energy = it.roundToInt() }, valueRange = 1f..5f, steps = 3)
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("昨晚睡眠：${String.format("%.1f", sleepHours)} 小时", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = includeSleep, onClick = { includeSleep = !includeSleep }, label = { Text(if (includeSleep) "记录睡眠" else "跳过睡眠") })
                }
                if (includeSleep) {
                    Slider(value = sleepHours, onValueChange = { sleepHours = (it * 2f).roundToInt() / 2f }, valueRange = 3f..12f, steps = 17)
                }
            }

            item {
                Text("是否有身体不适信号？（可多选）", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DiscomfortSymptom.entries) { sym ->
                        val picked = sym in selectedSymptoms
                        FilterChip(
                            selected = picked,
                            onClick = {
                                selectedSymptoms = if (picked) selectedSymptoms - sym else selectedSymptoms + sym
                            },
                            label = { Text(sym.label) }
                        )
                    }
                }
            }

            if (safety.level != SafetyAlertLevel.NONE) {
                item {
                    val isUrgent = safety.level == SafetyAlertLevel.EMERGENCY_HELP || safety.level == SafetyAlertLevel.STOP_FAST_RECOMMENDED
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                safety.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                safety.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            if (isFastingActive && isUrgent) {
                                ExpressivePillButton(
                                    text = "立即结束当前断食",
                                    onClick = onImmediateEndFast,
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("今日小记（可选）") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                ExpressivePillButton(
                    text = "保存今日感受",
                    onClick = {
                        onSave(
                            selectedMood,
                            hunger,
                            energy,
                            selectedSymptoms,
                            if (includeSleep) (sleepHours * 60f).roundToInt() else null,
                            note.trim()
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
