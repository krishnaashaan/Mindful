package com.example.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppCategoryOverrideEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.UserSettings
import com.example.data.repository.MindfulRepository
import com.example.domain.model.AnalyticsCalculator
import com.example.domain.model.AppUsageItem
import com.example.domain.model.LevelCalculator
import com.example.domain.model.LevelInfo
import com.example.domain.model.MindfulScoreCalculator
import com.example.domain.model.UsagePeriodSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val greeting: String = "Good Morning",
    val formattedDate: String = "",
    val levelInfo: LevelInfo = LevelCalculator.fromXp(0),
    val currentStreak: Int = 0,
    val streakFreezeCount: Int = 0,
    val isYesterdayFrozen: Boolean = false,
    val isInEveningSettlementWindow: Boolean = false,
    val weeklyRecap: AnalyticsCalculator.WeeklyWellbeingRecap? = null,
    val todayMinutes: Int = 0,
    val productiveMinutes: Int = 0,
    val distractingMinutes: Int = 0,
    val dailyGoalMinutes: Int = 240,
    val weeklyComparisonPercent: Int? = null,
    val dailyQuests: List<ChallengeEntity> = emptyList(),
    val topApps: List<AppUsageItem> = emptyList(),
    val hasUsagePermission: Boolean = false,
    val screenPickups: Int = 0,
    val totalAppLaunches: Int = 0,
    val averageSessionSeconds: Int = 0,
    val peakHour: Int? = null,
    val mindfulScore: Int = 0,
    val mindfulScoreLabel: String = "Ready to track",
    val totalFocusMinutes: Int = 0,
    val todayFocusMinutes: Int = 0,
    val isHardBlockingActive: Boolean = false,
    val configuredLimitsCount: Int = 0,
    val exceededLimitApps: List<AppUsageItem> = emptyList(),
    val nearLimitApps: List<AppUsageItem> = emptyList(),
    val homeArtworkUri: String = ""
) {
    val goalProgress: Float
        get() = if (dailyGoalMinutes > 0) {
            (todayMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isOverGoal: Boolean
        get() = todayMinutes > dailyGoalMinutes

    val completedQuestsCount: Int
        get() = dailyQuests.count { it.completed }
}

private data class HomeStaticBundle(
    val settings: UserSettings,
    val totalXp: Int,
    val challenges: List<ChallengeEntity>,
    val totalFocusMinutes: Int,
    val todayFocusMinutes: Int,
    val appOverrides: List<AppCategoryOverrideEntity>
)

private data class HomeLiveBundle(
    val snapshot: UsagePeriodSnapshot,
    val hasPermission: Boolean,
    val isAccessibilityEnabled: Boolean,
    val weeklyDelta: Int?,
    val weeklyRecap: AnalyticsCalculator.WeeklyWellbeingRecap?
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MindfulRepository
) : ViewModel() {

    private val focusBundleFlow = combine(
        repository.totalFocusMinutesFlow,
        repository.todayFocusMinutesFlow
    ) { totalFocus, todayFocus ->
        totalFocus to todayFocus
    }

    private val coreFlow = combine(
        repository.settingsFlow,
        repository.totalXpFlow,
        repository.challengesFlow,
        focusBundleFlow,
        repository.appOverridesFlow
    ) { settings, xp, challenges, focusPair, overrides ->
        HomeStaticBundle(settings, xp, challenges, focusPair.first, focusPair.second, overrides)
    }

    private val liveFlow = combine(
        repository.todaySnapshot,
        repository.hasUsagePermission,
        repository.isAccessibilityEnabled,
        repository.weeklyComparisonPercent,
        repository.weeklyWellbeingRecap
    ) { snapshot, hasPermission, isAccessibilityOn, weeklyDelta, weeklyRecap ->
        HomeLiveBundle(snapshot, hasPermission, isAccessibilityOn, weeklyDelta, weeklyRecap)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        coreFlow,
        liveFlow
    ) { core, live ->
        buildState(core, live)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            greeting = computeGreeting(),
            formattedDate = computeFormattedDate(),
            isInEveningSettlementWindow = AnalyticsCalculator.isInAutomaticSettlementWindow()
        )
    )

    private fun buildState(
        core: HomeStaticBundle,
        live: HomeLiveBundle
    ): HomeUiState {
        val snapshot = live.snapshot
        val hasPermission = live.hasPermission
        val dailyQuests = core.challenges.filter { it.type == "DAILY" }
        val totalMins = (snapshot.totalTimeMillis / 60_000L).toInt()
        val prodMins = (snapshot.productiveTimeMillis / 60_000L).toInt()
        val distMins = (snapshot.distractingTimeMillis / 60_000L).toInt()
        val (score, scoreLabel) = MindfulScoreCalculator.calculate(
            totalMinutes = totalMins,
            goalMinutes = core.settings.dailyGoalMinutes,
            productiveMinutes = prodMins,
            distractingMinutes = distMins,
            lateNightMinutes = snapshot.lateNightMinutes,
            focusMinutes = core.todayFocusMinutes,
            hasUsageData = hasPermission && totalMins > 0
        )

        val configuredLimitsCount = core.appOverrides.count { (it.dailyLimitMinutes ?: 0) > 0 }
        val exceededApps = if (hasPermission) snapshot.apps.filter { it.isOverLimit } else emptyList()
        val nearApps = if (hasPermission) snapshot.apps.filter { it.isNearLimit } else emptyList()
        val yesterdayIso = LocalDate.now().minusDays(1).toString()

        return HomeUiState(
            greeting = computeGreeting(),
            formattedDate = computeFormattedDate(),
            levelInfo = LevelCalculator.fromXp(core.totalXp),
            currentStreak = core.settings.currentStreak,
            streakFreezeCount = core.settings.streakFreezeCount,
            isYesterdayFrozen = core.settings.lastFrozenDateIso == yesterdayIso,
            isInEveningSettlementWindow = AnalyticsCalculator.isInAutomaticSettlementWindow(),
            weeklyRecap = live.weeklyRecap,
            todayMinutes = totalMins,
            productiveMinutes = prodMins,
            distractingMinutes = distMins,
            dailyGoalMinutes = core.settings.dailyGoalMinutes,
            weeklyComparisonPercent = live.weeklyDelta,
            dailyQuests = dailyQuests,
            topApps = snapshot.apps.take(4),
            hasUsagePermission = hasPermission,
            screenPickups = snapshot.screenPickups,
            totalAppLaunches = snapshot.totalAppLaunches,
            averageSessionSeconds = snapshot.averageSessionSeconds,
            peakHour = snapshot.peakHour,
            mindfulScore = score,
            mindfulScoreLabel = scoreLabel,
            totalFocusMinutes = core.totalFocusMinutes,
            todayFocusMinutes = core.todayFocusMinutes,
            isHardBlockingActive = live.isAccessibilityEnabled && core.settings.hardBlockingEnabled,
            configuredLimitsCount = configuredLimitsCount,
            exceededLimitApps = exceededApps,
            nearLimitApps = nearApps,
            homeArtworkUri = core.settings.homeArtworkUri
        )
    }

    fun refresh() {
        viewModelScope.launch {
            repository.initializeAndSync()
        }
    }

    fun claimQuest(challengeId: String) {
        viewModelScope.launch {
            repository.claimChallengeReward(challengeId)
        }
    }

    fun setHomeArtworkUri(uri: String) {
        viewModelScope.launch { repository.setHomeArtworkUri(uri) }
    }

    fun createUsageAccessIntent(): Intent = repository.createUsageAccessIntent()

    private fun computeGreeting(): String {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 5..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    private fun computeFormattedDate(): String {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }
}
