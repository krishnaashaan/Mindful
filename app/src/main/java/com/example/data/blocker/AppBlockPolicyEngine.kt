package com.example.data.blocker

import com.example.domain.model.AppCategory

enum class BlockReason {
    DAILY_LIMIT_REACHED,
    FOCUS_SESSION_ACTIVE,
    CUSTOM_GOAL_ACTIVE
}

data class BlockDecision(
    val shouldBlock: Boolean,
    val reason: BlockReason? = null,
    val packageName: String = "",
    val appName: String = "",
    val usedMinutes: Int = 0,
    val limitMinutes: Int? = null,
    val focusRemainingMinutes: Int = 0
)

/**
 * Pure, deterministic, side-effect-free decision engine for hard app blocking.
 *
 * Safety invariants:
 * - Never blocks Mindful itself, system UI, settings, dialers/emergency, installers,
 *   launchers, or input methods so the user can never be locked out of their device.
 * - Respects temporary snoozes unless strict mode is enabled.
 */
object AppBlockPolicyEngine {

    private val ALWAYS_SAFE_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.android.incallui",
        "com.samsung.android.incallui",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.vending"
    )

    fun isProtectedSystemPackage(
        packageName: String,
        ownPackageName: String,
        launcherPackages: Set<String> = emptySet(),
        imePackages: Set<String> = emptySet()
    ): Boolean {
        if (packageName.isBlank()) return true
        if (packageName == ownPackageName) return true
        if (packageName in ALWAYS_SAFE_PACKAGES) return true
        if (packageName in launcherPackages) return true
        if (packageName in imePackages) return true
        val lower = packageName.lowercase()
        return lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("launcher") ||
            lower.contains("systemui") ||
            lower.contains("emergency") ||
            lower.contains("dialer") ||
            lower.contains("telecom") ||
            lower.contains("permissioncontroller")
    }

    fun evaluate(
        packageName: String,
        appName: String,
        ownPackageName: String,
        hardBlockingEnabled: Boolean,
        blockDistractingDuringFocus: Boolean,
        strictBlockMode: Boolean,
        activeFocusEndMillis: Long,
        nowMillis: Long,
        appCategory: AppCategory,
        dailyLimitMinutes: Int?,
        usedTodayMinutes: Int,
        snoozeUntilMillis: Long?,
        activeCustomGoalPackages: Set<String> = emptySet(),
        activeCustomGoalEndMillis: Long = 0L,
        isLockedForToday: Boolean = false,
        launcherPackages: Set<String> = emptySet(),
        imePackages: Set<String> = emptySet()
    ): BlockDecision {
        if (isProtectedSystemPackage(packageName, ownPackageName, launcherPackages, imePackages)) {
            return BlockDecision(shouldBlock = false, packageName = packageName, appName = appName)
        }

        if (hardBlockingEnabled && dailyLimitMinutes != null && dailyLimitMinutes > 0 &&
            (isLockedForToday || usedTodayMinutes >= dailyLimitMinutes)
        ) {
            return BlockDecision(
                shouldBlock = true,
                reason = BlockReason.DAILY_LIMIT_REACHED,
                packageName = packageName,
                appName = appName,
                usedMinutes = maxOf(usedTodayMinutes, dailyLimitMinutes),
                limitMinutes = dailyLimitMinutes
            )
        }

        if (packageName in activeCustomGoalPackages && activeCustomGoalEndMillis > nowMillis) {
            val remaining = (((activeCustomGoalEndMillis - nowMillis) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            return BlockDecision(
                shouldBlock = true,
                reason = BlockReason.CUSTOM_GOAL_ACTIVE,
                packageName = packageName,
                appName = appName,
                usedMinutes = usedTodayMinutes,
                limitMinutes = dailyLimitMinutes,
                focusRemainingMinutes = remaining
            )
        }

        if (!hardBlockingEnabled) {
            return BlockDecision(shouldBlock = false, packageName = packageName, appName = appName)
        }

        // Focus-session pause can respect a temporary snooze only when strict mode is off
        val hasActiveFocusSnooze = !strictBlockMode && snoozeUntilMillis != null && snoozeUntilMillis > nowMillis

        // Rule 2: Active focus session blocks distracting apps
        if (!hasActiveFocusSnooze &&
            blockDistractingDuringFocus &&
            activeFocusEndMillis > nowMillis &&
            appCategory == AppCategory.DISTRACTING
        ) {
            val remainingMins = (((activeFocusEndMillis - nowMillis) + 59_999L) / 60_000L)
                .toInt()
                .coerceAtLeast(1)
            return BlockDecision(
                shouldBlock = true,
                reason = BlockReason.FOCUS_SESSION_ACTIVE,
                packageName = packageName,
                appName = appName,
                usedMinutes = usedTodayMinutes,
                limitMinutes = dailyLimitMinutes,
                focusRemainingMinutes = remainingMins
            )
        }

        return BlockDecision(shouldBlock = false, packageName = packageName, appName = appName)
    }
}
