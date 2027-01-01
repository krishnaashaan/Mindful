package com.example.domain.model

import kotlin.math.roundToInt

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

enum class MotionIntensity(val label: String, val scale: Float) {
    MINIMAL("Minimal", 0.55f),
    EXPRESSIVE("Expressive", 1f),
    FULL("Full", 1.2f)
}

enum class CelebrationFrequency(val label: String) {
    MILESTONES("Milestones only"),
    EVERY_REWARD("Every reward"),
    OFF("Off")
}

enum class AccentPalette(val displayName: String) {
    TWILIGHT_LAVENDER("Twilight Lavender"),
    NORDIC_SAGE("Nordic Sage"),
    DUSK("Dusk")
}

enum class AppCategory(val displayName: String) {
    PRODUCTIVE("Productive"),
    NEUTRAL("Neutral"),
    DISTRACTING("Distracting")
}

enum class DetailedAppCategory(val displayName: String) {
    ENTERTAINMENT("Entertainment"),
    SOCIAL("Social"),
    WEB_SEARCH("Web & Search"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities"),
    OTHERS("Others")
}

enum class StatsPeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

enum class DetailedStatsTab(val label: String) {
    OVERVIEW("Overview"),
    APPS("Apps"),
    CATEGORIES("Categories"),
    TRENDS("Trends")
}

enum class AppUsageFilter(val label: String) {
    ALL("All"),
    DISTRACTING("Distracting"),
    PRODUCTIVE("Productive")
}

enum class AchievementCategory(val label: String) {
    ALL("All"),
    USAGE("Usage"),
    FOCUS("Focus"),
    STREAKS("Streaks"),
    SPECIAL("Special")
}

enum class ChallengeType(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly")
}

enum class FocusPreset(val label: String, val subtitle: String, val focusMinutes: Int, val breakMinutes: Int) {
    FOCUS_25("25/5", "Focus", 25, 5),
    DEEP_WORK_50("50/10", "Deep Work", 50, 10),
    CUSTOM("Custom", "Set time", 15, 5)
}

enum class FocusSessionType(val label: String) {
    DEEP_WORK("Deep Work"),
    READING("Reading"),
    STUDY("Study"),
    MINDFUL_BREAK("Mindful Break")
}

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val totalTimeMillis: Long,
    val launchCount: Int,
    val firstTimeUsedMillis: Long,
    val lastTimeUsedMillis: Long,
    val category: AppCategory,
    val detailedCategory: DetailedAppCategory = DetailedAppCategory.OTHERS,
    val dailyLimitMinutes: Int? = null,
    val percentageOfTotal: Int = 0,
    val longestSessionMillis: Long = 0L
) {
    val totalMinutes: Int
        get() = (totalTimeMillis / 60_000L).toInt()

    val averageSessionMillis: Long
        get() = if (launchCount > 0) totalTimeMillis / launchCount else totalTimeMillis

    val usedFractionOfLimit: Float?
        get() {
            val limit = dailyLimitMinutes?.takeIf { it > 0 } ?: return null
            return (totalTimeMillis.toFloat() / (limit * 60_000f)).coerceIn(0f, 1f)
        }

    val isOverLimit: Boolean
        get() {
            val limit = dailyLimitMinutes?.takeIf { it > 0 } ?: return false
            return totalTimeMillis >= limit * 60_000L
        }

    val isNearLimit: Boolean
        get() {
            val limit = dailyLimitMinutes?.takeIf { it > 0 } ?: return false
            return !isOverLimit && totalTimeMillis >= (limit * 60_000L * 0.85).toLong()
        }

    val remainingLimitMinutes: Int?
        get() {
            val limit = dailyLimitMinutes?.takeIf { it > 0 } ?: return null
            return (limit - totalMinutes).coerceAtLeast(0)
        }
}

data class DailyUsagePoint(
    val dateIso: String,
    val label: String,
    val totalMinutes: Int,
    val productiveMinutes: Int,
    val distractingMinutes: Int,
    val goalMinutes: Int,
    val subtitleDate: String = label
)

data class CategoryUsageSummary(
    val category: DetailedAppCategory,
    val totalMinutes: Int,
    val percentage: Int
)

data class CategoryTrendData(
    val labels: List<String>,
    val entertainmentMinutes: List<Int>,
    val socialMinutes: List<Int>,
    val productivityMinutes: List<Int>
)

data class DailyPatternRow(
    val dayLabel: String,
    val twoHourSlotMinutes: List<Int> // 9 slots: 6a, 8a, 10a, 12p, 2p, 4p, 6p, 8p, 10p
)

