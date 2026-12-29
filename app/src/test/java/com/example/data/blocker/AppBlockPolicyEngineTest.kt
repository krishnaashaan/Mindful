package com.example.data.blocker

import com.example.domain.model.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBlockPolicyEngineTest {

    @Test
    fun customGoalBlocksSelectedAppsOnlyUntilTimerEnds() {
        val selected = evaluate(
            "com.example.social",
            setOf("com.example.social"),
            activeEnd = 61_000L,
            now = 1_000L
        )
        val unselected = evaluate(
            "com.example.reader",
            setOf("com.example.social"),
            activeEnd = 61_000L,
            now = 1_000L
        )
        val expired = evaluate(
            "com.example.social",
            setOf("com.example.social"),
            activeEnd = 61_000L,
            now = 61_001L
        )

        assertTrue(selected.shouldBlock)
        assertEquals(BlockReason.CUSTOM_GOAL_ACTIVE, selected.reason)
        assertEquals(1, selected.focusRemainingMinutes)
        assertFalse(unselected.shouldBlock)
        assertFalse(expired.shouldBlock)
    }

    @Test
    fun customGoalCanBlockWhileGlobalAppLimitsAreDisabled() {
        val result = evaluate(
            "com.example.social",
            setOf("com.example.social"),
            activeEnd = 61_000L,
            now = 1_000L,
            hardBlockingEnabled = false
        )

        assertEquals(BlockReason.CUSTOM_GOAL_ACTIVE, result.reason)
    }

    @Test
    fun customGoalNeverBlocksProtectedSettingsPackage() {
        val result = evaluate(
            "com.android.settings",
            setOf("com.android.settings"),
            activeEnd = 61_000L,
            now = 1_000L
        )

        assertFalse(result.shouldBlock)
    }

    private fun evaluate(
        packageName: String,
        blockedPackages: Set<String>,
        activeEnd: Long,
        now: Long,
        hardBlockingEnabled: Boolean = true
    ) = AppBlockPolicyEngine.evaluate(
        packageName = packageName,
        appName = "Test app",
        ownPackageName = "com.example.mindful",
        hardBlockingEnabled = hardBlockingEnabled,
        blockDistractingDuringFocus = false,
        strictBlockMode = false,
        activeFocusEndMillis = 0L,
        nowMillis = now,
        appCategory = AppCategory.PRODUCTIVE,
        dailyLimitMinutes = null,
        usedTodayMinutes = 0,
        snoozeUntilMillis = null,
        activeCustomGoalPackages = blockedPackages,
        activeCustomGoalEndMillis = activeEnd
    )
}