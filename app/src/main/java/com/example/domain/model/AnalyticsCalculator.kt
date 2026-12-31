package com.example.domain.model

import com.example.data.local.DailyUsageEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure, deterministic analytics, streak freeze, weekly recap, and automatic goal-settlement
 * calculations shared across Home, Statistics, Detailed Statistics, Challenges, and Profile.
 */
object AnalyticsCalculator {

    const val STREAK_FREEZE_XP_COST = 150
    const val MAX_STREAK_FREEZES = 3
    const val STREAK_FREEZE_MILESTONE_DAYS = 7
    const val DAILY_GOAL_SETTLEMENT_HOUR = 22 // 10:00 PM

    data class PeriodComparison(
        val percentChange: Int?,
        val deltaMinutes: Int?
    )

    data class StreakEvaluation(
        val currentStreak: Int,
        val longestStreak: Int,
        val lastStreakDateIso: String,
        val remainingFreezes: Int = 0,
        val freezeConsumedForDateIso: String? = null,
        val freezesEarnedFromMilestone: Int = 0,
        val updatedMilestoneStreak: Int = 0
    )

    data class WeeklyWellbeingRecap(
        val weekLabel: String,
        val isSunday: Boolean,
        val timeSavedMinutes: Int?,
        val percentChangeVsPrevious: Int?,
        val totalMinutesThisWeek: Int,
        val calmestDayLabel: String?,
        val calmestDayMinutes: Int?,
        val peakDistractionWindow: String?,
        val goalsMetCount: Int,
        val totalTrackedDays: Int,
        val currentStreak: Int,
        val streakFreezeCount: Int,
        val headline: String
    )

    fun isInAutomaticSettlementWindow(nowTime: LocalTime = LocalTime.now()): Boolean {
        return nowTime.hour >= DAILY_GOAL_SETTLEMENT_HOUR
    }

    fun formatPeakWindow(peakHour: Int?): String? {
        if (peakHour == null || peakHour !in 0..23) return null
        fun fmt(h: Int): String {
            val normalized = ((h % 24) + 24) % 24
            val hr12 = when {
                normalized == 0 -> 12
                normalized > 12 -> normalized - 12
                else -> normalized
            }
            val suffix = if (normalized < 12) "AM" else "PM"
            return "$hr12 $suffix"
        }
        return "${fmt(peakHour)} – ${fmt(peakHour + 2)}"
    }

    /**
     * Computes percentage change and minute delta between a current period and a previous period.
     * Uses proper rounding rather than truncation so displayed deltas match visual proportions.
     */
    fun computePeriodComparison(currentMinutes: Int, previousMinutes: Int): PeriodComparison {
        if (previousMinutes <= 0) return PeriodComparison(null, null)
        val delta = currentMinutes - previousMinutes
        val pct = ((delta.toDouble() / previousMinutes.toDouble()) * 100.0).roundToInt()
        return PeriodComparison(percentChange = pct, deltaMinutes = delta)
    }

    /**
     * Returns the inclusive end date for the previous period so ongoing periods (offset == 0)
     * compare like-for-like elapsed days (e.g., Mon-Tue vs prior Mon-Tue) instead of
     * comparing 2 elapsed days against a completed 7-day week.
     */
    fun previousPeriodComparisonEnd(
        currentStart: LocalDate,
        currentEnd: LocalDate,
        previousStart: LocalDate,
        previousFullEnd: LocalDate,
        today: LocalDate,
        offsetPeriods: Int
    ): LocalDate {
        if (offsetPeriods < 0) return previousFullEnd
        val elapsedEnd = minOf(today, currentEnd)
        val elapsedDays = ChronoUnit.DAYS.between(currentStart, elapsedEnd).coerceAtLeast(0L)
        return minOf(previousStart.plusDays(elapsedDays), previousFullEnd)
    }

    /**
     * Returns the denominator for "Goals Met" in a period: elapsed days up to today for the
     * current ongoing period (so future days aren't counted as missed), or full period length
     * for completed past periods.
     */
    fun effectiveDaysInPeriod(
        periodStart: LocalDate,
        periodEnd: LocalDate,
        today: LocalDate,
        offsetPeriods: Int
    ): Int {
        val effectiveEnd = if (offsetPeriods == 0) minOf(today, periodEnd) else periodEnd
        return (ChronoUnit.DAYS.between(periodStart, effectiveEnd).toInt() + 1).coerceAtLeast(1)
    }