data class WellbeingInsight(
    val title: String,
    val body: String,
    val badge: String,
    val isPositive: Boolean
)

data class UsagePeriodSnapshot(
    val totalTimeMillis: Long,
    val productiveTimeMillis: Long,
    val distractingTimeMillis: Long,
    val apps: List<AppUsageItem>,
    val hourlyMinutes: List<Int> = List(24) { 0 },
    val screenPickups: Int = 0,
    val totalAppLaunches: Int = 0,
    val longestSessionMillis: Long = 0L,
    val longestSessionAppName: String? = null,
    val firstActivityMillis: Long = 0L,
    val lastActivityMillis: Long = 0L
) {
    val neutralTimeMillis: Long
        get() = (totalTimeMillis - productiveTimeMillis - distractingTimeMillis).coerceAtLeast(0L)

    val morningMinutes: Int
        get() = (5..11).sumOf { hourlyMinutes.getOrElse(it) { 0 } }

    val afternoonMinutes: Int
        get() = (12..16).sumOf { hourlyMinutes.getOrElse(it) { 0 } }

    val eveningMinutes: Int
        get() = (17..21).sumOf { hourlyMinutes.getOrElse(it) { 0 } }

    val lateNightMinutes: Int
        get() = ((22..23) + (0..4)).sumOf { hourlyMinutes.getOrElse(it) { 0 } }

    val peakHour: Int?
        get() {
            val maxVal = hourlyMinutes.maxOrNull() ?: 0
            return if (maxVal > 0) hourlyMinutes.indexOfFirst { it == maxVal } else null
        }

    val averageSessionSeconds: Int
        get() = if (totalAppLaunches > 0) ((totalTimeMillis / totalAppLaunches) / 1_000L).toInt() else 0
}

object MindfulScoreCalculator {
    fun calculate(
        totalMinutes: Int,
        goalMinutes: Int,
        productiveMinutes: Int,
        distractingMinutes: Int,
        lateNightMinutes: Int,
        focusMinutes: Int,
        hasUsageData: Boolean
    ): Pair<Int, String> {
        if (!hasUsageData && focusMinutes <= 0) {
            return 0 to "Ready to track"
        }
        var score = 70
        if (hasUsageData && totalMinutes > 0 && goalMinutes > 0) {
            val ratio = totalMinutes.toFloat() / goalMinutes.toFloat()
            score += when {
                ratio <= 0.75f -> 18
                ratio <= 1.0f -> 12
                ratio <= 1.25f -> -8
                else -> -20
            }
            val distShare = distractingMinutes.toFloat() / totalMinutes.toFloat()
            val prodShare = productiveMinutes.toFloat() / totalMinutes.toFloat()
            score += when {
                prodShare >= 0.35f -> 10
                distShare <= 0.25f -> 6
                distShare >= 0.60f -> -12
                else -> 0
            }
            if (lateNightMinutes >= 45) score -= 10
            else if (lateNightMinutes <= 10) score += 4
        }
        if (focusMinutes >= 25) score += 10
        else if (focusMinutes >= 10) score += 5

        val clamped = score.coerceIn(15, 100)
        val label = when {
            clamped >= 85 -> "Serene Balance"
            clamped >= 70 -> "Mindful Rhythm"
            clamped >= 50 -> "Steady Progress"
            else -> "Time to Unwind"
        }
        return clamped to label
    }
}

data class LevelInfo(
    val level: Int,
    val title: String,
    val totalXp: Int,
    val currentLevelBaseXp: Int,
    val nextLevelTargetXp: Int
) {
    val xpInCurrentLevel: Int get() = (totalXp - currentLevelBaseXp).coerceAtLeast(0)
    val xpSpanForLevel: Int get() = (nextLevelTargetXp - currentLevelBaseXp).coerceAtLeast(1)
    val progressFraction: Float get() = (xpInCurrentLevel.toFloat() / xpSpanForLevel.toFloat()).coerceIn(0f, 1f)
}

data class ConsistencyRating(
    val score: Int = 0,
    val completedDays: Int = 0,
    val eligibleDays: Int = 0,
    val missedCommitments: Int = 0,
    val trendPercentagePoints: Int = 0,
    val suggestion: String = "Your score appears after a tracked day."
)

