package com.shike.fasting.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shike.fasting.core.di.AppContainer
import com.shike.fasting.data.local.QuickPrefsSnapshot
import com.shike.fasting.data.local.entity.DailyCheckInEntity
import com.shike.fasting.data.local.entity.FastingPlanEntity
import com.shike.fasting.data.local.entity.FastingSessionEntity
import com.shike.fasting.data.local.entity.HealthArticleEntity
import com.shike.fasting.data.local.entity.UserProfileEntity
import com.shike.fasting.data.local.entity.WaterRecordEntity
import com.shike.fasting.data.local.entity.WeightRecordEntity
import com.shike.fasting.data.repository.RepoResult
import com.shike.fasting.data.seed.BodyStageSeed
import com.shike.fasting.domain.model.BeverageType
import com.shike.fasting.domain.model.BodyStageTopic
import com.shike.fasting.domain.model.DiscomfortSymptom
import com.shike.fasting.domain.model.MoodLevel
import com.shike.fasting.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val profile: UserProfileEntity = UserProfileEntity(),
    val prefs: QuickPrefsSnapshot = QuickPrefsSnapshot(),
    val plans: List<FastingPlanEntity> = emptyList(),
    val selectedPlan: FastingPlanEntity? = null,
    val activeSession: FastingSessionEntity? = null,
    val lastCompletedSession: FastingSessionEntity? = null,
    val todayWaterMl: Int = 0,
    val latestWaterRecord: WaterRecordEntity? = null,
    val recentWeights: List<WeightRecordEntity> = emptyList(),
    val todayCheckIn: DailyCheckInEntity? = null,
    val dailyArticle: HealthArticleEntity? = null,
    val currentStageTopic: BodyStageTopic = BodyStageSeed.topics.first(),
    val completedCelebration: FastingSessionEntity? = null,
    val waterRippleTick: Int = 0
)

sealed interface TodayEvent {
    data class ShowMessage(val message: String, val undoWaterRecord: WaterRecordEntity? = null) : TodayEvent
}

class TodayViewModel(private val container: AppContainer) : ViewModel() {

    private val fastingRepo = container.fastingRepository
    private val healthRepo = container.healthRepository
    private val knowledgeRepo = container.knowledgeRepository

    private val celebrationSession = MutableStateFlow<FastingSessionEntity?>(null)
    private val waterRippleTick = MutableStateFlow(0)

    private val _events = MutableSharedFlow<TodayEvent>()
    val events = _events.asSharedFlow()

    private val todayKey: String get() = DateTimeUtils.localDateKey()

    private val coreFlow = combine(
        healthRepo.profileFlow,
        container.preferencesStore.prefsFlow,
        fastingRepo.plansFlow,
        fastingRepo.activeSessionFlow,
        fastingRepo.allSessionsFlow
    ) { profile, prefs, plans, active, allSessions ->
        CoreSlice(
            profile = profile ?: UserProfileEntity(),
            prefs = prefs,
            plans = plans,
            activeSession = active,
            lastCompleted = allSessions.firstOrNull { it.endEpochMillis != null }
        )
    }

