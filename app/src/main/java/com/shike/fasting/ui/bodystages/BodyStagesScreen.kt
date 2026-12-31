package com.shike.fasting.ui.bodystages

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.shike.fasting.data.seed.BodyStageSeed
import com.shike.fasting.designSystem.components.BodyStageIllustration
import com.shike.fasting.designSystem.components.ExpressivePillButton
import com.shike.fasting.designSystem.components.StatusPillBadge
import com.shike.fasting.designSystem.theme.ExpressiveShapes
import com.shike.fasting.designSystem.theme.ShikeThemeDefaults
import com.shike.fasting.domain.engine.FastingTimerEngine
import com.shike.fasting.domain.engine.SafetyAdvisor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyStagesScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val activeSession by container.fastingRepository.activeSessionFlow.collectAsState(initial = null)
    val ext = ShikeThemeDefaults.extendedColors

    val elapsedMillis = activeSession?.let { (System.currentTimeMillis() - it.startEpochMillis).coerceAtLeast(0L) } ?: 0L
    val elapsedHours = elapsedMillis / 3_600_000f
    val currentTopic = BodyStageSeed.topicForElapsedHours(elapsedHours)

    var selectedTopicId by remember(currentTopic.id) { mutableStateOf(currentTopic.id) }
    var showDiscomfortSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("身体正在发生什么") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Layer 1: Strictly separated actual measurable fasting progress
            item(key = "layer1_progress") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = ext.heroContainer,
                    contentColor = ext.onHeroContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "第一层 · 你的实际断食计时",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.heroAccent
                        )
                        if (activeSession != null) {
                            Text(
                                "本次已持续 ${FastingTimerEngine.formatDurationZh(elapsedMillis)}（方案 ${activeSession!!.planCode}）",
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.onHeroContainer
                            )
                            Text(
                                "计时仅记录客观经过的时间，下方科普用于帮助你理解一般人体代谢规律，并非体内实测结果。",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.heroSubtleText
                            )
                        } else {
                            Text(
                                "当前处于进食窗口",
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.onHeroContainer
                            )
                            Text(
                                "你可以随时浏览下方 6 个生理科普主题，提前了解餐后消化与空腹期间的一般身体变化。",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.heroSubtleText
                            )
                        }
                    }
                }
            }

            // Prominent safety entry: "出现不适怎么办"
            item(key = "discomfort_cta") {
                Surface(
                    onClick = { showDiscomfortSheet = true },
                    shape = RoundedCornerShape(22.dp),
                    color = ext.calmCautionContainer,
                    contentColor = ext.calmCaution,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("出现不适怎么办？", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("头晕、手抖、出冷汗或明显乏力时的安全处理指南", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("查看", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Permanent scientific disclaimer banner
            item(key = "permanent_disclaimer") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            BrandConfig.BODY_STAGE_DISCLAIMER,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Layer 2: Horizontal Stage Selector Timeline
            item(key = "layer2_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("第二层 · 一般性身体变化科普", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BodyStageSeed.topics, key = { it.id }) { topic ->
                            FilterChip(
                                selected = selectedTopicId == topic.id,
                                onClick = { selectedTopicId = topic.id },
                                label = { Text("${topic.order}. ${topic.title}") }
                            )
                        }
                    }
                }
            }

            // Full scrollable cards for all 6 physiological education topics
            items(BodyStageSeed.topics, key = { it.id }) { topic ->
                val isHighlighted = topic.id == selectedTopicId
                val isCurrentRef = activeSession != null && topic.id == currentTopic.id
                Surface(
                    onClick = { selectedTopicId = topic.id },
                    shape = RoundedCornerShape(28.dp),
                    color = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            BodyStageIllustration(
                                type = topic.artwork,
                                size = 80.dp,
                                primaryTint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isCurrentRef) {
                                    StatusPillBadge(
                                        label = "与当前计时接近的参考科普",
                                        icon = Icons.Rounded.Info,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Text(
                                    "${topic.order}. ${topic.title}",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    topic.typicalWindowLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            topic.oneLineSummary,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                        )

                        if (isHighlighted) {
                            Text("科学说明", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(topic.scientificExplanation, style = MaterialTheme.typography.bodyMedium)

                            Text("身体可能出现的感受（因人而异）", style = MaterialTheme.typography.labelLarge)
                            topic.possibleSensations.forEach { s ->
                                Text("• $s", style = MaterialTheme.typography.bodySmall)
                            }

                            Text("日常注意事项", style = MaterialTheme.typography.labelLarge)
                            topic.dailyPrecautions.forEach { p ->
                                Text("• $p", style = MaterialTheme.typography.bodySmall)
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "参考资料来源：${topic.sourceCitation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            Text(
                                "点击展开详细说明、可能感受与资料来源",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showDiscomfortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDiscomfortSheet = false },
            shape = ExpressiveShapes.BottomSheet
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item {
                    Text("出现不适怎么办", style = MaterialTheme.typography.headlineSmall)
                }
                if (activeSession != null) {
                    item {
                        ExpressivePillButton(
                            text = "立即结束当前断食",
                            onClick = {
                                scope.launch {
                                    container.fastingRepository.endActiveFast(feelingTag = "不适提前结束")
                                    showDiscomfortSheet = false
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(SafetyAdvisor.discomfortGuideSections) { (title, body) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
