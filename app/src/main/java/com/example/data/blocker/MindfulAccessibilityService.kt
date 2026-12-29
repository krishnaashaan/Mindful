package com.example.data.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.local.AppCategoryOverrideEntity
import com.example.data.local.MindfulDao
import com.example.data.local.MindfulPreferences
import com.example.data.local.UserSettings
import com.example.data.usage.UsageStatsDataSource
import com.example.domain.model.AppCategory
import com.example.domain.model.UsagePeriodSnapshot
import com.example.ui.blocker.AppBlockedActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Privacy-first AccessibilityService used strictly to detect foreground app package switches
 * and enforce user-configured daily hard app limits or active Focus session blocks.
 *
 * Notice: `canRetrieveWindowContent` is `false` — Mindful never reads screen text,
 * keystrokes, messages, or personal content.
 */
@AndroidEntryPoint
class MindfulAccessibilityService : AccessibilityService() {

    @Inject lateinit var preferences: MindfulPreferences
    @Inject lateinit var dao: MindfulDao
    @Inject lateinit var usageStatsDataSource: UsageStatsDataSource
    @Inject lateinit var blockerHelper: AccessibilityBlockerHelper

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var popupOverlay: AppLimitPopupOverlay

    @Volatile
    private var latestSettings: UserSettings = UserSettings()

    @Volatile
    private var latestOverrides: Map<String, AppCategoryOverrideEntity> = emptyMap()

    @Volatile
    private var cachedTodaySnapshot: UsagePeriodSnapshot? = null

    @Volatile
    private var cachedSnapshotAtMillis: Long = 0L

    @Volatile
    private var cachedLauncherPackages: Set<String> = emptySet()

    @Volatile
    private var currentForegroundPkg: String? = null

    @Volatile
    private var foregroundEnteredAtMillis: Long = 0L

    @Volatile
    private var foregroundBaseUsedMillis: Long = 0L

    private var watchdogJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        popupOverlay = AppLimitPopupOverlay(this)
        cachedLauncherPackages = usageStatsDataSource.getLauncherPackages()

