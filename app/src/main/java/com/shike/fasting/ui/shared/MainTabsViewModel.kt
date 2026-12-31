package com.shike.fasting.ui.shared

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.AchievementEntity
import com.shike.fasting.data.local.entity.ArticleBookmarkEntity
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.HealthArticleEntity
import com.shike.fasting.data.local.entity.MoodRecordEntity
import com.shike.fasting.data.local.entity.SleepRecordEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

@Immutable
data class MainTabsUiState(
    val sessions: List<FastingSessionEntity> = emptyList(),
    val activeSession: FastingSessionEntity? = null,
    val selectedPlan: FastingPlanEntity? = null,
    val checkIns: List<DailyCheckInEntity> = emptyList(),
    val waters: List<WaterRecordEntity> = emptyList(),
    val weights: List<WeightRecordEntity> = emptyList(),
    val moods: List<MoodRecordEntity> = emptyList(),
    val sleeps: List<SleepRecordEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val articles: List<HealthArticleEntity> = emptyList(),
    val bookmarks: List<ArticleBookmarkEntity> = emptyList(),
    val prefs: QuickPrefsSnapshot = QuickPrefsSnapshot(),
    // Pre-indexed lookup maps computed off the main thread for zero-jank tab switches
    val sessionsByDate: Map<String, List<FastingSessionEntity>> = emptyMap(),
    val checkInByDate: Map<String, DailyCheckInEntity> = emptyMap(),
    val waterTotalByDate: Map<String, Int> = emptyMap(),
    val latestWeightByDate: Map<String, WeightRecordEntity> = emptyMap(),
    val latestMoodByDate: Map<String, MoodRecordEntity> = emptyMap(),
    val sleepByDate: Map<String, SleepRecordEntity> = emptyMap(),
    val bookmarkByArticleId: Map<String, ArticleBookmarkEntity> = emptyMap()
)

/**
 * Shared warm ViewModel hoisted across the bottom navigation tabs (Calendar, Trends, Learn).
 * Pre-combines Room flows and builds indexed maps on Dispatchers.Default so switching tabs
 * renders complete data on frame 1 with zero cold SQLite queries and zero empty-state flashes.
 */
class MainTabsViewModel(container: AppContainer) : ViewModel() {

    private val fastingSlice = combine(
        container.fastingRepository.allSessionsFlow,
        container.fastingRepository.activeSessionFlow,
        container.fastingRepository.selectedPlanFlow,
        container.healthRepository.allCheckInsFlow
    ) { sessions, active, plan, checkIns ->
        FastingSlice(sessions, active, plan, checkIns)
    }

    private val metricsSlice = combine(
        container.healthRepository.allWaterFlow,
        container.healthRepository.allWeightsFlow,
        container.healthRepository.allMoodsFlow,
        container.healthRepository.allSleepsFlow,
        container.healthRepository.achievementsFlow
    ) { waters, weights, moods, sleeps, achievements ->
        MetricsSlice(waters, weights, moods, sleeps, achievements)
    }

    private val contentSlice = combine(
        container.knowledgeRepository.articlesFlow,
        container.knowledgeRepository.bookmarksFlow,
        container.preferencesStore.prefsFlow
    ) { articles, bookmarks, prefs ->
        ContentSlice(articles, bookmarks, prefs)
    }

    val uiState: StateFlow<MainTabsUiState> = combine(
        fastingSlice,
        metricsSlice,
        contentSlice
    ) { f, m, c ->
        val waterTotals = HashMap<String, Int>(m.waters.size)
        m.waters.forEach { w ->
            waterTotals[w.dateKey] = (waterTotals[w.dateKey] ?: 0) + w.amountMl
        }
        val latestWeights = HashMap<String, WeightRecordEntity>()
        m.weights.forEach { w ->
            if (!latestWeights.containsKey(w.dateKey)) latestWeights[w.dateKey] = w
        }
        val latestMoods = HashMap<String, MoodRecordEntity>()
        m.moods.forEach { md ->
            if (!latestMoods.containsKey(md.dateKey)) latestMoods[md.dateKey] = md
        }

        MainTabsUiState(
            sessions = f.sessions,
            activeSession = f.active,
            selectedPlan = f.plan,
            checkIns = f.checkIns,
            waters = m.waters,
            weights = m.weights,
            moods = m.moods,
            sleeps = m.sleeps,
            achievements = m.achievements,
            articles = c.articles,
            bookmarks = c.bookmarks,
            prefs = c.prefs,
            sessionsByDate = f.sessions.groupBy { it.archiveDate },
            checkInByDate = f.checkIns.associateBy { it.dateKey },
            waterTotalByDate = waterTotals,
            latestWeightByDate = latestWeights,
            latestMoodByDate = latestMoods,
            sleepByDate = m.sleeps.associateBy { it.dateKey },
            bookmarkByArticleId = c.bookmarks.associateBy { it.articleId }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = MainTabsUiState()
        )

    private data class FastingSlice(
        val sessions: List<FastingSessionEntity>,
        val active: FastingSessionEntity?,
        val plan: FastingPlanEntity?,
        val checkIns: List<DailyCheckInEntity>
    )

    private data class MetricsSlice(
        val waters: List<WaterRecordEntity>,
        val weights: List<WeightRecordEntity>,
        val moods: List<MoodRecordEntity>,
        val sleeps: List<SleepRecordEntity>,
        val achievements: List<AchievementEntity>
    )

    private data class ContentSlice(
        val articles: List<HealthArticleEntity>,
        val bookmarks: List<ArticleBookmarkEntity>,
        val prefs: QuickPrefsSnapshot
    )
}
