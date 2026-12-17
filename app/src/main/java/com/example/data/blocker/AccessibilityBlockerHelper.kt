package com.example.data.blocker

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccessibilityBlockerHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val snoozeExpirations = ConcurrentHashMap<String, Long>()
    private val lastBlockedTimestamps = ConcurrentHashMap<String, Long>()
    private val lockPrefs by lazy {
        context.getSharedPreferences(PREFS_HARD_LOCKS, Context.MODE_PRIVATE)
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(context, MindfulAccessibilityService::class.java)
        val expectedFlattened = expectedComponent.flattenToString()
        val expectedShort = expectedComponent.flattenToShortString()

        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()

        if (enabledServices.isNotBlank()) {
            val enabledList = enabledServices.split(':')
            val matched = enabledList.any { entry ->
                entry.equals(expectedFlattened, ignoreCase = true) ||
                    entry.equals(expectedShort, ignoreCase = true) ||
                    ComponentName.unflattenFromString(entry) == expectedComponent
            }
            if (matched) return true
        }

        // Fallback via AccessibilityManager for devices where Settings.Secure is restricted
        return runCatching {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.any { info ->
                    val serviceInfo = info.resolveInfo?.serviceInfo
                    serviceInfo != null &&
                        serviceInfo.packageName == context.packageName &&
                        serviceInfo.name == MindfulAccessibilityService::class.java.name
                } == true
        }.getOrDefault(false)
    }

    fun createAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Persists a date-keyed hard lock for [packageName] once it reaches its daily limit today.
     * Ensures instant re-blocking even if UsageStats lags or the service restarts, and
     * automatically clears at midnight when the calendar date changes.
     */
    fun lockPackageForToday(
        packageName: String,
        limitMinutes: Int,
        todayIso: String = LocalDate.now().toString()
    ) {
        if (packageName.isBlank() || limitMinutes <= 0) return
        ensureDateCurrent(todayIso)
        lockPrefs.edit()
            .putString(KEY_LOCK_DATE, todayIso)
            .putInt(lockKey(packageName), limitMinutes)
            .apply()
    }

    /**
     * Returns true if [packageName] already hit its daily hard limit today and the user has
     * not increased or removed its limit above the locked threshold.
     */
    fun isLockedForToday(
        packageName: String,
        currentLimitMinutes: Int?,
        todayIso: String = LocalDate.now().toString()
    ): Boolean {
        if (packageName.isBlank() || currentLimitMinutes == null || currentLimitMinutes <= 0) return false
        ensureDateCurrent(todayIso)
        val lockedLimit = lockPrefs.getInt(lockKey(packageName), -1)
        if (lockedLimit <= 0) return false
        // Stay locked unless the user explicitly increased the daily limit above what was locked
        return currentLimitMinutes <= lockedLimit
    }

    /**
     * Synchronizes a package's daily lock when the user edits or removes its daily limit.
     */
    fun syncLockAfterLimitChange(
        packageName: String,
        newLimitMinutes: Int?,
        todayIso: String = LocalDate.now().toString()
    ) {
        if (packageName.isBlank()) return
        ensureDateCurrent(todayIso)
        if (newLimitMinutes == null || newLimitMinutes <= 0) {
            lockPrefs.edit().remove(lockKey(packageName)).apply()
            return
        }
        val lockedLimit = lockPrefs.getInt(lockKey(packageName), -1)
        if (lockedLimit > 0 && newLimitMinutes > lockedLimit) {
            // User raised the daily limit; unlock until the new higher limit is reached
            lockPrefs.edit().remove(lockKey(packageName)).apply()
        }
    }

    fun clearAllLocks() {
        lockPrefs.edit().clear().apply()
    }

    private fun ensureDateCurrent(todayIso: String) {
        val storedDate = lockPrefs.getString(KEY_LOCK_DATE, null)
        if (storedDate != null && storedDate != todayIso) {
            lockPrefs.edit().clear().putString(KEY_LOCK_DATE, todayIso).apply()
        }
    }

    private fun lockKey(packageName: String): String = "lock_$packageName"

    fun grantTemporarySnooze(packageName: String, durationMinutes: Int = DEFAULT_SNOOZE_MINUTES) {
        if (packageName.isBlank()) return
        val expiresAt = System.currentTimeMillis() + (durationMinutes.coerceIn(1, 30) * 60_000L)
        snoozeExpirations[packageName] = expiresAt
    }

    fun getSnoozeExpiration(packageName: String): Long? = snoozeExpirations[packageName]

    fun clearAllSnoozes() {
        snoozeExpirations.clear()
    }

    /**
     * Tiny burst guard (250ms) to avoid duplicate popup animations from simultaneous accessibility
     * events for the exact same launch, without ever letting the user slip back into a blocked app.
     */
    fun shouldDebouncePopupBurst(packageName: String, nowMillis: Long): Boolean {
        val last = lastBlockedTimestamps[packageName] ?: return false
        return (nowMillis - last) in 0L..POPUP_BURST_GUARD_MILLIS
    }

    fun markBlockedLaunched(packageName: String, nowMillis: Long) {
        lastBlockedTimestamps[packageName] = nowMillis
    }

    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 5
        private const val POPUP_BURST_GUARD_MILLIS = 250L
        private const val PREFS_HARD_LOCKS = "mindful_daily_hard_locks"
        private const val KEY_LOCK_DATE = "lock_date_iso"
    }
}
