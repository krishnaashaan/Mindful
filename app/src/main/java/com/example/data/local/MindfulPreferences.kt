package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentPalette
import com.example.domain.model.ThemePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.mindfulDataStore: DataStore<Preferences> by preferencesDataStore(name = "mindful_prefs")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val accentPalette: AccentPalette = AccentPalette.TWILIGHT_LAVENDER,
    val dailyGoalMinutes: Int = 240, // 4 hours default
    val adaptiveGoalsEnabled: Boolean = false,
    val lastAdaptiveGoalUpdateDateIso: String = "",
    val socialLimitMinutes: Int = 60, // 1 hour default
    val notificationsEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStreakDateIso: String = "",
    val streakFreezeCount: Int = 0,
    val streakFreezeSpentXp: Int = 0,
    val lastFreezeMilestoneStreak: Int = 0,
    val lastFrozenDateIso: String = "",
    val lastSettledGoalsDateIso: String = "",
    val lastSundayRecapNotifiedIso: String = "",
    val customFocusMinutes: Int = 20,
    val lastCheckInDateIso: String = "",
    val lastLimitAlertsDateIso: String = "",
    val notifiedLimitPackagesCsv: String = "",
    val activeFocusEndMillis: Long = 0L,
    val activeFocusTotalSeconds: Int = 0,
    val activeFocusSessionType: String = "",
    val hardBlockingEnabled: Boolean = false,
    val blockDistractingDuringFocus: Boolean = true,
    val strictBlockMode: Boolean = false,
    val accessibilityDisclosureAccepted: Boolean = false
)

