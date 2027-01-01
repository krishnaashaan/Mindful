package com.example.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AchievementEntity
import com.example.data.local.DailyUsageEntity
import com.example.data.local.UserSettings
import com.example.data.local.XpTransactionEntity
import com.example.data.repository.MindfulRepository
import com.example.domain.model.AccentPalette
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.domain.model.CelebrationFrequency
import com.example.domain.model.LevelCalculator
import com.example.domain.model.LevelInfo
import com.example.domain.model.MotionIntensity
import com.example.domain.model.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val levelInfo: LevelInfo = LevelCalculator.fromXp(0),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val streakFreezeCount: Int = 0,
    val spendableXp: Int = 0,
    val isYesterdayFrozen: Boolean = false,
    val goalsMetCount: Int = 0,
    val totalFocusMinutes: Int = 0,
    val settings: UserSettings = UserSettings(),
    val hasUsagePermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val recentDailyUsage: List<DailyUsageEntity> = emptyList(),
    val recentXpTransactions: List<XpTransactionEntity> = emptyList(),
    val unlockedAchievements: List<AchievementEntity> = emptyList(),
    val totalAchievements: Int = 0
)

private data class ProfileStatsBundle(
    val settings: UserSettings,
    val totalXp: Int,
    val goalsMet: Int,
    val focusMinutes: Int
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: MindfulRepository
) : ViewModel() {

    private val coreBundle = combine(
        repository.settingsFlow,
        repository.totalXpFlow,
        repository.goalsMetCountFlow,
        repository.totalFocusMinutesFlow
    ) { settings, xp, goalsMet, focusMins ->
        ProfileStatsBundle(settings, xp, goalsMet, focusMins)
    }

    private val badgeBundle = combine(
        repository.recentXpTransactionsFlow,
        repository.achievementsFlow
    ) { recentXp, achievements ->
        recentXp to achievements
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        coreBundle,
        repository.hasUsagePermission,
        repository.isAccessibilityEnabled,
        repository.recentDailyUsageFlow,
        badgeBundle
    ) { bundle, hasPerm, isAccessibilityOn, recentDaily, badges ->
        val yesterdayIso = java.time.LocalDate.now().minusDays(1).toString()
        ProfileUiState(
            levelInfo = LevelCalculator.fromXp(bundle.totalXp),
            currentStreak = bundle.settings.currentStreak,
            longestStreak = bundle.settings.longestStreak,
            streakFreezeCount = bundle.settings.streakFreezeCount,
            spendableXp = (bundle.totalXp - bundle.settings.streakFreezeSpentXp).coerceAtLeast(0),
            isYesterdayFrozen = bundle.settings.lastFrozenDateIso == yesterdayIso,
            goalsMetCount = bundle.goalsMet,
            totalFocusMinutes = bundle.focusMinutes,
            settings = bundle.settings,
            hasUsagePermission = hasPerm,
            isAccessibilityEnabled = isAccessibilityOn,
            recentDailyUsage = recentDaily.take(14),
            recentXpTransactions = badges.first,
            unlockedAchievements = badges.second.filter { it.unlocked },
            totalAchievements = badges.second.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    private val _manageableApps = MutableStateFlow<List<AppUsageItem>>(emptyList())
    val manageableApps: StateFlow<List<AppUsageItem>> = _manageableApps.asStateFlow()

    init {
        viewModelScope.launch {
            repository.lastSyncedAtMillis.collect { syncedAt ->
                if (syncedAt > 0L && _manageableApps.value.isNotEmpty()) {
                    _manageableApps.value = repository.getAllManageableApps()
                }
            }
        }
    }

    fun loadManageableApps() {
        viewModelScope.launch {
            _manageableApps.value = repository.getAllManageableApps()
        }
    }

    fun updateAppLimitAndCategory(app: AppUsageItem, category: AppCategory, dailyLimitMinutes: Int?) {
        viewModelScope.launch {
            repository.updateAppCategoryAndLimit(app.packageName, app.appName, category, dailyLimitMinutes)
            _manageableApps.value = repository.getAllManageableApps()
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { repository.setThemePreference(theme) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { repository.setAccentPalette(palette) }
    }

    fun updateGoals(dailyMinutes: Int, socialMinutes: Int, adaptive: Boolean) {
        viewModelScope.launch {
            repository.updateGoals(dailyMinutes, socialMinutes, adaptive)
        }
    }

    fun setSocialLimitMinutes(minutes: Int) {
        viewModelScope.launch { repository.setSocialLimitMinutes(minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setMotionIntensity(intensity: MotionIntensity) {
        viewModelScope.launch { repository.setMotionIntensity(intensity) }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEffectsEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticFeedbackEnabled(enabled) }
    }

    fun setCelebrationFrequency(frequency: CelebrationFrequency) {
        viewModelScope.launch { repository.setCelebrationFrequency(frequency) }
    }

    fun setReminderHour(hour: Int) {
        viewModelScope.launch { repository.setReminderHour(hour) }
    }

    fun setHardBlockingEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHardBlockingEnabled(enabled) }
    }

    fun setBlockDistractingDuringFocus(enabled: Boolean) {
        viewModelScope.launch { repository.setBlockDistractingDuringFocus(enabled) }
    }

    fun setStrictBlockMode(enabled: Boolean) {
        viewModelScope.launch { repository.setStrictBlockMode(enabled) }
    }

    fun createUsageAccessIntent(): Intent = repository.createUsageAccessIntent()

    fun redeemStreakFreeze() {
        viewModelScope.launch { repository.redeemStreakFreezeWithXp() }
    }

    fun resetAllData() {
        viewModelScope.launch { repository.resetAllLocalData() }
    }
}
