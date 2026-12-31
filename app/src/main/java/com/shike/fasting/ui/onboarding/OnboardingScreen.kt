package com.shike.fasting.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.shike.fasting.core.brand.BrandConfig
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.designSystem.components.ConnectedSegmentedGroup
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.ShikeBrandEmblem
import com.shike.fasting.domain.engine.UnitConverter
import com.shike.fasting.domain.model.AgeBracket
import com.shike.fasting.domain.model.ClockFormat
import com.shike.fasting.domain.model.FastingPlanType
import com.shike.fasting.domain.model.GoalOption
import com.shike.fasting.domain.model.WeightUnit
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    container: AppContainer,
    onCompleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) } // 0..5

    var selectedGoals by remember { mutableStateOf(setOf(GoalOption.REGULAR_EATING)) }
    var nickname by remember { mutableStateOf("") }
    var ageBracket by remember { mutableStateOf<AgeBracket?>(null) }
    var heightText by remember { mutableStateOf("") }
    var currentWeightText by remember { mutableStateOf("") }
    var targetWeightText by remember { mutableStateOf("") }
    var weightUnit by remember { mutableStateOf(WeightUnit.KG) }

    var wakeMinute by remember { mutableIntStateOf(7 * 60 + 30) }
    var sleepMinute by remember { mutableIntStateOf(23 * 60) }
    var breakfastMinute by remember { mutableIntStateOf(8 * 60 + 30) }
    var dinnerEndMinute by remember { mutableIntStateOf(19 * 60 + 30) }
    var weekendDifferent by remember { mutableStateOf(false) }

    var trackOnlyMode by remember { mutableStateOf(false) }
    var selectedPlan by remember { mutableStateOf(FastingPlanType.PLAN_12_12) }

    fun finishOnboarding(forceTrackOnly: Boolean = trackOnlyMode) {
        scope.launch {
            val isMinor = ageBracket?.isMinor == true
            val effectiveTrackOnly = forceTrackOnly || isMinor || (GoalOption.TRACK_ONLY in selectedGoals)
            val currentW = currentWeightText.toDoubleOrNull()?.let { UnitConverter.displayToKg(it, weightUnit) }
            val targetW = targetWeightText.toDoubleOrNull()?.let { UnitConverter.displayToKg(it, weightUnit) }

            val profile = UserProfileEntity(
                nickname = nickname.trim(),
                ageBracket = ageBracket?.name.orEmpty(),
                heightCm = heightText.toDoubleOrNull()?.coerceIn(100.0, 230.0),
                initialWeightKg = currentW,
                targetWeightKg = targetW,
                goalCodesCsv = selectedGoals.joinToString(",") { it.name },
                wakeTimeMinutes = wakeMinute,
                sleepTimeMinutes = sleepMinute,
                breakfastTimeMinutes = breakfastMinute,
                dinnerEndTimeMinutes = dinnerEndMinute,
                weekendScheduleDifferent = weekendDifferent,
                trackOnlyMode = effectiveTrackOnly
            )
            container.healthRepository.saveProfile(profile)
            if (currentW != null) {
                container.healthRepository.addWeightRecord(currentW, note = "初始记录")
            }
            if (!effectiveTrackOnly) {
                container.fastingRepository.selectPlan(selectedPlan.code)
                container.fastingRepository.updatePlanSchedule(
                    planCode = selectedPlan.code,
                    fastingMinutes = selectedPlan.defaultFastMinutes,
                    defaultStartMinuteOfDay = dinnerEndMinute,
                    useWeekendSplit = weekendDifferent
                )
            }
            container.preferencesStore.update {
                it.copy(onboardingCompleted = true, weightUnit = weightUnit)
            }
            onCompleted()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top progress & skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "第 ${step + 1} / 6 步",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { finishOnboarding(forceTrackOnly = false) }) {
                Text("直接进入")
            }
        }
        LinearProgressIndicator(
            progress = { (step + 1) / 6f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            label = "onboardingStep"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentStep) {
                    0 -> {
                        Spacer(modifier = Modifier.height(24.dp))
                        ShikeBrandEmblem(size = 112.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${BrandConfig.APP_NAME_ZH} · ${BrandConfig.APP_NAME_EN}",
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            text = BrandConfig.TAGLINE_ZH,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("轻松、科学、零压力的个人健康伴侣", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "• 所有健康数据默认仅保存在你的本机设备\n• 无需注册登录，无广告，无订阅弹窗\n• 不制造身材焦虑，随时可以调整或停止",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    1 -> {
                        Text("你希望「食刻」陪伴你做什么？", style = MaterialTheme.typography.headlineMedium)
                        Text("可多选，之后随时可以更改。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        GoalOption.entries.forEach { goal ->
                            val picked = goal in selectedGoals
                            Surface(
                                onClick = {
                                    selectedGoals = if (picked) selectedGoals - goal else selectedGoals + goal
                                    if (goal == GoalOption.TRACK_ONLY && !picked) trackOnlyMode = true
                                },
                                shape = RoundedCornerShape(22.dp),
                                color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(goal.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    2 -> {
                        Text("基本信息（全部可选）", style = MaterialTheme.typography.headlineMedium)
                        Text("跳过也可以正常使用全部功能。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it },
                            label = { Text("昵称（用于首页问候）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("年龄段", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AgeBracket.entries.take(3).forEach { ab ->
                                FilterChip(selected = ageBracket == ab, onClick = { ageBracket = ab }, label = { Text(ab.label) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AgeBracket.entries.drop(3).forEach { ab ->
                                FilterChip(selected = ageBracket == ab, onClick = { ageBracket = ab }, label = { Text(ab.label) })
                            }
                        }
                        Text("常用体重单位", style = MaterialTheme.typography.labelLarge)
                        ConnectedSegmentedGroup(
                            items = WeightUnit.entries,
                            selectedItem = weightUnit,
                            itemLabel = { it.label },
                            onSelect = { weightUnit = it }
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("身高 cm（可选）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = currentWeightText,
                                onValueChange = { currentWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("当前体重 (${weightUnit.symbol})") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("目标体重（可选）") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    3 -> {
                        Text("了解你的日常作息", style = MaterialTheme.typography.headlineMedium)
                        Text("帮助我们展示最顺手的时间示例。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        RoutineSliderItem("通常起床时间", wakeMinute) { wakeMinute = it }
                        RoutineSliderItem("通常早餐时间", breakfastMinute) { breakfastMinute = it }
                        RoutineSliderItem("通常晚餐结束时间", dinnerEndMinute) { dinnerEndMinute = it }
                        RoutineSliderItem("通常入睡时间", sleepMinute) { sleepMinute = it }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("工作日与周末作息不同", style = MaterialTheme.typography.titleSmall)
                                    Text("开启后可在方案页分别设置周末节奏", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = weekendDifferent, onCheckedChange = { weekendDifferent = it })
                            }
                        }
                    }

                    4 -> {
                        Text("安全与适用提示", style = MaterialTheme.typography.headlineMedium)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("轻断食并不适合所有人", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "• 未成年人、孕期或哺乳期人群、有进食障碍史的人群不引导进行断食。\n• 体重过低、患有糖尿病、正在使用降糖药、需随餐用药或有基础慢性疾病的人群，请先咨询医疗专业人员。\n• 任何时候感到头晕、手抖、出冷汗或明显不适，请立即停止断食并进食。",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        if (ageBracket?.isMinor == true) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "你选择了 18 岁以下年龄段，系统将为你自动启用「仅记录健康数据」模式，专注于饮水、睡眠与日常健康科普。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { finishOnboarding(forceTrackOnly = true) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("仅记录健康数据（不开启断食计时）")
                        }
                    }

                    5 -> {
                        Text("选择轻松上手的初始方案", style = MaterialTheme.typography.headlineMedium)
                        val dinnerText = UnitConverter.formatMinuteOfDay(dinnerEndMinute, ClockFormat.H24)
                        Text(
                            "基于你通常在 $dinnerText 结束晚餐的作息，以下温和方案更容易融入生活（不会根据体重推荐激进计划）：",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            FastingPlanType.PLAN_12_12 to "保留规律三餐，从减少夜间加餐开始（次日 ${UnitConverter.formatMinuteOfDay((dinnerEndMinute + 12 * 60) % 1440, ClockFormat.H24)} 开餐）",
                            FastingPlanType.PLAN_14_10 to "兼顾工作与家庭晚餐的平衡选择（次日 ${UnitConverter.formatMinuteOfDay((dinnerEndMinute + 14 * 60) % 1440, ClockFormat.H24)} 开餐）",
                            FastingPlanType.PLAN_16_8 to "进食窗口更集中，适合已习惯较晚早餐的人（次日 ${UnitConverter.formatMinuteOfDay((dinnerEndMinute + 16 * 60) % 1440, ClockFormat.H24)} 开餐）"
                        ).forEach { (plan, desc) ->
                            val picked = selectedPlan == plan
                            Surface(
                                onClick = { selectedPlan = plan },
                                shape = RoundedCornerShape(24.dp),
                                color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(plan.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("上一步")
                }
            }
            ExpressivePillButton(
                text = if (step < 5) "继续" else "开启「食刻」",
                onClick = {
                    if (step < 5) {
                        if (step == 4 && ageBracket?.isMinor == true) {
                            finishOnboarding(forceTrackOnly = true)
                        } else {
                            step += 1
                        }
                    } else {
                        finishOnboarding()
                    }
                },
                modifier = Modifier.weight(1.6f)
            )
        }
    }
    }
}

@Composable
private fun RoutineSliderItem(
    label: String,
    minuteOfDay: Int,
    onChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                UnitConverter.formatMinuteOfDay(minuteOfDay, ClockFormat.H24),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = minuteOfDay.toFloat(),
            onValueChange = { onChange(((it.roundToInt() / 30) * 30).coerceIn(0, 23 * 60 + 30)) },
            valueRange = 0f..(23 * 60 + 30).toFloat()
        )
    }
}