        serviceScope.launch {
            preferences.settingsFlow.collectLatest { settings ->
                latestSettings = settings
            }
        }
        serviceScope.launch {
            dao.observeAppOverrides().collectLatest { list ->
                latestOverrides = list.associateBy { it.packageName }
                // Invalidate usage cache when user edits limits so enforcement reacts immediately
                cachedSnapshotAtMillis = 0L
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        val settings = latestSettings
        val now = System.currentTimeMillis()
        val customGoalActive = settings.activeCustomGoalEndMillis > now &&
            pkg in settings.activeCustomGoalPackagesCsv.split(',').filter(String::isNotBlank)
        if (!settings.hardBlockingEnabled && !customGoalActive) {
            stopWatchdog()
            return
        }

        // Fast-path guard: never block Mindful itself or critical system/launcher/IME packages
        if (AppBlockPolicyEngine.isProtectedSystemPackage(
                packageName = pkg,
                ownPackageName = packageName,
                launcherPackages = cachedLauncherPackages
            )
        ) {
            // User returned to Home, Mindful, or Settings — stop active foreground watchdog
            if (pkg in cachedLauncherPackages || pkg == packageName) {
                currentForegroundPkg = pkg
                stopWatchdog()
            }
            return
        }

        val todayIso = LocalDate.now().toString()
        val override = latestOverrides[pkg]
        val dailyLimit = override?.dailyLimitMinutes

        // Instant zero-latency path: if this package already hit its daily hard limit today,
        // kick it out immediately and display the "App Limit Reached" popup!
        if (settings.hardBlockingEnabled && dailyLimit != null && dailyLimit > 0 &&
            blockerHelper.isLockedForToday(pkg, dailyLimit, todayIso)
        ) {
            val appLabel = override.appName.takeIf { it.isNotBlank() }
                ?: usageStatsDataSource.resolveAppLabel(pkg)
            enforceBlock(
                decision = BlockDecision(
                    shouldBlock = true,
                    reason = BlockReason.DAILY_LIMIT_REACHED,
                    packageName = pkg,
                    appName = appLabel,
                    usedMinutes = maxOf(getCachedUsedMinutes(pkg), dailyLimit),
                    limitMinutes = dailyLimit
                ),
                settings = settings,
                nowMillis = now,
                todayIso = todayIso
            )
            return
        }

        if (currentForegroundPkg != pkg) {
            currentForegroundPkg = pkg
            foregroundEnteredAtMillis = now
            foregroundBaseUsedMillis = 0L
        }

        serviceScope.launch {
            evaluateAndEnforce(pkg, now, isFromWatchdog = false)
        }
    }

    private suspend fun evaluateAndEnforce(pkg: String, nowMillis: Long, isFromWatchdog: Boolean) {
        val settings = latestSettings
        val customGoalActive = settings.activeCustomGoalEndMillis > nowMillis &&
            pkg in settings.activeCustomGoalPackagesCsv.split(',').filter(String::isNotBlank)
        if (!settings.hardBlockingEnabled && !customGoalActive) {
            stopWatchdog()
            return
        }

        val override = latestOverrides[pkg]
        val appCategory = override?.category?.let {
            runCatching { AppCategory.valueOf(it) }.getOrNull()
        } ?: usageStatsDataSource.inferCategory(pkg)

        val dailyLimit = override?.dailyLimitMinutes
        val focusActive = settings.blockDistractingDuringFocus && settings.activeFocusEndMillis > nowMillis
        val needsUsageCheck = settings.hardBlockingEnabled && dailyLimit != null && dailyLimit > 0

        if (!needsUsageCheck &&
            !(focusActive && appCategory == AppCategory.DISTRACTING) &&
            !customGoalActive
        ) {
            stopWatchdog()
            return
        }

        val todayIso = LocalDate.now().toString()
        val isLockedToday = settings.hardBlockingEnabled &&
            blockerHelper.isLockedForToday(pkg, dailyLimit, todayIso)

        val usedTodayMinutes = if (needsUsageCheck) {
            val snapshotUsedMillis = getTodayUsedMillis(pkg, nowMillis, forceRefresh = !isFromWatchdog)
            if (!isFromWatchdog || snapshotUsedMillis > foregroundBaseUsedMillis) {
                foregroundBaseUsedMillis = snapshotUsedMillis
                if (!isFromWatchdog) foregroundEnteredAtMillis = nowMillis
            }
            val liveElapsedMillis = if (currentForegroundPkg == pkg && foregroundEnteredAtMillis > 0L) {
                (nowMillis - foregroundEnteredAtMillis).coerceAtLeast(0L)
            } else 0L
            val effectiveMillis = maxOf(snapshotUsedMillis, foregroundBaseUsedMillis + liveElapsedMillis)
            (effectiveMillis / 60_000L).toInt()
        } else {
            0
        }

        val appLabel = override?.appName?.takeIf { it.isNotBlank() }
            ?: usageStatsDataSource.resolveAppLabel(pkg)

        val decision = AppBlockPolicyEngine.evaluate(
            packageName = pkg,
            appName = appLabel,
            ownPackageName = packageName,
            hardBlockingEnabled = settings.hardBlockingEnabled,
            blockDistractingDuringFocus = settings.blockDistractingDuringFocus,
            strictBlockMode = settings.strictBlockMode,
            activeFocusEndMillis = settings.activeFocusEndMillis,
            nowMillis = nowMillis,
            appCategory = appCategory,
            dailyLimitMinutes = dailyLimit,
            usedTodayMinutes = usedTodayMinutes,
            snoozeUntilMillis = blockerHelper.getSnoozeExpiration(pkg),
            activeCustomGoalPackages = settings.activeCustomGoalPackagesCsv
                .split(',').filter(String::isNotBlank).toSet(),
            activeCustomGoalEndMillis = settings.activeCustomGoalEndMillis,
            isLockedForToday = isLockedToday,
            launcherPackages = cachedLauncherPackages
        )

        if (decision.shouldBlock) {
            enforceBlock(decision, settings, nowMillis, todayIso)
        } else if (needsUsageCheck ||
            (focusActive && appCategory == AppCategory.DISTRACTING) ||
            customGoalActive
        ) {
            // App is allowed for now, so monitor continuously while it stays in the foreground
            ensureWatchdogRunning(pkg)
        }
    }

    private fun enforceBlock(
        decision: BlockDecision,
        settings: UserSettings,
        nowMillis: Long,
        todayIso: String
    ) {
        stopWatchdog()
        currentForegroundPkg = null

        // Persist the daily lock immediately so the app cannot be opened again today
        if (decision.reason == BlockReason.DAILY_LIMIT_REACHED && decision.limitMinutes != null) {
            blockerHelper.lockPackageForToday(decision.packageName, decision.limitMinutes, todayIso)
        }

        // Always push the blocked app out of the foreground back to Home immediately
        performGlobalAction(GLOBAL_ACTION_HOME)

        // Avoid stacked popups if already showing for this exact package or within 250ms burst
        if (popupOverlay.isShowingFor(decision.packageName) ||
            blockerHelper.shouldDebouncePopupBurst(decision.packageName, nowMillis)
        ) {
            return
        }
        blockerHelper.markBlockedLaunched(decision.packageName, nowMillis)

        // Primary: Instant TYPE_ACCESSIBILITY_OVERLAY "App Limit Reached" popup (immune to BAL blocks)
        val overlayShown = popupOverlay.show(
            packageName = decision.packageName,
            appName = decision.appName,
            reason = decision.reason ?: BlockReason.DAILY_LIMIT_REACHED,
            usedMinutes = decision.usedMinutes,
            limitMinutes = decision.limitMinutes,
            focusRemainingMinutes = decision.focusRemainingMinutes,
            themePreference = settings.themePreference,
            accentPalette = settings.accentPalette,
            onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) },
            onOpenMindful = {
                val mainIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                runCatching { startActivity(mainIntent) }
            }
        )

