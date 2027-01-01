package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.blocker.AccessibilityBlockerHelper
import com.example.data.blocker.AppBlockPolicyEngine
import com.example.data.blocker.BlockReason
import com.example.data.local.DailyUsageEntity
import com.example.data.usage.NormalizedEventType
import com.example.data.usage.RawUsageEvent
import com.example.data.usage.UsageSessionReconstructor
import com.example.data.usage.UsageStatsDataSource
import com.example.domain.model.AnalyticsCalculator
import com.example.domain.model.AdaptiveGoalCalculator
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.domain.model.ConsistencyCalculator
import com.example.domain.model.DetailedAppCategory
import com.example.domain.model.LevelCalculator
import com.example.domain.model.MindfulScoreCalculator
import com.example.domain.model.UsagePeriodSnapshot
import com.example.ui.viewmodel.FocusTimerState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class MindfulCoreUnitTests {

    @Test
    fun adaptiveGoalCalculator_requiresHistoryAndChangesGradually() {
        assertNull(AdaptiveGoalCalculator.nextGoalMinutes(240, listOf(180, 210)))
        assertEquals(225, AdaptiveGoalCalculator.nextGoalMinutes(240, listOf(180, 180, 180)))
        assertEquals(255, AdaptiveGoalCalculator.nextGoalMinutes(240, listOf(600, 600, 600)))
        assertEquals(60, AdaptiveGoalCalculator.nextGoalMinutes(75, listOf(30, 30, 30)))
    }

    @Test
    fun levelCalculator_progressionAndClamping() {
        val level1 = LevelCalculator.fromXp(0)
        assertEquals(1, level1.level)
        assertEquals("Digital Sprout", level1.title)
        assertEquals(0f, level1.progressFraction, 0.001f)

        val negativeClamped = LevelCalculator.fromXp(-250)
        assertEquals(1, negativeClamped.level)
        assertEquals(0, negativeClamped.totalXp)

        val level2 = LevelCalculator.fromXp(100)
        assertEquals(2, level2.level)
        assertEquals("Calm Observer", level2.title)

        val level8 = LevelCalculator.fromXp(1240)
        assertEquals(8, level8.level)
        assertEquals("Digital Explorer", level8.title)
        assertTrue(level8.progressFraction in 0f..1f)

        val maxCap = LevelCalculator.fromXp(1_000_000)
        assertEquals(50, maxCap.level)
    }

    @Test
    fun consistencyCalculator_usesTrackedDaysStableGoalsAndExcludesPlannedBreaks() {
        val today = LocalDate.of(2026, 6, 14)
        val rows = (1..14).map { day ->
            val date = LocalDate.of(2026, 6, day)
            DailyUsageEntity(
                dateIso = date.toString(),
                totalMinutes = if (day <= 7) 120 else 300,
                productiveMinutes = 0,
                distractingMinutes = 0,
                goalMinutes = 240,
                goalMet = day <= 7,
                lastSyncedAtMillis = 0L
            )
        } + DailyUsageEntity(
            dateIso = "2026-05-31",
            totalMinutes = 10,
            productiveMinutes = 0,
            distractingMinutes = 0,
            goalMinutes = 240,
            goalMet = true,
            lastSyncedAtMillis = 0L
        )

        val rating = ConsistencyCalculator.calculate(
            rows = rows,
            plannedBreakDates = setOf("2026-06-13"),
            today = today
        )

        assertEquals(13, rating.eligibleDays)
        assertEquals(7, rating.completedDays)
        assertEquals(6, rating.missedCommitments)
        assertEquals(54, rating.score)
        assertEquals(-100, rating.trendPercentagePoints)
    }

    @Test
    fun mindfulScoreCalculator_evaluatesAllStatesCorrectly() {
        val empty = MindfulScoreCalculator.calculate(
            totalMinutes = 0,
            goalMinutes = 240,
            productiveMinutes = 0,
            distractingMinutes = 0,
            lateNightMinutes = 0,
            focusMinutes = 0,
            hasUsageData = false
        )
        assertEquals(0, empty.first)
        assertEquals("Ready to track", empty.second)

        val serene = MindfulScoreCalculator.calculate(
            totalMinutes = 120,
            goalMinutes = 240,
            productiveMinutes = 60,
            distractingMinutes = 20,
            lateNightMinutes = 0,
            focusMinutes = 30,
            hasUsageData = true
        )
        assertTrue(serene.first >= 85)
        assertEquals("Serene Balance", serene.second)

        val highDistraction = MindfulScoreCalculator.calculate(
            totalMinutes = 420,
            goalMinutes = 180,
            productiveMinutes = 10,
            distractingMinutes = 340,
            lateNightMinutes = 90,
            focusMinutes = 0,
            hasUsageData = true
        )
        assertTrue(highDistraction.first < 50)
        assertEquals("Time to Unwind", highDistraction.second)
    }

    @Test
    fun attributeDurationAcrossHours_splitsCrossHourSessionsAndCapsAt60Minutes() {
        val hourly = LongArray(24)
        val zone = ZoneOffset.UTC
        // Start at 13:50 UTC for 40 minutes -> 10m in hour 13, 30m in hour 14
        val start = LocalDateTime.of(2026, 5, 10, 13, 50).toInstant(ZoneOffset.UTC).toEpochMilli()
        UsageStatsDataSource.attributeDurationAcrossHours(
            startMillis = start,
            durationMillis = 40 * 60_000L,
            zone = zone,
            hourlyMillis = hourly
        )
        assertEquals(10 * 60_000L, hourly[13])
        assertEquals(30 * 60_000L, hourly[14])

        // Adding another 50m to hour 14 must cap hour 14 at 60m (3_600_000L)
        val start2 = LocalDateTime.of(2026, 5, 10, 14, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        UsageStatsDataSource.attributeDurationAcrossHours(
            startMillis = start2,
            durationMillis = 50 * 60_000L,
            zone = zone,
            hourlyMillis = hourly
        )
        assertEquals(60 * 60_000L, hourly[14])
    }

    @Test
    fun focusTimerState_formatsTimeAndProgress() {
        val initial = FocusTimerState(totalSeconds = 1500, remainingSeconds = 1500)
        assertEquals("25:00", initial.formattedTime)
        assertEquals(0f, initial.progress, 0.001f)

        val halfway = initial.copy(remainingSeconds = 750)
        assertEquals("12:30", halfway.formattedTime)
        assertEquals(0.5f, halfway.progress, 0.001f)

        val clampedNegative = initial.copy(remainingSeconds = -5)
        assertEquals("00:00", clampedNegative.formattedTime)
    }

    @Test
    fun usagePeriodSnapshot_computesBucketsAndPeakHour() {
        val hourly = MutableList(24) { 0 }.apply {
            this[8] = 25   // morning
            this[14] = 45  // afternoon (peak)
            this[19] = 30  // evening
            this[23] = 15  // late night
        }
        val snap = UsagePeriodSnapshot(
            totalTimeMillis = 115 * 60_000L,
            productiveTimeMillis = 40 * 60_000L,
            distractingTimeMillis = 50 * 60_000L,
            apps = emptyList(),
            hourlyMinutes = hourly,
            totalAppLaunches = 10
        )
        assertEquals(25, snap.morningMinutes)
        assertEquals(45, snap.afternoonMinutes)
        assertEquals(30, snap.eveningMinutes)
        assertEquals(15, snap.lateNightMinutes)
        assertEquals(14, snap.peakHour)
        assertEquals(25 * 60_000L, snap.neutralTimeMillis)
        assertEquals(690, snap.averageSessionSeconds)

        val emptySnap = UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
        assertNull(emptySnap.peakHour)
    }

    @Test
    fun appUsageItem_averageSessionAndLimitStatusProperties() {
        val item = AppUsageItem(
            packageName = "com.example.reader",
            appName = "Reader",
            totalTimeMillis = 12 * 60_000L,
            launchCount = 4,
            firstTimeUsedMillis = 0L,
            lastTimeUsedMillis = 0L,
            category = AppCategory.PRODUCTIVE
        )
        assertEquals(12, item.totalMinutes)
        assertEquals(3 * 60_000L, item.averageSessionMillis)
        assertNull(item.usedFractionOfLimit)
        assertFalse(item.isOverLimit)
        assertFalse(item.isNearLimit)
        assertNull(item.remainingLimitMinutes)

        val zeroLaunches = item.copy(launchCount = 0)
        assertEquals(12 * 60_000L, zeroLaunches.averageSessionMillis)

        val nearLimit = item.copy(totalTimeMillis = 52 * 60_000L, dailyLimitMinutes = 60)
        assertTrue(nearLimit.isNearLimit)
        assertFalse(nearLimit.isOverLimit)
        assertEquals(8, nearLimit.remainingLimitMinutes)
        assertEquals(52f / 60f, nearLimit.usedFractionOfLimit ?: 0f, 0.001f)

        val overLimit = item.copy(totalTimeMillis = 75 * 60_000L, dailyLimitMinutes = 60)
        assertTrue(overLimit.isOverLimit)
        assertFalse(overLimit.isNearLimit)
        assertEquals(0, overLimit.remainingLimitMinutes)
        assertEquals(1f, overLimit.usedFractionOfLimit ?: 0f, 0.001f)
    }

    @Test
    fun usageSessionReconstructor_multiActivityWithinSamePackageStaysContinuous() {
        val zone = ZoneOffset.UTC
        val dayStart = LocalDate.of(2026, 6, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2026, 6, 2).atStartOfDay(zone).toInstant().toEpochMilli()
        val pkg = "com.google.android.youtube"

        val events = listOf(
            RawUsageEvent(dayStart + 10 * 60_000L, pkg, "HomeActivity", NormalizedEventType.ACTIVITY_RESUMED),
            // User opens PlayerActivity while HomeActivity pauses 500ms later
            RawUsageEvent(dayStart + 15 * 60_000L, pkg, "PlayerActivity", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 15 * 60_000L + 500L, pkg, "HomeActivity", NormalizedEventType.ACTIVITY_PAUSED),
            // User exits YouTube at +30m
            RawUsageEvent(dayStart + 30 * 60_000L, pkg, "PlayerActivity", NormalizedEventType.ACTIVITY_PAUSED)
        )

        val result = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = dayStart,
            windowEndMillis = dayEnd,
            nowMillis = dayEnd,
            zone = zone,
            launcherPackages = setOf("com.android.launcher3"),
            shouldIgnorePackage = { false }
        )

        assertEquals(20 * 60_000L, result.durationByPkg[pkg])
        assertEquals(1, result.launchesByPkg[pkg])
        assertEquals(20 * 60_000L, result.longestByPkg[pkg])
    }

    @Test
    fun usageSessionReconstructor_handlesOutOfOrderAndDuplicateEventsIdempotently() {
        val zone = ZoneOffset.UTC
        val dayStart = LocalDate.of(2026, 6, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2026, 6, 2).atStartOfDay(zone).toInstant().toEpochMilli()
        val pkg = "com.example.notes"

        val e1 = RawUsageEvent(dayStart + 60 * 60_000L, pkg, "Main", NormalizedEventType.ACTIVITY_RESUMED)
        val e2 = RawUsageEvent(dayStart + 75 * 60_000L, pkg, "Main", NormalizedEventType.ACTIVITY_PAUSED)
        // Out-of-order + exact duplicates
        val events = listOf(e2, e1, e2, e1)

        val first = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = dayStart,
            windowEndMillis = dayEnd,
            nowMillis = dayEnd,
            zone = zone,
            launcherPackages = emptySet(),
            shouldIgnorePackage = { false }
        )
        val second = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = dayStart,
            windowEndMillis = dayEnd,
            nowMillis = dayEnd,
            zone = zone,
            launcherPackages = emptySet(),
            shouldIgnorePackage = { false }
        )

        assertEquals(15 * 60_000L, first.durationByPkg[pkg])
        assertEquals(1, first.launchesByPkg[pkg])
        assertEquals(first.durationByPkg, second.durationByPkg)
        assertEquals(first.launchesByPkg, second.launchesByPkg)
        assertArrayEquals(first.hourlyMillis, second.hourlyMillis)
    }

    @Test
    fun usageSessionReconstructor_screenOffRebootLauncherAndImeHandling() {
        val zone = ZoneOffset.UTC
        val dayStart = LocalDate.of(2026, 6, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2026, 6, 2).atStartOfDay(zone).toInstant().toEpochMilli()
        val appA = "com.example.chat"
        val appB = "com.example.news"
        val ime = "com.google.android.inputmethod.latin"
        val overlay = "com.example.essentials"
        val launcher = "com.android.launcher3"

        val events = listOf(
            // Pickup + rapid duplicate KEYGUARD_HIDDEN within 1s -> counts as 1 pickup
            RawUsageEvent(dayStart + 5 * 60_000L, null, null, NormalizedEventType.SCREEN_INTERACTIVE),
            RawUsageEvent(dayStart + 5 * 60_000L + 1_000L, null, null, NormalizedEventType.KEYGUARD_HIDDEN),
            // IME and non-launchable overlay events must not become usage or close App A.
            RawUsageEvent(dayStart + 5 * 60_000L, appA, "ChatActivity", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 8 * 60_000L, ime, "LatinIME", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 11 * 60_000L, overlay, "FloatingPanel", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 15 * 60_000L, launcher, "Launcher", NormalizedEventType.ACTIVITY_RESUMED),
            // App B resumes at +20m, screen locks at +30m -> 10m
            RawUsageEvent(dayStart + 20 * 60_000L, appB, "Feed", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 30 * 60_000L, null, null, NormalizedEventType.SCREEN_NON_INTERACTIVE),
            // A boot event closes the session that was active before reboot.
            RawUsageEvent(dayStart + 40 * 60_000L, appB, "Feed", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(dayStart + 120 * 60_000L, null, null, NormalizedEventType.DEVICE_STARTUP)
        )

        val result = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = dayStart,
            windowEndMillis = dayEnd,
            nowMillis = dayEnd,
            zone = zone,
            launcherPackages = setOf(launcher),
            shouldIgnorePackage = { it == ime || it == overlay }
        )

        assertEquals(1, result.screenPickups)
        assertEquals(10 * 60_000L, result.durationByPkg[appA])
        assertEquals(90 * 60_000L, result.durationByPkg[appB])
        assertNull(result.durationByPkg[ime])
        assertNull(result.durationByPkg[overlay])
        assertNull(result.durationByPkg[launcher])
    }

    @Test
    fun usageSessionReconstructor_clipsCrossMidnightLookbackSessionsAccurately() {
        val zone = ZoneOffset.UTC
        val todayStart = LocalDate.of(2026, 6, 2).atStartOfDay(zone).toInstant().toEpochMilli()
        val todayEnd = LocalDate.of(2026, 6, 3).atStartOfDay(zone).toInstant().toEpochMilli()
        val pkg = "com.example.podcast"

        val events = listOf(
            // Started 20 minutes BEFORE midnight yesterday
            RawUsageEvent(todayStart - 20 * 60_000L, pkg, "Player", NormalizedEventType.ACTIVITY_RESUMED),
            // Closed 25 minutes AFTER midnight today
            RawUsageEvent(todayStart + 25 * 60_000L, pkg, "Player", NormalizedEventType.SCREEN_NON_INTERACTIVE)
        )

        val result = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = todayStart,
            windowEndMillis = todayEnd,
            nowMillis = todayEnd,
            zone = zone,
            launcherPackages = emptySet(),
            shouldIgnorePackage = { false }
        )

        assertEquals(25 * 60_000L, result.durationByPkg[pkg])
        assertEquals(1, result.launchesByPkg[pkg])
        assertEquals(25 * 60_000L, result.hourlyMillis[0])
        assertEquals(todayStart, result.firstActivityMillis)
    }

    @Test
    fun usageSessionReconstructor_handlesDstSpringForwardWithoutNegativeOrLostTime() {
        val zone = ZoneId.of("America/Los_Angeles")
        // 2026-03-08 is US DST spring-forward: 02:00 jumps to 03:00
        val dayStart = LocalDate.of(2026, 3, 8).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2026, 3, 9).atStartOfDay(zone).toInstant().toEpochMilli()
        val startAt0130 = LocalDateTime.of(2026, 3, 8, 1, 30).atZone(zone).toInstant().toEpochMilli()
        val endAfter60RealMinutes = startAt0130 + 60 * 60_000L // 03:30 PDT
        val pkg = "com.example.reader"

        val events = listOf(
            RawUsageEvent(startAt0130, pkg, "Book", NormalizedEventType.ACTIVITY_RESUMED),
            RawUsageEvent(endAfter60RealMinutes, pkg, "Book", NormalizedEventType.ACTIVITY_PAUSED)
        )

        val result = UsageSessionReconstructor.reconstruct(
            events = events,
            windowStartMillis = dayStart,
            windowEndMillis = dayEnd,
            nowMillis = dayEnd,
            zone = zone,
            launcherPackages = emptySet(),
            shouldIgnorePackage = { false }
        )

        assertEquals(60 * 60_000L, result.durationByPkg[pkg])
        assertEquals(30 * 60_000L, result.hourlyMillis[1])
        assertEquals(0L, result.hourlyMillis[2])
        assertEquals(30 * 60_000L, result.hourlyMillis[3])
    }

    @Test
    fun appBlockPolicyEngine_neverBlocksMindfulOrCriticalSystemPackages() {
        val protectedPkgs = listOf(
            "com.aistudio.mindful.vskqmr",
            "com.android.settings",
            "com.android.systemui",
            "com.google.android.dialer",
            "com.android.emergency",
            "com.android.launcher3",
            "com.google.android.inputmethod.latin"
        )
        protectedPkgs.forEach { pkg ->
            val decision = AppBlockPolicyEngine.evaluate(
                packageName = pkg,
                appName = pkg,
                ownPackageName = "com.aistudio.mindful.vskqmr",
                hardBlockingEnabled = true,
                blockDistractingDuringFocus = true,
                strictBlockMode = true,
                activeFocusEndMillis = 10_000_000L,
                nowMillis = 5_000_000L,
                appCategory = AppCategory.DISTRACTING,
                dailyLimitMinutes = 1,
                usedTodayMinutes = 999,
                snoozeUntilMillis = null,
                launcherPackages = setOf("com.android.launcher3")
            )
            assertFalse("Expected $pkg to never be blocked", decision.shouldBlock)
        }
    }

    @Test
    fun appBlockPolicyEngine_blocksDistractingAppsDuringActiveFocusOnly() {
        val now = 1_000_000L
        val focusEnd = now + 15 * 60_000L

        val distractingBlocked = AppBlockPolicyEngine.evaluate(
            packageName = "com.instagram.android",
            appName = "Instagram",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = true,
            strictBlockMode = false,
            activeFocusEndMillis = focusEnd,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = null,
            usedTodayMinutes = 5,
            snoozeUntilMillis = null
        )
        assertTrue(distractingBlocked.shouldBlock)
        assertEquals(BlockReason.FOCUS_SESSION_ACTIVE, distractingBlocked.reason)
        assertEquals(15, distractingBlocked.focusRemainingMinutes)

        val productiveAllowed = AppBlockPolicyEngine.evaluate(
            packageName = "com.notion.id",
            appName = "Notion",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = true,
            strictBlockMode = false,
            activeFocusEndMillis = focusEnd,
            nowMillis = now,
            appCategory = AppCategory.PRODUCTIVE,
            dailyLimitMinutes = null,
            usedTodayMinutes = 20,
            snoozeUntilMillis = null
        )
        assertFalse(productiveAllowed.shouldBlock)
    }

    @Test
    fun appBlockPolicyEngine_enforcesDailyLimitSnoozeAndStrictMode() {
        val now = 2_000_000L

        // 1. Reached daily limit -> strictly blocked
        val blocked = AppBlockPolicyEngine.evaluate(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = false,
            strictBlockMode = false,
            activeFocusEndMillis = 0L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = 30,
            usedTodayMinutes = 30,
            snoozeUntilMillis = null
        )
        assertTrue(blocked.shouldBlock)
        assertEquals(BlockReason.DAILY_LIMIT_REACHED, blocked.reason)
        assertEquals(30, blocked.usedMinutes)
        assertEquals(30, blocked.limitMinutes)

        // 2. Daily hard limit CANNOT be bypassed by a snooze even when strictBlockMode is false
        val dailyLimitIgnoresSnooze = AppBlockPolicyEngine.evaluate(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = false,
            strictBlockMode = false,
            activeFocusEndMillis = 0L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = 30,
            usedTodayMinutes = 35,
            snoozeUntilMillis = now + 5 * 60_000L
        )
        assertTrue(dailyLimitIgnoresSnooze.shouldBlock)
        assertEquals(BlockReason.DAILY_LIMIT_REACHED, dailyLimitIgnoresSnooze.reason)

        // 3. Date-keyed daily hard lock keeps app blocked even if UsageStats temporarily lags
        val lockedForToday = AppBlockPolicyEngine.evaluate(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = false,
            strictBlockMode = false,
            activeFocusEndMillis = 0L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = 30,
            usedTodayMinutes = 29,
            snoozeUntilMillis = null,
            isLockedForToday = true
        )
        assertTrue(lockedForToday.shouldBlock)
        assertEquals(BlockReason.DAILY_LIMIT_REACHED, lockedForToday.reason)
        assertEquals(30, lockedForToday.usedMinutes)

        // 4. Focus session snooze allows temporary access when strictBlockMode is false
        val focusSnoozed = AppBlockPolicyEngine.evaluate(
            packageName = "com.instagram.android",
            appName = "Instagram",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = true,
            strictBlockMode = false,
            activeFocusEndMillis = now + 20 * 60_000L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = null,
            usedTodayMinutes = 10,
            snoozeUntilMillis = now + 5 * 60_000L
        )
        assertFalse(focusSnoozed.shouldBlock)

        // 5. Strict mode ignores Focus snooze and keeps distracting app blocked during Focus
        val strictFocusBlocked = AppBlockPolicyEngine.evaluate(
            packageName = "com.instagram.android",
            appName = "Instagram",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = true,
            blockDistractingDuringFocus = true,
            strictBlockMode = true,
            activeFocusEndMillis = now + 20 * 60_000L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = null,
            usedTodayMinutes = 10,
            snoozeUntilMillis = now + 5 * 60_000L
        )
        assertTrue(strictFocusBlocked.shouldBlock)
        assertEquals(BlockReason.FOCUS_SESSION_ACTIVE, strictFocusBlocked.reason)

        // 6. Master hard-blocking toggle off -> never blocks
        val disabled = AppBlockPolicyEngine.evaluate(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            ownPackageName = "com.aistudio.mindful.vskqmr",
            hardBlockingEnabled = false,
            blockDistractingDuringFocus = true,
            strictBlockMode = true,
            activeFocusEndMillis = now + 60_000L,
            nowMillis = now,
            appCategory = AppCategory.DISTRACTING,
            dailyLimitMinutes = 30,
            usedTodayMinutes = 90,
            snoozeUntilMillis = null,
            isLockedForToday = true
        )
        assertFalse(disabled.shouldBlock)
    }

    @Test
    fun analyticsCalculator_likeForLikeElapsedPeriodComparisonAndRounding() {
        // Tuesday June 2 of Mon June 1 - Sun June 7 week -> compare against prior Mon May 25 - Tue May 26
        val weekStart = LocalDate.of(2026, 6, 1)
        val weekEnd = LocalDate.of(2026, 6, 7)
        val prevStart = LocalDate.of(2026, 5, 25)
        val prevEnd = LocalDate.of(2026, 5, 31)
        val tuesday = LocalDate.of(2026, 6, 2)

        val ongoingEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
            currentStart = weekStart,
            currentEnd = weekEnd,
            previousStart = prevStart,
            previousFullEnd = prevEnd,
            today = tuesday,
            offsetPeriods = 0
        )
        assertEquals(LocalDate.of(2026, 5, 26), ongoingEnd)
        assertEquals(2, AnalyticsCalculator.effectiveDaysInPeriod(weekStart, weekEnd, tuesday, 0))

        // Past completed week compares full 7 days vs full 7 days
        val pastEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
            currentStart = weekStart,
            currentEnd = weekEnd,
            previousStart = prevStart,
            previousFullEnd = prevEnd,
            today = LocalDate.of(2026, 6, 15),
            offsetPeriods = -2
        )
        assertEquals(prevEnd, pastEnd)
        assertEquals(7, AnalyticsCalculator.effectiveDaysInPeriod(weekStart, weekEnd, LocalDate.of(2026, 6, 15), -2))

        // Month clamping: March 31 vs February (non-leap year 2026 has 28 days)
        val marchEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
            currentStart = LocalDate.of(2026, 3, 1),
            currentEnd = LocalDate.of(2026, 3, 31),
            previousStart = LocalDate.of(2026, 2, 1),
            previousFullEnd = LocalDate.of(2026, 2, 28),
            today = LocalDate.of(2026, 3, 31),
            offsetPeriods = 0
        )
        assertEquals(LocalDate.of(2026, 2, 28), marchEnd)

        // Proper rounding instead of truncation: (77 - 100) / 100 = -23%, (100 - 130) / 130 = -23.07% -> -23%
        val comp = AnalyticsCalculator.computePeriodComparison(currentMinutes = 100, previousMinutes = 130)
        assertEquals(-23, comp.percentChange)
        assertEquals(-30, comp.deltaMinutes)

        val noPrev = AnalyticsCalculator.computePeriodComparison(currentMinutes = 120, previousMinutes = 0)
        assertNull(noPrev.percentChange)
        assertNull(noPrev.deltaMinutes)
    }

    @Test
    fun analyticsCalculator_buildCategorySummaries_aggregatesExactMillisWithoutTruncationLoss() {
        // 6 entertainment apps each with 50 seconds (0 truncated minutes each, 300s = 5m total)
        val apps = (1..6).map { idx ->
            AppUsageItem(
                packageName = "com.example.ent$idx",
                appName = "Ent $idx",
                totalTimeMillis = 50_000L,
                launchCount = 1,
                firstTimeUsedMillis = 0L,
                lastTimeUsedMillis = 0L,
                category = AppCategory.DISTRACTING,
                detailedCategory = DetailedAppCategory.ENTERTAINMENT
            )
        }
        val summaries = AnalyticsCalculator.buildCategorySummaries(apps)
        val ent = summaries.first { it.category == DetailedAppCategory.ENTERTAINMENT }
        assertEquals(5, ent.totalMinutes)
        assertEquals(100, ent.percentage)
    }

    @Test
    fun analyticsCalculator_evaluateStreak_handlesContinuationRevertAndBrokenReset() {
        val today = LocalDate.of(2026, 6, 10)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        fun row(date: LocalDate, mins: Int, goal: Int = 240) = DailyUsageEntity(
            dateIso = date.toString(),
            totalMinutes = mins,
            productiveMinutes = mins / 2,
            distractingMinutes = mins / 4,
            goalMinutes = goal,
            goalMet = mins in 1..goal,
            lastSyncedAtMillis = 0L
        )

        // 1. Continues yesterday's 2-day streak when today meets goal -> 3
        val continued = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = mapOf(
                twoDaysAgo to row(twoDaysAgo, 180),
                yesterday to row(yesterday, 190),
                today to row(today, 120)
            ),
            currentStreak = 2,
            longestStreak = 2,
            lastStreakDateIso = yesterday.toString()
        )
        assertEquals(3, continued.currentStreak)
        assertEquals(3, continued.longestStreak)
        assertEquals(today.toString(), continued.lastStreakDateIso)

        // 2. Later in the day user exceeds daily goal -> reverts today's premature bump back to 2
        val reverted = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = mapOf(
                twoDaysAgo to row(twoDaysAgo, 180),
                yesterday to row(yesterday, 190),
                today to row(today, 275)
            ),
            currentStreak = 3,
            longestStreak = 3,
            lastStreakDateIso = today.toString()
        )
        assertEquals(2, reverted.currentStreak)
        assertEquals(yesterday.toString(), reverted.lastStreakDateIso)

        // 3. Stale broken streak (last met 3 days ago, yesterday missed) -> resets to 0
        val broken = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = mapOf(
                yesterday to row(yesterday, 310),
                today to row(today, 0)
            ),
            currentStreak = 5,
            longestStreak = 5,
            lastStreakDateIso = today.minusDays(3).toString()
        )
        assertEquals(0, broken.currentStreak)
        assertEquals(5, broken.longestStreak)
        assertEquals("", broken.lastStreakDateIso)

        // 4. Focus session completed today with 0 screen time preserves today's streak
        val focusMaintained = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = emptyMap(),
            currentStreak = 4,
            longestStreak = 4,
            lastStreakDateIso = today.toString()
        )
        assertEquals(4, focusMaintained.currentStreak)
        assertEquals(today.toString(), focusMaintained.lastStreakDateIso)
    }

    @Test
    fun analyticsCalculator_streakUsesHistoricalGoalAndPlannedBreakDoesNotResetStreak() {
        val today = LocalDate.of(2026, 6, 10)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)
        fun row(date: LocalDate, minutes: Int, goal: Int) = DailyUsageEntity(
            dateIso = date.toString(),
            totalMinutes = minutes,
            productiveMinutes = 0,
            distractingMinutes = 0,
            goalMinutes = goal,
            goalMet = minutes in 1..goal,
            lastSyncedAtMillis = 0L
        )

        val historicalGoalResult = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 300,
            recentRowsByDate = mapOf(
                twoDaysAgo to row(twoDaysAgo, 150, 180),
                yesterday to row(yesterday, 150, 180),
                today to row(today, 200, 180)
            ),
            currentStreak = 5,
            longestStreak = 5,
            lastStreakDateIso = today.toString()
        )
        assertEquals(4, historicalGoalResult.currentStreak)
        assertEquals(yesterday.toString(), historicalGoalResult.lastStreakDateIso)

        val plannedBreakResult = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 300,
            recentRowsByDate = mapOf(
                twoDaysAgo to row(twoDaysAgo, 150, 180),
                yesterday to row(yesterday, 200, 180),
                today to row(today, 0, 300)
            ),
            currentStreak = 4,
            longestStreak = 4,
            lastStreakDateIso = twoDaysAgo.toString(),
            plannedBreakDates = setOf(yesterday)
        )
        assertEquals(4, plannedBreakResult.currentStreak)
        assertEquals(yesterday.toString(), plannedBreakResult.lastStreakDateIso)
    }

    @Test
    fun analyticsCalculator_streakFreezeProtectsMissedDayAndAwardsSevenDayMilestone() {
        val today = LocalDate.of(2026, 6, 14) // Sunday
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        fun row(date: LocalDate, mins: Int, goal: Int = 240) = DailyUsageEntity(
            dateIso = date.toString(),
            totalMinutes = mins,
            productiveMinutes = mins / 2,
            distractingMinutes = mins / 4,
            goalMinutes = goal,
            goalMet = mins in 1..goal,
            lastSyncedAtMillis = 0L
        )

        // 1. User had a 5-day streak ending two days ago, exceeded goal yesterday, and holds 1 Streak Freeze.
        // Today meets goal -> freeze rescues yesterday and streak advances to 6.
        val rescued = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = mapOf(
                twoDaysAgo to row(twoDaysAgo, 180),
                yesterday to row(yesterday, 310),
                today to row(today, 150)
            ),
            currentStreak = 5,
            longestStreak = 5,
            lastStreakDateIso = twoDaysAgo.toString(),
            streakFreezeCount = 1,
            lastFrozenDateIso = "",
            lastFreezeMilestoneStreak = 0
        )
        assertEquals(6, rescued.currentStreak)
        assertEquals(0, rescued.remainingFreezes)
        assertEquals(yesterday.toString(), rescued.freezeConsumedForDateIso)
        assertEquals(today.toString(), rescued.lastStreakDateIso)

        // 2. Reaching 7-day milestone automatically earns +1 Streak Freeze (up to max 3)
        val milestone = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = 240,
            recentRowsByDate = mapOf(
                yesterday to row(yesterday, 190),
                today to row(today, 140)
            ),
            currentStreak = 6,
            longestStreak = 6,
            lastStreakDateIso = yesterday.toString(),
            streakFreezeCount = 0,
            lastFrozenDateIso = "",
            lastFreezeMilestoneStreak = 0
        )
        assertEquals(7, milestone.currentStreak)
        assertEquals(1, milestone.remainingFreezes)
        assertEquals(1, milestone.freezesEarnedFromMilestone)
        assertEquals(7, milestone.updatedMilestoneStreak)
    }

    @Test
    fun analyticsCalculator_weeklyWellbeingRecapAndEveningSettlementWindow() {
        val sunday = LocalDate.of(2026, 6, 14) // Sunday
        val monday = sunday.minusDays(6)

        val weekRows = listOf(
            DailyUsageEntity(monday.toString(), 210, 90, 60, 240, true, 0L),
            DailyUsageEntity(monday.plusDays(1).toString(), 180, 80, 45, 240, true, 0L),
            DailyUsageEntity(monday.plusDays(2).toString(), 115, 65, 20, 240, true, 0L), // Calmest day (Wednesday)
            DailyUsageEntity(monday.plusDays(3).toString(), 260, 70, 120, 240, false, 0L),
            DailyUsageEntity(monday.plusDays(4).toString(), 195, 85, 50, 240, true, 0L),
            DailyUsageEntity(monday.plusDays(5).toString(), 200, 90, 55, 240, true, 0L),
            DailyUsageEntity(sunday.toString(), 160, 75, 40, 240, true, 0L)
        )
        // Total this week = 1320m; previous week = 1500m -> saved 180m (-12%)
        val recap = AnalyticsCalculator.buildWeeklyWellbeingRecap(
            today = sunday,
            weekStart = monday,
            weekRows = weekRows,
            previousWeekTotalMinutes = 1500,
            peakHour = 20,
            dailyGoalMinutes = 240,
            currentStreak = 7,
            streakFreezeCount = 1
        )
        assertTrue(recap.isSunday)
        assertEquals(180, recap.timeSavedMinutes)
        assertEquals(-12, recap.percentChangeVsPrevious)
        assertEquals(115, recap.calmestDayMinutes)
        assertEquals("Wednesday", recap.calmestDayLabel)
        assertEquals("8 PM – 10 PM", recap.peakDistractionWindow)
        assertEquals(6, recap.goalsMetCount)
        assertEquals(7, recap.totalTrackedDays)
        assertEquals(7, recap.currentStreak)
        assertEquals(1, recap.streakFreezeCount)

        // Automatic end-of-day goal settlement window: 10:00 PM (22:00) through 11:59 PM
        assertFalse(AnalyticsCalculator.isInAutomaticSettlementWindow(LocalTime.of(9, 30)))
        assertFalse(AnalyticsCalculator.isInAutomaticSettlementWindow(LocalTime.of(21, 59)))
        assertTrue(AnalyticsCalculator.isInAutomaticSettlementWindow(LocalTime.of(22, 0)))
        assertTrue(AnalyticsCalculator.isInAutomaticSettlementWindow(LocalTime.of(23, 30)))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UsageStatsCategoryRobolectricTest {

    @Test
    fun inferCategories_classifiesCommonPackagesAccurately() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = UsageStatsDataSource(context)

        assertEquals(AppCategory.DISTRACTING, source.inferCategory("com.google.android.youtube"))
        assertEquals(AppCategory.DISTRACTING, source.inferCategory("com.instagram.android"))
        assertEquals(AppCategory.PRODUCTIVE, source.inferCategory("com.notion.id"))
        assertEquals(AppCategory.PRODUCTIVE, source.inferCategory("com.duolingo"))
        assertEquals(AppCategory.NEUTRAL, source.inferCategory("com.example.unknown.utility"))

        assertEquals(DetailedAppCategory.ENTERTAINMENT, source.inferDetailedCategory("com.google.android.youtube"))
        assertEquals(DetailedAppCategory.SOCIAL, source.inferDetailedCategory("com.whatsapp"))
        assertEquals(DetailedAppCategory.WEB_SEARCH, source.inferDetailedCategory("com.android.chrome"))
        assertEquals(DetailedAppCategory.PRODUCTIVITY, source.inferDetailedCategory("com.google.android.apps.docs"))
        assertEquals(DetailedAppCategory.UTILITIES, source.inferDetailedCategory("com.google.android.calculator"))
    }

    @Test
    fun mergeSnapshots_unifiesTotalsHourlyPickupsAndPercentagesAcrossDays() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = UsageStatsDataSource(context)

        val day1 = UsagePeriodSnapshot(
            totalTimeMillis = 90 * 60_000L,
            productiveTimeMillis = 30 * 60_000L,
            distractingTimeMillis = 60 * 60_000L,
            apps = listOf(
                AppUsageItem("com.google.android.youtube", "YouTube", 60 * 60_000L, 4, 1_000L, 5_000L, AppCategory.DISTRACTING, DetailedAppCategory.ENTERTAINMENT),
                AppUsageItem("com.notion.id", "Notion", 30 * 60_000L, 2, 2_000L, 4_000L, AppCategory.PRODUCTIVE, DetailedAppCategory.PRODUCTIVITY)
            ),
            hourlyMinutes = MutableList(24) { 0 }.apply { this[10] = 30; this[20] = 60 },
            screenPickups = 12
        )
        val day2 = UsagePeriodSnapshot(
            totalTimeMillis = 60 * 60_000L,
            productiveTimeMillis = 30 * 60_000L,
            distractingTimeMillis = 30 * 60_000L,
            apps = listOf(
                AppUsageItem("com.google.android.youtube", "YouTube", 30 * 60_000L, 3, 10_000L, 15_000L, AppCategory.DISTRACTING, DetailedAppCategory.ENTERTAINMENT),
                AppUsageItem("com.notion.id", "Notion", 30 * 60_000L, 1, 11_000L, 12_000L, AppCategory.PRODUCTIVE, DetailedAppCategory.PRODUCTIVITY)
            ),
            hourlyMinutes = MutableList(24) { 0 }.apply { this[10] = 30; this[20] = 30 },
            screenPickups = 8
        )

        val merged = source.mergeSnapshots(listOf(day1, day2), emptyMap())
        assertEquals(150 * 60_000L, merged.totalTimeMillis)
        assertEquals(60 * 60_000L, merged.productiveTimeMillis)
        assertEquals(90 * 60_000L, merged.distractingTimeMillis)
        assertEquals(20, merged.screenPickups)
        assertEquals(10, merged.totalAppLaunches)
        assertEquals(60, merged.hourlyMinutes[10])
        assertEquals(90, merged.hourlyMinutes[20])
        assertEquals(60, merged.apps.first { it.packageName == "com.google.android.youtube" }.percentageOfTotal)
        assertEquals(40, merged.apps.first { it.packageName == "com.notion.id" }.percentageOfTotal)
    }

    @Test
    fun accessibilityBlockerHelper_persistsDailyHardLocksAndResetsAtMidnightOrHigherLimit() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = AccessibilityBlockerHelper(context)
        helper.clearAllLocks()

        val pkg = "com.instagram.android"
        val today = "2026-06-10"
        val tomorrow = "2026-06-11"

        assertFalse(helper.isLockedForToday(pkg, currentLimitMinutes = 30, todayIso = today))

        // Lock package once 30m daily limit is reached
        helper.lockPackageForToday(pkg, limitMinutes = 30, todayIso = today)
        assertTrue(helper.isLockedForToday(pkg, currentLimitMinutes = 30, todayIso = today))
        assertTrue(helper.isLockedForToday(pkg, currentLimitMinutes = 20, todayIso = today))

        // Automatically unlocks next calendar day (midnight rollover)
        assertFalse(helper.isLockedForToday(pkg, currentLimitMinutes = 30, todayIso = tomorrow))

        // Re-lock on tomorrow and verify raising the limit unlocks it
        helper.lockPackageForToday(pkg, limitMinutes = 30, todayIso = tomorrow)
        assertTrue(helper.isLockedForToday(pkg, currentLimitMinutes = 30, todayIso = tomorrow))
        helper.syncLockAfterLimitChange(pkg, newLimitMinutes = 60, todayIso = tomorrow)
        assertFalse(helper.isLockedForToday(pkg, currentLimitMinutes = 60, todayIso = tomorrow))
    }
}