    /**
     * Builds unified category summaries using exact milliseconds before converting to minutes,
     * preventing per-app truncation loss and ensuring percentages align with app breakdown totals.
     */
    fun buildCategorySummaries(apps: List<AppUsageItem>): List<CategoryUsageSummary> {
        val groupedMillis = DetailedAppCategory.entries.associateWith { category ->
            apps.filter { it.detailedCategory == category }.sumOf { it.totalTimeMillis }
        }
        val totalMillis = groupedMillis.values.sum()
        val hasAny = totalMillis > 0L
        return DetailedAppCategory.entries.map { cat ->
            val millis = groupedMillis[cat] ?: 0L
            val mins = (millis / 60_000L).toInt()
            val pct = if (hasAny) {
                ((millis.toDouble() / totalMillis.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            CategoryUsageSummary(category = cat, totalMinutes = mins, percentage = pct)
        }.sortedWith(
            compareBy<CategoryUsageSummary> { it.category == DetailedAppCategory.OTHERS }
                .thenByDescending { it.totalMinutes }
        )
    }

    /**
     * Builds the Sunday Weekly Wellbeing Recap highlighting time saved vs last week,
     * calmest day of the week, peak distraction window, and goal/streak progress.
     */
    fun buildWeeklyWellbeingRecap(
        today: LocalDate,
        weekStart: LocalDate,
        weekRows: List<DailyUsageEntity>,
        previousWeekTotalMinutes: Int,
        peakHour: Int?,
        dailyGoalMinutes: Int,
        currentStreak: Int,
        streakFreezeCount: Int
    ): WeeklyWellbeingRecap {
        val formatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val weekEnd = weekStart.plusDays(6)
        val weekLabel = "${weekStart.format(formatter)} – ${weekEnd.format(formatter)}"
        val isSunday = today.dayOfWeek == DayOfWeek.SUNDAY

        val totalThisWeek = weekRows.sumOf { it.totalMinutes }
        val comparison = computePeriodComparison(totalThisWeek, previousWeekTotalMinutes)
        // Positive timeSavedMinutes means the user used LESS screen time than the prior period
        val timeSaved = comparison.deltaMinutes?.let { -it }

        val calmestRow = weekRows
            .filter { it.totalMinutes > 0 }
            .minByOrNull { it.totalMinutes }
        val calmestLabel = calmestRow?.let { row ->
            runCatching {
                LocalDate.parse(row.dateIso).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
            }.getOrNull()
        }

        val goalsMet = weekRows.count { it.totalMinutes in 1..dailyGoalMinutes }
        val totalDays = effectiveDaysInPeriod(weekStart, weekEnd, today, 0)
        val peakWindow = formatPeakWindow(peakHour)

        val headline = when {
            timeSaved != null && timeSaved >= 60 ->
                "A calmer week — you reclaimed ${timeSaved / 60}h ${timeSaved % 60}m of attention."
            timeSaved != null && timeSaved > 0 ->
                "Nice balance — you saved ${timeSaved}m compared to last week."
            goalsMet >= 5 ->
                "Strong rhythm — you hit your daily goal on $goalsMet of $totalDays days."
            totalThisWeek > 0 ->
                "You tracked ${totalThisWeek / 60}h ${totalThisWeek % 60}m across $totalDays days this week."
            else ->
                "Enable Usage Access to unlock your weekly wellbeing highlights."
        }

        return WeeklyWellbeingRecap(
            weekLabel = weekLabel,
            isSunday = isSunday,
            timeSavedMinutes = timeSaved,
            percentChangeVsPrevious = comparison.percentChange,
            totalMinutesThisWeek = totalThisWeek,
            calmestDayLabel = calmestLabel,
            calmestDayMinutes = calmestRow?.totalMinutes,
            peakDistractionWindow = peakWindow,
            goalsMetCount = goalsMet,
            totalTrackedDays = totalDays,
            currentStreak = currentStreak,
            streakFreezeCount = streakFreezeCount,
            headline = headline
        )
    }

    /**
     * Deterministically evaluates the user's mindful streak from synced daily history,
     * applying Duolingo-style Streak Freeze protection if a single day was missed
     * and awarding bonus Streak Freezes at every 7-day milestone.
     */
    fun evaluateStreak(
        today: LocalDate,
        dailyGoalMinutes: Int,
        recentRowsByDate: Map<LocalDate, DailyUsageEntity>,
        currentStreak: Int,
        longestStreak: Int,
        lastStreakDateIso: String,
        streakFreezeCount: Int = 0,
        lastFrozenDateIso: String = "",
        lastFreezeMilestoneStreak: Int = 0,
        plannedBreakDates: Set<LocalDate> = emptySet()
    ): StreakEvaluation {
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)
        val todayIso = today.toString()
        val yesterdayIso = yesterday.toString()
        val twoDaysAgoIso = twoDaysAgo.toString()

        val todayRow = recentRowsByDate[today]
        val yesterdayRow = recentRowsByDate[yesterday]

        fun qualifies(date: LocalDate, row: DailyUsageEntity?): Boolean {
            if (date in plannedBreakDates) return true
            val goal = row?.goalMinutes?.takeIf { it > 0 } ?: dailyGoalMinutes
            return row != null && row.totalMinutes in 1..goal
        }

        val todayMet = qualifies(today, todayRow)
        val todayPlannedBreak = today in plannedBreakDates
        val todayExceeded = todayRow != null && todayRow.totalMinutes > 0 &&
            todayRow.totalMinutes > (todayRow.goalMinutes.takeIf { it > 0 } ?: dailyGoalMinutes) &&
            today !in plannedBreakDates
        val yesterdayMet = qualifies(yesterday, yesterdayRow)

        var remainingFreezes = streakFreezeCount.coerceIn(0, MAX_STREAK_FREEZES)
        var freezeConsumedForDate: String? = null

        // Determine if yesterday is already frozen or can be rescued right now by a Streak Freeze.
        // A freeze protects a missed yesterday when the user had an active streak ending two days ago.
        val alreadyFrozenYesterday = lastFrozenDateIso == yesterdayIso
        val canConsumeFreezeForYesterday = !yesterdayMet &&
            !alreadyFrozenYesterday &&
            remainingFreezes > 0 &&
            currentStreak > 0 &&
            lastStreakDateIso == twoDaysAgoIso

        if (canConsumeFreezeForYesterday) {
            remainingFreezes = (remainingFreezes - 1).coerceAtLeast(0)
            freezeConsumedForDate = yesterdayIso
        }

        val yesterdayProtected = yesterdayMet || alreadyFrozenYesterday || canConsumeFreezeForYesterday

        // Count consecutive goal-met (or frozen) days ending at yesterday from local history
        var consecutiveEndingYesterday = 0
        var cursor = yesterday
        while (true) {
            val row = recentRowsByDate[cursor]
            val isFrozenCursor = cursor == yesterday && (alreadyFrozenYesterday || canConsumeFreezeForYesterday)
            if (isFrozenCursor) {
                consecutiveEndingYesterday++
                cursor = cursor.minusDays(1)
            } else if (cursor in plannedBreakDates) {
                cursor = cursor.minusDays(1)
            } else if (qualifies(cursor, row)) {
                consecutiveEndingYesterday++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        val (newStreak, newLastDate) = when {
            todayMet -> {
                val streakWithToday = when {
                    todayPlannedBreak -> maxOf(currentStreak, consecutiveEndingYesterday)
                    lastStreakDateIso == todayIso -> maxOf(currentStreak, consecutiveEndingYesterday + 1)
                    lastStreakDateIso == yesterdayIso -> maxOf(currentStreak + 1, consecutiveEndingYesterday + 1)
                    yesterdayProtected -> maxOf(currentStreak + 1, consecutiveEndingYesterday + 1)
                    else -> consecutiveEndingYesterday + 1
                }
                streakWithToday to todayIso
            }

            todayExceeded -> {
                // User exceeded today's screen-time goal; revert if today had already bumped streak
                when {
                    lastStreakDateIso == todayIso -> {
                        if (yesterdayProtected) {
                            maxOf((currentStreak - 1).coerceAtLeast(1), consecutiveEndingYesterday) to yesterdayIso
                        } else {
                            0 to ""
                        }
                    }
                    lastStreakDateIso == yesterdayIso && yesterdayProtected -> {
                        maxOf(currentStreak, consecutiveEndingYesterday) to yesterdayIso
                    }
                    yesterdayProtected -> {
                        maxOf(currentStreak, consecutiveEndingYesterday) to yesterdayIso
                    }
                    else -> 0 to ""
                }
            }

            else -> {
                // Today has 0 usage recorded so far (morning / before sync)
                when {
                    lastStreakDateIso == todayIso -> {
                        // Maintained by a focus session completed earlier today
                        currentStreak.coerceAtLeast(1) to todayIso
                    }
                    lastStreakDateIso == yesterdayIso -> {
                        // Grace period until today completes
                        maxOf(currentStreak, consecutiveEndingYesterday).coerceAtLeast(1) to yesterdayIso
                    }
                    yesterdayProtected -> {
                        // Protected by Streak Freeze yesterday -> grace period through today
                        maxOf(currentStreak, consecutiveEndingYesterday).coerceAtLeast(1) to yesterdayIso
                    }
                    consecutiveEndingYesterday > 0 -> {
                        consecutiveEndingYesterday to yesterdayIso
                    }
                    else -> 0 to ""
                }
            }
        }

        // Award a Duolingo-style Streak Freeze automatically at every 7-day milestone (7, 14, 21...)
        val currentMilestone = (newStreak / STREAK_FREEZE_MILESTONE_DAYS) * STREAK_FREEZE_MILESTONE_DAYS
        var earnedFromMilestone = 0
        val updatedMilestone = if (currentMilestone >= STREAK_FREEZE_MILESTONE_DAYS && currentMilestone > lastFreezeMilestoneStreak) {
            val stepsEarned = ((currentMilestone - lastFreezeMilestoneStreak) / STREAK_FREEZE_MILESTONE_DAYS).coerceAtLeast(1)
            val before = remainingFreezes
            remainingFreezes = (remainingFreezes + stepsEarned).coerceAtMost(MAX_STREAK_FREEZES)
            earnedFromMilestone = (remainingFreezes - before).coerceAtLeast(0)
            currentMilestone
        } else {
            lastFreezeMilestoneStreak
        }

        return StreakEvaluation(
            currentStreak = newStreak,
            longestStreak = maxOf(longestStreak, newStreak),
            lastStreakDateIso = newLastDate,
            remainingFreezes = remainingFreezes,
            freezeConsumedForDateIso = freezeConsumedForDate,
            freezesEarnedFromMilestone = earnedFromMilestone,
            updatedMilestoneStreak = updatedMilestone
        )
    }
}