    private val metricsFlow = combine(
        healthRepo.observeWaterForDate(todayKey),
        healthRepo.allWeightsFlow,
        healthRepo.allCheckInsFlow,
        knowledgeRepo.articlesFlow,
        celebrationSession
    ) { todayWaters, weights, checkIns, articles, celebration ->
        MetricsSlice(
            todayWaterMl = todayWaters.sumOf { it.amountMl },
            latestWater = todayWaters.firstOrNull(),
            recentWeights = weights.take(14),
            todayCheckIn = checkIns.firstOrNull { it.dateKey == todayKey },
            articles = articles,
            celebration = celebration
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreFlow,
        metricsFlow,
        waterRippleTick
    ) { core, metrics, ripple ->
        val selectedPlan = core.plans.firstOrNull { it.isSelected } ?: core.plans.firstOrNull()
        val elapsedHours = core.activeSession?.let {
            ((System.currentTimeMillis() - it.startEpochMillis).coerceAtLeast(0L) / 3_600_000f)
        } ?: 0f
        val stageTopic = BodyStageSeed.topicForElapsedHours(elapsedHours)
        val dailyArticle = knowledgeRepo.pickDailyArticle(
            articles = metrics.articles,
            stageId = if (core.activeSession != null) stageTopic.id else null
        )

        TodayUiState(
            profile = core.profile,
            prefs = core.prefs,
            plans = core.plans,
            selectedPlan = selectedPlan,
            activeSession = core.activeSession,
            lastCompletedSession = core.lastCompleted,
            todayWaterMl = metrics.todayWaterMl,
            latestWaterRecord = metrics.latestWater,
            recentWeights = metrics.recentWeights,
            todayCheckIn = metrics.todayCheckIn,
            dailyArticle = dailyArticle,
            currentStageTopic = stageTopic,
            completedCelebration = metrics.celebration,
            waterRippleTick = ripple
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayUiState()
    )

    fun selectPlanQuick(planCode: String) {
        viewModelScope.launch {
            fastingRepo.selectPlan(planCode)
            val active = fastingRepo.getActiveSession()
            val plan = fastingRepo.getSelectedPlan()
            if (active != null && plan != null) {
                fastingRepo.updateActiveTargetPlan(plan.code, plan.fastingMinutes)
                _events.emit(TodayEvent.ShowMessage("已将本次计划更新为 ${plan.code}"))
            } else {
                _events.emit(TodayEvent.ShowMessage("已切换默认方案为 $planCode"))
            }
        }
    }

    fun startFast(startEpochMillis: Long, customMinutes: Int? = null, isSocialMode: Boolean = false) {
        viewModelScope.launch {
            when (val res = fastingRepo.startFast(startEpochMillis, customTargetMinutes = customMinutes, isSocialMode = isSocialMode)) {
                is RepoResult.Success -> _events.emit(TodayEvent.ShowMessage("已开始本次断食记录"))
                is RepoResult.Error -> _events.emit(TodayEvent.ShowMessage(res.message))
            }
        }
    }

    fun updateStartTime(newStartEpochMillis: Long) {
        viewModelScope.launch {
            when (val res = fastingRepo.updateActiveStartTime(newStartEpochMillis)) {
                is RepoResult.Success -> _events.emit(TodayEvent.ShowMessage("已同步更新开始时间与预计结束时间"))
                is RepoResult.Error -> _events.emit(TodayEvent.ShowMessage(res.message))
            }
        }
    }

    fun endFast(endEpochMillis: Long, feelingTag: String = "", note: String = "") {
        viewModelScope.launch {
            when (val res = fastingRepo.endActiveFast(endEpochMillis, feelingTag, note)) {
                is RepoResult.Success -> {
                    healthRepo.refreshAchievements()
                    celebrationSession.value = res.data
                }
                is RepoResult.Error -> _events.emit(TodayEvent.ShowMessage(res.message))
            }
        }
    }

    fun updateFinishedSessionFeedback(session: FastingSessionEntity, feelingTag: String, note: String) {
        viewModelScope.launch {
            val end = session.endEpochMillis ?: return@launch
            fastingRepo.saveManualOrEditedSession(
                sessionId = session.id,
                planCode = session.planCode,
                targetDurationMinutes = session.targetDurationMinutes,
                startEpochMillis = session.startEpochMillis,
                endEpochMillis = end,
                feelingTag = feelingTag,
                note = note
            )
            celebrationSession.value = null
            _events.emit(TodayEvent.ShowMessage("本次断食感受已保存"))
        }
    }

    fun dismissCelebration() {
        celebrationSession.value = null
    }

    fun quickAddWater(amountMl: Int) {
        viewModelScope.launch {
            val added = healthRepo.addWaterRecord(amountMl, BeverageType.PLAIN_WATER)
            waterRippleTick.value += 1
            _events.emit(TodayEvent.ShowMessage("已记录 +${amountMl} mL 饮水", undoWaterRecord = added))
        }
    }

    fun undoWaterRecord(record: WaterRecordEntity) {
        viewModelScope.launch {
            healthRepo.deleteWaterRecord(record)
            _events.emit(TodayEvent.ShowMessage("已撤销上次饮水记录"))
        }
    }

    fun quickAddWeight(weightKg: Double, note: String = "") {
        viewModelScope.launch {
            healthRepo.addWeightRecord(weightKg = weightKg, note = note)
            _events.emit(TodayEvent.ShowMessage("已保存今日体重"))
        }
    }

    fun saveTodayFeeling(
        mood: MoodLevel?,
        hunger: Int?,
        energy: Int?,
        symptoms: Set<DiscomfortSymptom>,
        sleepMinutes: Int?,
        note: String
    ) {
        viewModelScope.launch {
            healthRepo.saveBodyFeelingAndSleep(
                date = LocalDate.now(),
                mood = mood,
                hungerLevel = hunger,
                energyLevel = energy,
                symptoms = symptoms,
                sleepDurationMinutes = sleepMinutes,
                note = note
            )
            _events.emit(TodayEvent.ShowMessage("今日身体感受已保存"))
        }
    }

    fun saveTodayNote(note: String) {
        viewModelScope.launch {
            healthRepo.saveDailyNote(LocalDate.now(), note)
            _events.emit(TodayEvent.ShowMessage("今日备注已更新"))
        }
    }

    fun enableFastingModeFromTrackOnly() {
        viewModelScope.launch {
            val profile = healthRepo.getProfile()
            healthRepo.saveProfile(profile.copy(trackOnlyMode = false))
            _events.emit(TodayEvent.ShowMessage("已切换为常规轻断食记录模式"))
        }
    }

    private data class CoreSlice(
        val profile: UserProfileEntity,
        val prefs: QuickPrefsSnapshot,
        val plans: List<FastingPlanEntity>,
        val activeSession: FastingSessionEntity?,
        val lastCompleted: FastingSessionEntity?
    )

    private data class MetricsSlice(
        val todayWaterMl: Int,
        val latestWater: WaterRecordEntity?,
        val recentWeights: List<WeightRecordEntity>,
        val todayCheckIn: DailyCheckInEntity?,
        val articles: List<HealthArticleEntity>,
        val celebration: FastingSessionEntity?
    )
}