object ConsistencyCalculator {
    fun calculate(
        rows: List<com.example.data.local.DailyUsageEntity>,
        plannedBreakDates: Set<String>,
        today: java.time.LocalDate
    ): ConsistencyRating {
        val windowStart = today.minusDays(13)
        val eligibleRows = rows.mapNotNull { row ->
            val date = runCatching { java.time.LocalDate.parse(row.dateIso) }.getOrNull()
                ?: return@mapNotNull null
            if (date < windowStart || date > today || row.totalMinutes <= 0 ||
                row.goalMinutes <= 0 || row.dateIso in plannedBreakDates
            ) {
                null
            } else {
                date to (row.totalMinutes <= row.goalMinutes)
            }
        }.toMap()
        val completed = eligibleRows.values.count { it }
        val eligible = eligibleRows.size
        val score = if (eligible > 0) (completed * 100f / eligible).roundToInt() else 0

        fun completionPercent(dates: Set<java.time.LocalDate>): Int? {
            val observed = eligibleRows.filterKeys { it in dates }.values
            return if (observed.isEmpty()) null
            else (observed.count { it } * 100f / observed.size).roundToInt()
        }

        fun dateRange(start: java.time.LocalDate, end: java.time.LocalDate): Set<java.time.LocalDate> =
            generateSequence(start) { date ->
                if (date < end) date.plusDays(1) else null
            }.toSet()

        val recentDates = dateRange(today.minusDays(6), today)
        val previousDates = dateRange(today.minusDays(13), today.minusDays(7))
        val trend = completionPercent(recentDates)?.let { recent ->
            completionPercent(previousDates)?.let { recent - it }
        } ?: 0
        val suggestion = when {
            eligible == 0 -> "Your score appears after a tracked day."
            score < 50 -> "Try choosing a daily screen-time goal that fits a typical day."
            score < 80 -> "A small, repeatable focus session can help build a steadier rhythm."
            else -> "Your rhythm is steady. Keep goals comfortable and sustainable."
        }

        return ConsistencyRating(
            score = score,
            completedDays = completed,
            eligibleDays = eligible,
            missedCommitments = eligible - completed,
            trendPercentagePoints = trend,
            suggestion = suggestion
        )
    }
}

object LevelCalculator {
    private val levelTitles = listOf(
        "Digital Sprout",
        "Calm Observer",
        "Mindful Walker",
        "Focus Seeker",
        "Habit Builder",
        "Screen Steward",
        "Serene Navigator",
        "Digital Explorer",
        "Balance Keeper",
        "Focus Artisan",
        "Zen Architect",
        "Mindful Master"
    )

    fun xpThresholdForLevel(level: Int): Int {
        if (level <= 1) return 0
        val earlyThresholds = intArrayOf(0, 0, 100, 225, 375, 550, 750, 975, 1200, 1500)
        if (level < earlyThresholds.size) return earlyThresholds[level]
        var total = earlyThresholds.last()
        for (lvl in earlyThresholds.size..level) {
            total += 300 + ((lvl - earlyThresholds.size) * 40)
        }
        return total
    }

    fun fromXp(totalXp: Int): LevelInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        while (safeXp >= xpThresholdForLevel(level + 1) && level < 50) {
            level++
        }
        val baseXp = xpThresholdForLevel(level)
        val nextXp = xpThresholdForLevel(level + 1)
        val title = levelTitles[(level - 1).coerceIn(0, levelTitles.lastIndex)]
        return LevelInfo(
            level = level,
            title = title,
            totalXp = safeXp,
            currentLevelBaseXp = baseXp,
            nextLevelTargetXp = nextXp
        )
    }
}

object AdaptiveGoalCalculator {
    private const val MIN_HISTORY_DAYS = 3
    private const val MIN_GOAL_MINUTES = 60
    private const val MAX_GOAL_MINUTES = 480
    private const val MAX_WEEKLY_CHANGE_MINUTES = 15

    fun nextGoalMinutes(currentGoalMinutes: Int, recentDailyMinutes: List<Int>): Int? {
        val activeDays = recentDailyMinutes.filter { it > 0 }
        if (activeDays.size < MIN_HISTORY_DAYS) return null

        val averageMinutes = activeDays.average()
        val idealGoal = ((averageMinutes * 0.9 / 15).roundToInt() * 15)
            .coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)
        val currentGoal = currentGoalMinutes.coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)
        val adjustedGoal = currentGoal +
            (idealGoal - currentGoal).coerceIn(-MAX_WEEKLY_CHANGE_MINUTES, MAX_WEEKLY_CHANGE_MINUTES)

        return adjustedGoal.takeIf { it != currentGoal }
    }
}