@Singleton
class MindfulPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val ADAPTIVE_GOALS_ENABLED = booleanPreferencesKey("adaptive_goals_enabled")
        val LAST_ADAPTIVE_GOAL_UPDATE_DATE_ISO = stringPreferencesKey("last_adaptive_goal_update_date_iso")
        val SOCIAL_LIMIT_MINUTES = intPreferencesKey("social_limit_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val LONGEST_STREAK = intPreferencesKey("longest_streak")
        val LAST_STREAK_DATE_ISO = stringPreferencesKey("last_streak_date_iso")
        val STREAK_FREEZE_COUNT = intPreferencesKey("streak_freeze_count")
        val STREAK_FREEZE_SPENT_XP = intPreferencesKey("streak_freeze_spent_xp")
        val LAST_FREEZE_MILESTONE_STREAK = intPreferencesKey("last_freeze_milestone_streak")
        val LAST_FROZEN_DATE_ISO = stringPreferencesKey("last_frozen_date_iso")
        val LAST_SETTLED_GOALS_DATE_ISO = stringPreferencesKey("last_settled_goals_date_iso")
        val LAST_SUNDAY_RECAP_NOTIFIED_ISO = stringPreferencesKey("last_sunday_recap_notified_iso")
        val CUSTOM_FOCUS_MINUTES = intPreferencesKey("custom_focus_minutes")
        val LAST_CHECK_IN_DATE_ISO = stringPreferencesKey("last_check_in_date_iso")
        val LAST_LIMIT_ALERTS_DATE_ISO = stringPreferencesKey("last_limit_alerts_date_iso")
        val NOTIFIED_LIMIT_PACKAGES_CSV = stringPreferencesKey("notified_limit_packages_csv")
        val ACTIVE_FOCUS_END_MILLIS = longPreferencesKey("active_focus_end_millis")
        val ACTIVE_FOCUS_TOTAL_SECONDS = intPreferencesKey("active_focus_total_seconds")
        val ACTIVE_FOCUS_SESSION_TYPE = stringPreferencesKey("active_focus_session_type")
        val HARD_BLOCKING_ENABLED = booleanPreferencesKey("hard_blocking_enabled")
        val BLOCK_DISTRACTING_DURING_FOCUS = booleanPreferencesKey("block_distracting_during_focus")
        val STRICT_BLOCK_MODE = booleanPreferencesKey("strict_block_mode")
        val ACCESSIBILITY_DISCLOSURE_ACCEPTED = booleanPreferencesKey("accessibility_disclosure_accepted")
    }

    val settingsFlow: Flow<UserSettings> = context.mindfulDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = runCatching {
                ThemePreference.valueOf(prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.DARK.name)
            }.getOrDefault(ThemePreference.DARK),
            accentPalette = runCatching {
                AccentPalette.valueOf(
                    prefs[Keys.ACCENT_PALETTE] ?: AccentPalette.TWILIGHT_LAVENDER.name
                )
            }.getOrDefault(AccentPalette.TWILIGHT_LAVENDER),
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 240,
            adaptiveGoalsEnabled = prefs[Keys.ADAPTIVE_GOALS_ENABLED] ?: false,
            lastAdaptiveGoalUpdateDateIso = prefs[Keys.LAST_ADAPTIVE_GOAL_UPDATE_DATE_ISO] ?: "",
            socialLimitMinutes = prefs[Keys.SOCIAL_LIMIT_MINUTES] ?: 60,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
            longestStreak = prefs[Keys.LONGEST_STREAK] ?: 0,
            lastStreakDateIso = prefs[Keys.LAST_STREAK_DATE_ISO] ?: "",
            streakFreezeCount = prefs[Keys.STREAK_FREEZE_COUNT] ?: 0,
            streakFreezeSpentXp = prefs[Keys.STREAK_FREEZE_SPENT_XP] ?: 0,
            lastFreezeMilestoneStreak = prefs[Keys.LAST_FREEZE_MILESTONE_STREAK] ?: 0,
            lastFrozenDateIso = prefs[Keys.LAST_FROZEN_DATE_ISO] ?: "",
            lastSettledGoalsDateIso = prefs[Keys.LAST_SETTLED_GOALS_DATE_ISO] ?: "",
            lastSundayRecapNotifiedIso = prefs[Keys.LAST_SUNDAY_RECAP_NOTIFIED_ISO] ?: "",
            customFocusMinutes = prefs[Keys.CUSTOM_FOCUS_MINUTES] ?: 20,
            lastCheckInDateIso = prefs[Keys.LAST_CHECK_IN_DATE_ISO] ?: "",
            lastLimitAlertsDateIso = prefs[Keys.LAST_LIMIT_ALERTS_DATE_ISO] ?: "",
            notifiedLimitPackagesCsv = prefs[Keys.NOTIFIED_LIMIT_PACKAGES_CSV] ?: "",
            activeFocusEndMillis = prefs[Keys.ACTIVE_FOCUS_END_MILLIS] ?: 0L,
            activeFocusTotalSeconds = prefs[Keys.ACTIVE_FOCUS_TOTAL_SECONDS] ?: 0,
            activeFocusSessionType = prefs[Keys.ACTIVE_FOCUS_SESSION_TYPE] ?: "",
            hardBlockingEnabled = prefs[Keys.HARD_BLOCKING_ENABLED] ?: false,
            blockDistractingDuringFocus = prefs[Keys.BLOCK_DISTRACTING_DURING_FOCUS] ?: true,
            strictBlockMode = prefs[Keys.STRICT_BLOCK_MODE] ?: false,
            accessibilityDisclosureAccepted = prefs[Keys.ACCESSIBILITY_DISCLOSURE_ACCEPTED] ?: false
        )
    }

    suspend fun getSettingsSync(): UserSettings = settingsFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.mindfulDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.mindfulDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.mindfulDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.mindfulDataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(30, 720) }
    }

    suspend fun setAdaptiveGoalsEnabled(enabled: Boolean) {
        context.mindfulDataStore.edit { it[Keys.ADAPTIVE_GOALS_ENABLED] = enabled }
    }

    suspend fun markAdaptiveGoalUpdated(dateIso: String) {
        context.mindfulDataStore.edit { it[Keys.LAST_ADAPTIVE_GOAL_UPDATE_DATE_ISO] = dateIso }
    }

    suspend fun setSocialLimitMinutes(minutes: Int) {
        context.mindfulDataStore.edit { it[Keys.SOCIAL_LIMIT_MINUTES] = minutes.coerceIn(15, 360) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.mindfulDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setReminderHour(hour: Int) {
        context.mindfulDataStore.edit { it[Keys.REMINDER_HOUR] = hour.coerceIn(7, 22) }
    }

    suspend fun setCustomFocusMinutes(minutes: Int) {
        context.mindfulDataStore.edit { it[Keys.CUSTOM_FOCUS_MINUTES] = minutes.coerceIn(5, 120) }
    }

    suspend fun setHardBlockingEnabled(enabled: Boolean) {
        context.mindfulDataStore.edit { it[Keys.HARD_BLOCKING_ENABLED] = enabled }
    }

    suspend fun setBlockDistractingDuringFocus(enabled: Boolean) {
        context.mindfulDataStore.edit { it[Keys.BLOCK_DISTRACTING_DURING_FOCUS] = enabled }
    }

    suspend fun setStrictBlockMode(enabled: Boolean) {
        context.mindfulDataStore.edit { it[Keys.STRICT_BLOCK_MODE] = enabled }
    }

    suspend fun setAccessibilityDisclosureAccepted(accepted: Boolean) {
        context.mindfulDataStore.edit { it[Keys.ACCESSIBILITY_DISCLOSURE_ACCEPTED] = accepted }
    }

    suspend fun markCheckInNotified(dateIso: String) {
        context.mindfulDataStore.edit { it[Keys.LAST_CHECK_IN_DATE_ISO] = dateIso }
    }

    suspend fun markSundayRecapNotified(dateIso: String) {
        context.mindfulDataStore.edit { it[Keys.LAST_SUNDAY_RECAP_NOTIFIED_ISO] = dateIso }
    }

    suspend fun markDailyGoalsSettled(dateIso: String) {
        context.mindfulDataStore.edit { it[Keys.LAST_SETTLED_GOALS_DATE_ISO] = dateIso }
    }

    suspend fun markLimitPackagesNotified(dateIso: String, packages: Set<String>) {
        context.mindfulDataStore.edit {
            it[Keys.LAST_LIMIT_ALERTS_DATE_ISO] = dateIso
            it[Keys.NOTIFIED_LIMIT_PACKAGES_CSV] = packages.joinToString(",")
        }
    }

    suspend fun saveActiveFocusSession(endMillis: Long, totalSeconds: Int, sessionTypeName: String) {
        context.mindfulDataStore.edit {
            it[Keys.ACTIVE_FOCUS_END_MILLIS] = endMillis
            it[Keys.ACTIVE_FOCUS_TOTAL_SECONDS] = totalSeconds
            it[Keys.ACTIVE_FOCUS_SESSION_TYPE] = sessionTypeName
        }
    }

    suspend fun clearActiveFocusSession() {
        context.mindfulDataStore.edit {
            it[Keys.ACTIVE_FOCUS_END_MILLIS] = 0L
            it[Keys.ACTIVE_FOCUS_TOTAL_SECONDS] = 0
            it[Keys.ACTIVE_FOCUS_SESSION_TYPE] = ""
        }
    }

    suspend fun updateStreak(
        currentStreak: Int,
        longestStreak: Int,
        lastDateIso: String,
        streakFreezeCount: Int? = null,
        lastFrozenDateIso: String? = null,
        lastFreezeMilestoneStreak: Int? = null
    ) {
        context.mindfulDataStore.edit {
            it[Keys.CURRENT_STREAK] = currentStreak
            it[Keys.LONGEST_STREAK] = maxOf(longestStreak, currentStreak)
            it[Keys.LAST_STREAK_DATE_ISO] = lastDateIso
            if (streakFreezeCount != null) it[Keys.STREAK_FREEZE_COUNT] = streakFreezeCount.coerceIn(0, 3)
            if (lastFrozenDateIso != null) it[Keys.LAST_FROZEN_DATE_ISO] = lastFrozenDateIso
            if (lastFreezeMilestoneStreak != null) it[Keys.LAST_FREEZE_MILESTONE_STREAK] = lastFreezeMilestoneStreak
        }
    }

    suspend fun redeemStreakFreezeWithXp(xpCost: Int, maxFreezes: Int) {
        context.mindfulDataStore.edit {
            val currentCount = it[Keys.STREAK_FREEZE_COUNT] ?: 0
            if (currentCount < maxFreezes) {
                it[Keys.STREAK_FREEZE_COUNT] = (currentCount + 1).coerceAtMost(maxFreezes)
                it[Keys.STREAK_FREEZE_SPENT_XP] = (it[Keys.STREAK_FREEZE_SPENT_XP] ?: 0) + xpCost
            }
        }
    }

    suspend fun resetUserProgress() {
        context.mindfulDataStore.edit {
            it[Keys.CURRENT_STREAK] = 0
            it[Keys.LONGEST_STREAK] = 0
            it[Keys.LAST_STREAK_DATE_ISO] = ""
            it[Keys.STREAK_FREEZE_COUNT] = 0
            it[Keys.STREAK_FREEZE_SPENT_XP] = 0
            it[Keys.LAST_FREEZE_MILESTONE_STREAK] = 0
            it[Keys.LAST_FROZEN_DATE_ISO] = ""
            it[Keys.LAST_SETTLED_GOALS_DATE_ISO] = ""
            it[Keys.LAST_SUNDAY_RECAP_NOTIFIED_ISO] = ""
            it[Keys.DAILY_GOAL_MINUTES] = 240
            it[Keys.SOCIAL_LIMIT_MINUTES] = 60
            it[Keys.LAST_CHECK_IN_DATE_ISO] = ""
            it[Keys.LAST_LIMIT_ALERTS_DATE_ISO] = ""
            it[Keys.NOTIFIED_LIMIT_PACKAGES_CSV] = ""
            it[Keys.ACTIVE_FOCUS_END_MILLIS] = 0L
            it[Keys.ACTIVE_FOCUS_TOTAL_SECONDS] = 0
            it[Keys.ACTIVE_FOCUS_SESSION_TYPE] = ""
            it[Keys.HARD_BLOCKING_ENABLED] = false
            it[Keys.STRICT_BLOCK_MODE] = false
        }
    }
}