        // Fallback: Full-screen AppBlockedActivity if WindowManager overlay is unavailable
        if (!overlayShown) {
            val shieldIntent = AppBlockedActivity.createIntent(
                context = this,
                packageName = decision.packageName,
                appName = decision.appName,
                reason = decision.reason ?: BlockReason.DAILY_LIMIT_REACHED,
                usedMinutes = decision.usedMinutes,
                limitMinutes = decision.limitMinutes,
                focusRemainingMinutes = decision.focusRemainingMinutes,
                strictMode = settings.strictBlockMode
            )
            runCatching { startActivity(shieldIntent) }
        }
    }

    private fun ensureWatchdogRunning(monitoredPkg: String) {
        if (watchdogJob?.isActive == true) return
        watchdogJob = serviceScope.launch {
            while (isActive && currentForegroundPkg == monitoredPkg) {
                delay(WATCHDOG_INTERVAL_MILLIS)
                if (currentForegroundPkg != monitoredPkg) break
                evaluateAndEnforce(monitoredPkg, System.currentTimeMillis(), isFromWatchdog = true)
            }
        }
    }

    private fun stopWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = null
    }

    private fun getCachedUsedMinutes(pkg: String): Int {
        return cachedTodaySnapshot?.apps?.firstOrNull { it.packageName == pkg }?.totalMinutes ?: 0
    }

    private fun getTodayUsedMillis(pkg: String, nowMillis: Long, forceRefresh: Boolean): Long {
        if (!usageStatsDataSource.hasUsageStatsPermission()) return 0L
        val currentCache = cachedTodaySnapshot
        val cacheFresh = !forceRefresh && currentCache != null && (nowMillis - cachedSnapshotAtMillis) < USAGE_CACHE_TTL_MILLIS
        val snapshot = if (cacheFresh) {
            currentCache!!
        } else {
            val refreshed = usageStatsDataSource.queryDaySnapshot(LocalDate.now(), latestOverrides)
            cachedTodaySnapshot = refreshed
            cachedSnapshotAtMillis = nowMillis
            refreshed
        }
        return snapshot.apps.firstOrNull { it.packageName == pkg }?.totalTimeMillis ?: 0L
    }

    override fun onInterrupt() {
        stopWatchdog()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopWatchdog()
        if (::popupOverlay.isInitialized) {
            popupOverlay.dismiss()
        }
        serviceScope.cancel()
    }

    companion object {
        private const val USAGE_CACHE_TTL_MILLIS = 5_000L
        private const val WATCHDOG_INTERVAL_MILLIS = 3_000L
    }
}
