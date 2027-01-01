package com.example.data.repository

import android.content.Intent
import com.example.data.blocker.AccessibilityBlockerHelper
import com.example.data.local.AchievementEntity
import com.example.data.local.AppCategoryOverrideEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.CustomDailyGoal
import com.example.data.local.DailyUsageEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.GamificationAwardEntity
import com.example.data.local.MindfulDao
import com.example.data.local.MindfulPreferences
import com.example.data.local.PlannedBreakEntity
import com.example.data.local.UserSettings
import com.example.data.local.XpTransactionEntity
import com.example.data.usage.UsageStatsDataSource
import com.example.domain.model.AccentPalette
import com.example.domain.model.AdaptiveGoalCalculator
import com.example.domain.model.AnalyticsCalculator
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.domain.model.CategoryTrendData
import com.example.domain.model.CategoryUsageSummary
import com.example.domain.model.CelebrationFrequency
import com.example.domain.model.ConsistencyCalculator
import com.example.domain.model.ConsistencyRating
import com.example.domain.model.DailyPatternRow
import com.example.domain.model.DailyUsagePoint
import com.example.domain.model.DetailedAppCategory
import com.example.domain.model.FocusSessionType
import com.example.domain.model.MotionIntensity
import com.example.domain.model.StatsPeriod
import com.example.domain.model.ThemePreference
import com.example.domain.model.UsagePeriodSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class StatisticsBundle(
    val periodLabel: String,
    val chartPoints: List<DailyUsagePoint>,
    val totalMinutes: Int,
    val averageDailyMinutes: Int,
    val productiveMinutes: Int,
    val neutralMinutes: Int,
    val distractingMinutes: Int,
    val goalsMetCount: Int,
    val totalDaysInPeriod: Int,
    val percentChangeVsPrevious: Int?,
    val apps: List<AppUsageItem>,
    val hasUsagePermission: Boolean,
    val screenPickups: Int = 0,
    val totalAppLaunches: Int = 0,
    val averageSessionSeconds: Int = 0,
    val longestSessionMinutes: Int = 0,
    val longestSessionAppName: String? = null,
    val hourlyMinutes: List<Int> = List(24) { 0 },
    val morningMinutes: Int = 0,
    val afternoonMinutes: Int = 0,
    val eveningMinutes: Int = 0,
    val lateNightMinutes: Int = 0,
    val peakHour: Int? = null,
    val firstActivityMillis: Long = 0L,
    val lastActivityMillis: Long = 0L,
    val mindfulScore: Int = 0,
    val mindfulScoreLabel: String = "Ready to track",
    val insights: List<com.example.domain.model.WellbeingInsight> = emptyList(),
    val previousPeriodMinutes: Int = 0,
    val deltaMinutes: Int? = null,
    val productivePercent: Int = 0,
    val categorySummaries: List<CategoryUsageSummary> = emptyList(),
    val categoryTrends: CategoryTrendData = CategoryTrendData(emptyList(), emptyList(), emptyList(), emptyList()),
    val dailyPatternRows: List<DailyPatternRow> = emptyList(),
    val categoryInsight: String = ""
)

@Singleton
class MindfulRepository @Inject constructor(
    private val dao: MindfulDao,
    private val preferences: MindfulPreferences,
    private val usageStatsDataSource: UsageStatsDataSource,
    private val accessibilityBlockerHelper: AccessibilityBlockerHelper
) {
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow
    val totalXpFlow: Flow<Int> = dao.observeTotalXp()
    val challengesFlow: Flow<List<ChallengeEntity>> = dao.observeChallenges()
    val customDailyGoalsFlow: Flow<List<CustomDailyGoal>> = preferences.customDailyGoalsFlow
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val focusSessionsFlow: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val totalFocusMinutesFlow: Flow<Int> = dao.observeTotalFocusMinutes()
    val goalsMetCountFlow: Flow<Int> = dao.observeGoalsMetCount()
    val recentDailyUsageFlow: Flow<List<DailyUsageEntity>> = dao.observeRecentDailyUsage(60)
    val appOverridesFlow: Flow<List<AppCategoryOverrideEntity>> = dao.observeAppOverrides()
    val recentXpTransactionsFlow: Flow<List<XpTransactionEntity>> = dao.observeRecentXpTransactions()
    val plannedBreaksFlow: Flow<List<PlannedBreakEntity>> = dao.observePlannedBreaks()
    val consistencyFlow: Flow<ConsistencyRating> = combine(
        recentDailyUsageFlow,
        plannedBreaksFlow
    ) { rows, breaks ->
        ConsistencyCalculator.calculate(
            rows = rows,
            plannedBreakDates = breaks.mapTo(mutableSetOf()) { it.dateIso },
            today = LocalDate.now()
        )
    }

    private val _todaySnapshot = MutableStateFlow(UsagePeriodSnapshot(0L, 0L, 0L, emptyList()))
    val todaySnapshot: StateFlow<UsagePeriodSnapshot> = _todaySnapshot.asStateFlow()

    private val _hasUsagePermission = MutableStateFlow(usageStatsDataSource.hasUsageStatsPermission())
    val hasUsagePermission: StateFlow<Boolean> = _hasUsagePermission.asStateFlow()

    private val _isAccessibilityEnabled = MutableStateFlow(accessibilityBlockerHelper.isAccessibilityServiceEnabled())
    val isAccessibilityEnabled: StateFlow<Boolean> = _isAccessibilityEnabled.asStateFlow()

    private val _weeklyComparisonPercent = MutableStateFlow<Int?>(null)
    val weeklyComparisonPercent: StateFlow<Int?> = _weeklyComparisonPercent.asStateFlow()

    private val _weeklyWellbeingRecap = MutableStateFlow<AnalyticsCalculator.WeeklyWellbeingRecap?>(null)
    val weeklyWellbeingRecap: StateFlow<AnalyticsCalculator.WeeklyWellbeingRecap?> = _weeklyWellbeingRecap.asStateFlow()

    private val _newlyUnlockedBanner = MutableStateFlow<String?>(null)
    val newlyUnlockedBanner: StateFlow<String?> = _newlyUnlockedBanner.asStateFlow()

    private val _lastSyncedAtMillis = MutableStateFlow(0L)
    val lastSyncedAtMillis: StateFlow<Long> = _lastSyncedAtMillis.asStateFlow()

    val todayFocusMinutesFlow: Flow<Int> = combine(
        focusSessionsFlow,
        _lastSyncedAtMillis
    ) { sessions, _ ->
        val todayStartMillis = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        sessions
            .filter { it.completed && it.completedAtMillis >= todayStartMillis }
            .sumOf { it.completedMinutes }
    }

    private val syncMutex = Mutex()

    fun checkPermission(): Boolean {
        val granted = usageStatsDataSource.hasUsageStatsPermission()
        _hasUsagePermission.value = granted
        _isAccessibilityEnabled.value = accessibilityBlockerHelper.isAccessibilityServiceEnabled()
        return granted
    }

    fun checkAccessibilityEnabled(): Boolean {
        val enabled = accessibilityBlockerHelper.isAccessibilityServiceEnabled()
        _isAccessibilityEnabled.value = enabled
        return enabled
    }

    fun createUsageAccessIntent(): Intent = usageStatsDataSource.createUsageAccessSettingsIntent()

    fun createAccessibilitySettingsIntent(): Intent =
        accessibilityBlockerHelper.createAccessibilitySettingsIntent()

    fun dismissBanner() {
        _newlyUnlockedBanner.value = null
    }

    suspend fun initializeAndSync() = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            initializeAndSyncLocked()
        }
    }

    private suspend fun initializeAndSyncLocked() {
        ensureAchievementsSeeded()
        val settings = preferences.getSettingsSync()
        val granted = checkPermission()
        val overridesMap = dao.getAppOverridesSync().associateBy { it.packageName }
        val today = LocalDate.now()
        val existingUsageByDate = dao.getDailyUsageBetween(
            today.minusDays(20).toString(),
            today.toString()
        ).associateBy { it.dateIso }

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)
        val prevWeekStart = weekStart.minusWeeks(1)
        val prevWeekEnd = prevWeekStart.plusDays(6)
        val weekHourlyTotals = IntArray(24)

        if (granted) {
            val entitiesToSave = mutableListOf<DailyUsageEntity>()
            var latestTodaySnapshot = UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
            val nowMillis = System.currentTimeMillis()

            // Sync 21 days so both the current calendar week and full previous calendar week are always populated
            for (daysAgo in 20 downTo 0) {
                val date = today.minusDays(daysAgo.toLong())
                val snap = usageStatsDataSource.queryDaySnapshot(date, overridesMap)
                if (daysAgo == 0) {
                    latestTodaySnapshot = snap
                }
                if (!date.isBefore(weekStart) && !date.isAfter(today)) {
                    for (hr in 0..23) {
                        weekHourlyTotals[hr] += snap.hourlyMinutes.getOrElse(hr) { 0 }
                    }
                }
                val totalMins = (snap.totalTimeMillis / 60_000L).toInt()
                val prodMins = (snap.productiveTimeMillis / 60_000L).toInt()
                val distMins = (snap.distractingTimeMillis / 60_000L).toInt()
                val goalMinutes = if (date == today) {
                    settings.dailyGoalMinutes
                } else {
                    existingUsageByDate[date.toString()]?.goalMinutes
                        ?.takeIf { it > 0 } ?: settings.dailyGoalMinutes
                }
                val socialLimitMinutes = if (date == today) {
                    settings.socialLimitMinutes
                } else {
                    existingUsageByDate[date.toString()]?.socialLimitMinutes
                        ?.takeIf { it > 0 } ?: settings.socialLimitMinutes
                }
                val goalMet = totalMins in 1..goalMinutes
                if (totalMins > 0 || daysAgo == 0) {
                    entitiesToSave.add(
                        DailyUsageEntity(
                            dateIso = date.toString(),
                            totalMinutes = totalMins,
                            productiveMinutes = prodMins,
                            distractingMinutes = distMins,
                            goalMinutes = goalMinutes,
                            goalMet = goalMet,
                            lastSyncedAtMillis = nowMillis,
                            socialLimitMinutes = socialLimitMinutes
                        )
                    )
                }
            }
            if (entitiesToSave.isNotEmpty()) {
                dao.upsertAllDailyUsage(entitiesToSave)
            }
            if (settings.adaptiveGoalsEnabled) {
                val lastUpdate = runCatching {
                    LocalDate.parse(settings.lastAdaptiveGoalUpdateDateIso)
                }.getOrNull()
                val isDue = lastUpdate == null || !lastUpdate.plusDays(7).isAfter(today)
                if (isDue) {
                    val recentUsage = entitiesToSave
                        .filter { it.dateIso >= today.minusDays(7).toString() && it.dateIso < today.toString() }
                        .map { it.totalMinutes }
                    val nextGoal = AdaptiveGoalCalculator.nextGoalMinutes(
                        currentGoalMinutes = settings.dailyGoalMinutes,
                        recentDailyMinutes = recentUsage
                    )
                    if (recentUsage.count { it > 0 } >= 3) {
                        if (nextGoal != null) {
                            preferences.setDailyGoalMinutes(nextGoal)
                            dao.recalculateDailyGoal(today.toString(), nextGoal)
                        }
                        preferences.markAdaptiveGoalUpdated(today.toString())
                    }
                }
            }
            _todaySnapshot.value = latestTodaySnapshot

            // Unified like-for-like calendar week comparison (identical to Statistics -> Week)
            val prevComparisonEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
                currentStart = weekStart,
                currentEnd = weekEnd,
                previousStart = prevWeekStart,
                previousFullEnd = prevWeekEnd,
                today = today,
                offsetPeriods = 0
            )
            val thisWeekRows = dao.getDailyUsageBetween(weekStart.toString(), today.toString())
            val thisWeekSum = thisWeekRows.sumOf { it.totalMinutes }
            val prevWeekSum = dao.getDailyUsageBetween(prevWeekStart.toString(), prevComparisonEnd.toString())
                .sumOf { it.totalMinutes }
            _weeklyComparisonPercent.value = AnalyticsCalculator
                .computePeriodComparison(thisWeekSum, prevWeekSum)
                .percentChange

            evaluateStreak(today, preferences.getSettingsSync())

            val updatedAfterStreak = preferences.getSettingsSync()
            val weekPeakHour = weekHourlyTotals.withIndex()
                .maxByOrNull { it.value }
                ?.takeIf { it.value > 0 }
                ?.index
            _weeklyWellbeingRecap.value = AnalyticsCalculator.buildWeeklyWellbeingRecap(
                today = today,
                weekStart = weekStart,
                weekRows = thisWeekRows,
                previousWeekTotalMinutes = prevWeekSum,
                peakHour = weekPeakHour,
                dailyGoalMinutes = updatedAfterStreak.dailyGoalMinutes,
                currentStreak = updatedAfterStreak.currentStreak,
                streakFreezeCount = updatedAfterStreak.streakFreezeCount
            )
        } else {
            _todaySnapshot.value = UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
            _weeklyComparisonPercent.value = null
            _weeklyWellbeingRecap.value = AnalyticsCalculator.buildWeeklyWellbeingRecap(
                today = today,
                weekStart = weekStart,
                weekRows = emptyList(),
                previousWeekTotalMinutes = 0,
                peakHour = null,
                dailyGoalMinutes = settings.dailyGoalMinutes,
                currentStreak = settings.currentStreak,
                streakFreezeCount = settings.streakFreezeCount
            )
        }

        val latestSettings = preferences.getSettingsSync()
        refreshChallenges(latestSettings, today)
        evaluateAchievements(latestSettings)
        _lastSyncedAtMillis.value = System.currentTimeMillis()
    }

    suspend fun loadStatistics(period: StatsPeriod, offsetPeriods: Int): StatisticsBundle = withContext(Dispatchers.IO) {
        val granted = checkPermission()
        val settings = preferences.getSettingsSync()
        val overridesMap = dao.getAppOverridesSync().associateBy { it.packageName }
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

        when (period) {
            StatsPeriod.DAY -> {
                val targetDate = today.plusDays(offsetPeriods.toLong())
                val snap = if (granted) usageStatsDataSource.queryDaySnapshot(targetDate, overridesMap)
                else UsagePeriodSnapshot(0L, 0L, 0L, emptyList())

                if (granted && targetDate == today) {
                    _todaySnapshot.value = snap
                }

                val prevDate = targetDate.minusDays(1)
                val prevSnap = if (granted) usageStatsDataSource.queryDaySnapshot(prevDate, overridesMap)
                else UsagePeriodSnapshot(0L, 0L, 0L, emptyList())

                val dayStartMillis = targetDate.atStartOfDay(zone).toInstant().toEpochMilli()
                val dayEndMillis = targetDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val periodFocusMins = dao.getCompletedFocusMinutesBetween(dayStartMillis, dayEndMillis)

                val blockLabels = listOf("12a", "4a", "8a", "12p", "4p", "8p")
                val points = blockLabels.mapIndexed { blockIdx, label ->
                    val startHr = blockIdx * 4
                    val mins = (startHr until startHr + 4).sumOf { snap.hourlyMinutes.getOrElse(it) { 0 } }
                    DailyUsagePoint(
                        dateIso = "${targetDate}_$blockIdx",
                        label = label,
                        totalMinutes = mins,
                        productiveMinutes = 0,
                        distractingMinutes = 0,
                        goalMinutes = (settings.dailyGoalMinutes / 6).coerceAtLeast(15),
                        subtitleDate = "${targetDate.format(shortDateFormatter)} • $label"
                    )
                }

                val totalMins = (snap.totalTimeMillis / 60_000L).toInt()
                val prodMins = (snap.productiveTimeMillis / 60_000L).toInt()
                val distMins = (snap.distractingTimeMillis / 60_000L).toInt()
                val neutMins = (totalMins - prodMins - distMins).coerceAtLeast(0)
                val prevMins = (prevSnap.totalTimeMillis / 60_000L).toInt()
                val comparison = AnalyticsCalculator.computePeriodComparison(totalMins, prevMins)
                val prodPct = if (totalMins > 0) ((prodMins * 100.0) / totalMins).roundToInt().coerceIn(0, 100) else 0
                val label = when {
                    targetDate == today -> "Today, ${targetDate.format(shortDateFormatter)}"
                    targetDate == today.minusDays(1) -> "Yesterday, ${targetDate.format(shortDateFormatter)}"
                    else -> targetDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
                }
                val (score, scoreLabel) = com.example.domain.model.MindfulScoreCalculator.calculate(
                    totalMinutes = totalMins,
                    goalMinutes = settings.dailyGoalMinutes,
                    productiveMinutes = prodMins,
                    distractingMinutes = distMins,
                    lateNightMinutes = snap.lateNightMinutes,
                    focusMinutes = periodFocusMins,
                    hasUsageData = granted && totalMins > 0
                )
                val catSummaries = AnalyticsCalculator.buildCategorySummaries(snap.apps)
                val catTrends = buildProportionalCategoryTrends(points, catSummaries)
                val weekStartForHeatmap = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val heatmapRows = buildDailyPatternRows(weekStartForHeatmap, today, granted, overridesMap, emptyMap())

                StatisticsBundle(
                    periodLabel = label,
                    chartPoints = points,
                    totalMinutes = totalMins,
                    averageDailyMinutes = totalMins,
                    productiveMinutes = prodMins,
                    neutralMinutes = neutMins,
                    distractingMinutes = distMins,
                    goalsMetCount = if (granted && totalMins in 1..settings.dailyGoalMinutes) 1 else 0,
                    totalDaysInPeriod = 1,
                    percentChangeVsPrevious = comparison.percentChange,
                    apps = snap.apps,
                    hasUsagePermission = granted,
                    screenPickups = snap.screenPickups,
                    totalAppLaunches = snap.totalAppLaunches,
                    averageSessionSeconds = snap.averageSessionSeconds,
                    longestSessionMinutes = (snap.longestSessionMillis / 60_000L).toInt(),
                    longestSessionAppName = snap.longestSessionAppName,
                    hourlyMinutes = snap.hourlyMinutes,
                    morningMinutes = snap.morningMinutes,
                    afternoonMinutes = snap.afternoonMinutes,
                    eveningMinutes = snap.eveningMinutes,
                    lateNightMinutes = snap.lateNightMinutes,
                    peakHour = snap.peakHour,
                    firstActivityMillis = snap.firstActivityMillis,
                    lastActivityMillis = snap.lastActivityMillis,
                    mindfulScore = score,
                    mindfulScoreLabel = scoreLabel,
                    insights = buildWellbeingInsights(snap, settings.dailyGoalMinutes, periodFocusMins, comparison.percentChange),
                    previousPeriodMinutes = prevMins,
                    deltaMinutes = comparison.deltaMinutes,
                    productivePercent = prodPct,
                    categorySummaries = catSummaries,
                    categoryTrends = catTrends,
                    dailyPatternRows = heatmapRows,
                    categoryInsight = buildCategoryInsight(catSummaries, totalMins)
                )
            }

            StatsPeriod.WEEK -> {
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .plusWeeks(offsetPeriods.toLong())
                val weekEnd = weekStart.plusDays(6)

                val points = mutableListOf<DailyUsagePoint>()
                val daySnapshots = mutableMapOf<LocalDate, UsagePeriodSnapshot>()
                val entTrend = mutableListOf<Int>()
                val socTrend = mutableListOf<Int>()
                val prodTrend = mutableListOf<Int>()
                var goalsMet = 0
                var activeDays = 0
                var usedStoredFallback = false

                for (i in 0..6) {
                    val date = weekStart.plusDays(i.toLong())
                    val stored = if (granted) {
                        dao.getDailyUsageBetween(date.toString(), date.toString()).firstOrNull()
                    } else null
                    val daySnap = if (granted && !date.isAfter(today)) {
                        usageStatsDataSource.queryDaySnapshot(date, overridesMap).also {
                            daySnapshots[date] = it
                            if (date == today) {
                                _todaySnapshot.value = it
                            }
                        }
                    } else null

                    val snapTotalMins = daySnap?.let { (it.totalTimeMillis / 60_000L).toInt() } ?: 0
                    val useStored = granted && daySnap != null && snapTotalMins == 0 && (stored?.totalMinutes ?: 0) > 0
                    if (useStored) usedStoredFallback = true

                    val mins = when {
                        !granted -> 0
                        useStored -> stored!!.totalMinutes
                        daySnap != null -> snapTotalMins
                        else -> 0
                    }
                    val prod = when {
                        !granted -> 0
                        useStored -> stored!!.productiveMinutes
                        daySnap != null -> (daySnap.productiveTimeMillis / 60_000L).toInt()
                        else -> 0
                    }
                    val dist = when {
                        !granted -> 0
                        useStored -> stored!!.distractingMinutes
                        daySnap != null -> (daySnap.distractingTimeMillis / 60_000L).toInt()
                        else -> 0
                    }
                    if (mins > 0) {
                        activeDays++
                        if (mins <= settings.dailyGoalMinutes) goalsMet++
                    }
                    val dayEnt = daySnap?.apps
                        ?.filter { it.detailedCategory == DetailedAppCategory.ENTERTAINMENT }
                        ?.sumOf { it.totalTimeMillis }
                        ?.let { (it / 60_000L).toInt() } ?: 0
                    val daySoc = daySnap?.apps
                        ?.filter { it.detailedCategory == DetailedAppCategory.SOCIAL }
                        ?.sumOf { it.totalTimeMillis }
                        ?.let { (it / 60_000L).toInt() } ?: 0
                    val dayProdCat = daySnap?.apps
                        ?.filter { it.detailedCategory == DetailedAppCategory.PRODUCTIVITY }
                        ?.sumOf { it.totalTimeMillis }
                        ?.let { (it / 60_000L).toInt() } ?: prod
                    entTrend.add(dayEnt)
                    socTrend.add(daySoc)
                    prodTrend.add(dayProdCat)

                    points.add(
                        DailyUsagePoint(
                            dateIso = date.toString(),
                            label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                            totalMinutes = mins,
                            productiveMinutes = prod,
                            distractingMinutes = dist,
                            goalMinutes = settings.dailyGoalMinutes,
                            subtitleDate = date.format(shortDateFormatter)
                        )
                    )
                }

                // Merge the exact 7 daily snapshots so bar totals, top apps, categories, pickups, and hourly rhythm share one source of truth
                val weekAppsSnap = if (granted && daySnapshots.isNotEmpty()) {
                    usageStatsDataSource.mergeSnapshots(daySnapshots.values.toList(), overridesMap)
                } else {
                    UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
                }

                val totalMins = if (!usedStoredFallback && weekAppsSnap.totalTimeMillis > 0L) {
                    (weekAppsSnap.totalTimeMillis / 60_000L).toInt()
                } else {
                    points.sumOf { it.totalMinutes }
                }
                val prodMins = if (!usedStoredFallback && weekAppsSnap.totalTimeMillis > 0L) {
                    (weekAppsSnap.productiveTimeMillis / 60_000L).toInt()
                } else {
                    points.sumOf { it.productiveMinutes }
                }
                val distMins = if (!usedStoredFallback && weekAppsSnap.totalTimeMillis > 0L) {
                    (weekAppsSnap.distractingTimeMillis / 60_000L).toInt()
                } else {
                    points.sumOf { it.distractingMinutes }
                }
                val neutMins = (totalMins - prodMins - distMins).coerceAtLeast(0)

                val prevWeekStart = weekStart.minusWeeks(1)
                val prevWeekEnd = weekEnd.minusWeeks(1)
                val prevComparisonEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
                    currentStart = weekStart,
                    currentEnd = weekEnd,
                    previousStart = prevWeekStart,
                    previousFullEnd = prevWeekEnd,
                    today = today,
                    offsetPeriods = offsetPeriods
                )
                val prevTotalMins = if (granted) {
                    dao.getDailyUsageBetween(prevWeekStart.toString(), prevComparisonEnd.toString())
                        .sumOf { it.totalMinutes }
                } else 0
                val comparison = AnalyticsCalculator.computePeriodComparison(totalMins, prevTotalMins)
                if (granted && offsetPeriods == 0) {
                    _weeklyComparisonPercent.value = comparison.percentChange
                }
                val prodPct = if (totalMins > 0) ((prodMins * 100.0) / totalMins).roundToInt().coerceIn(0, 100) else 0

                val weekStartMillis = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()
                val weekEndMillis = weekEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val periodFocusMins = dao.getCompletedFocusMinutesBetween(weekStartMillis, weekEndMillis)
                val scoreFocusMins = if (activeDays > 0) {
                    (periodFocusMins / activeDays).coerceAtLeast(if (periodFocusMins >= 25) 10 else 0)
                } else periodFocusMins

                val avgMins = if (activeDays > 0) totalMins / activeDays else 0
                val periodLabel = "${weekStart.format(shortDateFormatter)} – ${weekEnd.format(shortDateFormatter)}"
                val (score, scoreLabel) = com.example.domain.model.MindfulScoreCalculator.calculate(
                    totalMinutes = avgMins,
                    goalMinutes = settings.dailyGoalMinutes,
                    productiveMinutes = if (activeDays > 0) prodMins / activeDays else 0,
                    distractingMinutes = if (activeDays > 0) distMins / activeDays else 0,
                    lateNightMinutes = if (activeDays > 0) weekAppsSnap.lateNightMinutes / activeDays else 0,
                    focusMinutes = scoreFocusMins,
                    hasUsageData = granted && totalMins > 0
                )
                val catSummaries = AnalyticsCalculator.buildCategorySummaries(weekAppsSnap.apps)
                val catTrends = CategoryTrendData(
                    labels = points.map { it.label },
                    entertainmentMinutes = entTrend,
                    socialMinutes = socTrend,
                    productivityMinutes = prodTrend
                )
                val heatmapRows = buildDailyPatternRows(weekStart, today, granted, overridesMap, daySnapshots)
                val effectiveDays = AnalyticsCalculator.effectiveDaysInPeriod(weekStart, weekEnd, today, offsetPeriods)

                StatisticsBundle(
                    periodLabel = periodLabel,
                    chartPoints = points,
                    totalMinutes = totalMins,
                    averageDailyMinutes = avgMins,
                    productiveMinutes = prodMins,
                    neutralMinutes = neutMins,
                    distractingMinutes = distMins,
                    goalsMetCount = goalsMet,
                    totalDaysInPeriod = effectiveDays,
                    percentChangeVsPrevious = comparison.percentChange,
                    apps = weekAppsSnap.apps,
                    hasUsagePermission = granted,
                    screenPickups = weekAppsSnap.screenPickups,
                    totalAppLaunches = weekAppsSnap.totalAppLaunches,
                    averageSessionSeconds = weekAppsSnap.averageSessionSeconds,
                    longestSessionMinutes = (weekAppsSnap.longestSessionMillis / 60_000L).toInt(),
                    longestSessionAppName = weekAppsSnap.longestSessionAppName,
                    hourlyMinutes = weekAppsSnap.hourlyMinutes,
                    morningMinutes = weekAppsSnap.morningMinutes,
                    afternoonMinutes = weekAppsSnap.afternoonMinutes,
                    eveningMinutes = weekAppsSnap.eveningMinutes,
                    lateNightMinutes = weekAppsSnap.lateNightMinutes,
                    peakHour = weekAppsSnap.peakHour,
                    firstActivityMillis = weekAppsSnap.firstActivityMillis,
                    lastActivityMillis = weekAppsSnap.lastActivityMillis,
                    mindfulScore = score,
                    mindfulScoreLabel = scoreLabel,
                    insights = buildWellbeingInsights(weekAppsSnap, settings.dailyGoalMinutes, periodFocusMins, comparison.percentChange),
                    previousPeriodMinutes = prevTotalMins,
                    deltaMinutes = comparison.deltaMinutes,
                    productivePercent = prodPct,
                    categorySummaries = catSummaries,
                    categoryTrends = catTrends,
                    dailyPatternRows = heatmapRows,
                    categoryInsight = buildCategoryInsight(catSummaries, totalMins)
                )
            }

            StatsPeriod.MONTH -> {
                val targetMonthStart = today.withDayOfMonth(1).plusMonths(offsetPeriods.toLong())
                val targetMonthEnd = targetMonthStart.withDayOfMonth(targetMonthStart.lengthOfMonth())
                val rows = if (granted) {
                    dao.getDailyUsageBetween(targetMonthStart.toString(), targetMonthEnd.toString())
                } else emptyList()
                val rowsByDate = rows.associateBy { it.dateIso }

                val points = mutableListOf<DailyUsagePoint>()
                var bucketStart = targetMonthStart
                var weekIdx = 1
                var totalMins = 0
                var prodMinsSum = 0
                var distMinsSum = 0
                var goalsMet = 0
                var activeDays = 0

                while (!bucketStart.isAfter(targetMonthEnd)) {
                    val bucketEnd = minOf(bucketStart.plusDays(6), targetMonthEnd)
                    var bucketSum = 0
                    var bucketProd = 0
                    var bucketDist = 0
                    var bucketActiveDays = 0
                    var cursor = bucketStart
                    while (!cursor.isAfter(bucketEnd)) {
                        val row = rowsByDate[cursor.toString()]
                        val mins = row?.totalMinutes ?: 0
                        if (mins > 0) {
                            activeDays++
                            bucketActiveDays++
                            if (mins <= settings.dailyGoalMinutes) goalsMet++
                        }
                        bucketSum += mins
                        bucketProd += row?.productiveMinutes ?: 0
                        bucketDist += row?.distractingMinutes ?: 0
                        cursor = cursor.plusDays(1)
                    }
                    totalMins += bucketSum
                    prodMinsSum += bucketProd
                    distMinsSum += bucketDist
                    val divisor = bucketActiveDays.coerceAtLeast(1)
                    points.add(
                        DailyUsagePoint(
                            dateIso = "${targetMonthStart}_w$weekIdx",
                            label = "W$weekIdx",
                            totalMinutes = if (bucketActiveDays > 0) bucketSum / divisor else 0,
                            productiveMinutes = if (bucketActiveDays > 0) bucketProd / divisor else 0,
                            distractingMinutes = if (bucketActiveDays > 0) bucketDist / divisor else 0,
                            goalMinutes = settings.dailyGoalMinutes,
                            subtitleDate = "${bucketStart.format(shortDateFormatter)} – ${bucketEnd.format(shortDateFormatter)}"
                        )
                    )
                    bucketStart = bucketEnd.plusDays(1)
                    weekIdx++
                }

                val rangeStartMillis = targetMonthStart.atStartOfDay(zone).toInstant().toEpochMilli()
                val monthFullEndMillis = targetMonthEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val rangeEndMillis = minOf(monthFullEndMillis, System.currentTimeMillis())
                val monthAppsSnap = if (granted && rangeEndMillis > rangeStartMillis) {
                    usageStatsDataSource.queryUsageSnapshot(rangeStartMillis, rangeEndMillis, overridesMap)
                } else {
                    UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
                }
                if (granted && totalMins == 0 && monthAppsSnap.totalTimeMillis > 0L) {
                    totalMins = (monthAppsSnap.totalTimeMillis / 60_000L).toInt()
                }

                val prevMonthStart = targetMonthStart.minusMonths(1)
                val prevMonthEnd = prevMonthStart.withDayOfMonth(prevMonthStart.lengthOfMonth())
                val prevComparisonEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
                    currentStart = targetMonthStart,
                    currentEnd = targetMonthEnd,
                    previousStart = prevMonthStart,
                    previousFullEnd = prevMonthEnd,
                    today = today,
                    offsetPeriods = offsetPeriods
                )
                val prevTotalMins = if (granted) {
                    dao.getDailyUsageBetween(prevMonthStart.toString(), prevComparisonEnd.toString())
                        .sumOf { it.totalMinutes }
                } else 0
                val comparison = AnalyticsCalculator.computePeriodComparison(totalMins, prevTotalMins)

                val periodFocusMins = dao.getCompletedFocusMinutesBetween(rangeStartMillis, monthFullEndMillis)
                val scoreFocusMins = if (activeDays > 0) {
                    (periodFocusMins / activeDays).coerceAtLeast(if (periodFocusMins >= 25) 10 else 0)
                } else periodFocusMins

                val periodLabel = targetMonthStart.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                val avgMins = if (activeDays > 0) totalMins / activeDays else 0
                val prodTotal = prodMinsSum.takeIf { it > 0 } ?: (monthAppsSnap.productiveTimeMillis / 60_000L).toInt()
                val distTotal = distMinsSum.takeIf { it > 0 } ?: (monthAppsSnap.distractingTimeMillis / 60_000L).toInt()
                val neutTotal = (totalMins - prodTotal - distTotal).coerceAtLeast(0)
                val prodPct = if (totalMins > 0) ((prodTotal * 100.0) / totalMins).roundToInt().coerceIn(0, 100) else 0
                val (score, scoreLabel) = com.example.domain.model.MindfulScoreCalculator.calculate(
                    totalMinutes = avgMins,
                    goalMinutes = settings.dailyGoalMinutes,
                    productiveMinutes = if (activeDays > 0) prodTotal / activeDays else 0,
                    distractingMinutes = if (activeDays > 0) distTotal / activeDays else 0,
                    lateNightMinutes = 0,
                    focusMinutes = scoreFocusMins,
                    hasUsageData = granted && totalMins > 0
                )
                val catSummaries = AnalyticsCalculator.buildCategorySummaries(monthAppsSnap.apps)
                val catTrends = buildProportionalCategoryTrends(points, catSummaries)
                val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val heatmapRows = buildDailyPatternRows(currentWeekStart, today, granted, overridesMap, emptyMap())
                val effectiveDays = AnalyticsCalculator.effectiveDaysInPeriod(
                    targetMonthStart, targetMonthEnd, today, offsetPeriods
                )

                StatisticsBundle(
                    periodLabel = periodLabel,
                    chartPoints = points,
                    totalMinutes = totalMins,
                    averageDailyMinutes = avgMins,
                    productiveMinutes = prodTotal,
                    neutralMinutes = neutTotal,
                    distractingMinutes = distTotal,
                    goalsMetCount = goalsMet,
                    totalDaysInPeriod = effectiveDays,
                    percentChangeVsPrevious = comparison.percentChange,
                    apps = monthAppsSnap.apps,
                    hasUsagePermission = granted,
                    screenPickups = monthAppsSnap.screenPickups,
                    totalAppLaunches = monthAppsSnap.totalAppLaunches,
                    averageSessionSeconds = monthAppsSnap.averageSessionSeconds,
                    longestSessionMinutes = (monthAppsSnap.longestSessionMillis / 60_000L).toInt(),
                    longestSessionAppName = monthAppsSnap.longestSessionAppName,
                    hourlyMinutes = monthAppsSnap.hourlyMinutes,
                    morningMinutes = monthAppsSnap.morningMinutes,
                    afternoonMinutes = monthAppsSnap.afternoonMinutes,
                    eveningMinutes = monthAppsSnap.eveningMinutes,
                    lateNightMinutes = monthAppsSnap.lateNightMinutes,
                    peakHour = monthAppsSnap.peakHour,
                    firstActivityMillis = monthAppsSnap.firstActivityMillis,
                    lastActivityMillis = monthAppsSnap.lastActivityMillis,
                    mindfulScore = score,
                    mindfulScoreLabel = scoreLabel,
                    insights = buildWellbeingInsights(monthAppsSnap, settings.dailyGoalMinutes, periodFocusMins, comparison.percentChange),
                    previousPeriodMinutes = prevTotalMins,
                    deltaMinutes = comparison.deltaMinutes,
                    productivePercent = prodPct,
                    categorySummaries = catSummaries,
                    categoryTrends = catTrends,
                    dailyPatternRows = heatmapRows,
                    categoryInsight = buildCategoryInsight(catSummaries, totalMins)
                )
            }

            StatsPeriod.YEAR -> {
                val targetYear = today.year + offsetPeriods
                val yearStart = LocalDate.of(targetYear, 1, 1)
                val yearEnd = LocalDate.of(targetYear, 12, 31)
                val rows = if (granted) {
                    dao.getDailyUsageBetween(yearStart.toString(), yearEnd.toString())
                } else emptyList()
                val rowsByMonth = rows.groupBy {
                    runCatching { LocalDate.parse(it.dateIso).monthValue }.getOrDefault(1)
                }

                var totalMins = 0
                var prodMinsSum = 0
                var distMinsSum = 0
                var goalsMet = 0
                var activeDays = 0

                val points = (1..12).map { monthVal ->
                    val monthDate = LocalDate.of(targetYear, monthVal, 1)
                    val monthRows = rowsByMonth[monthVal].orEmpty()
                    val monthSum = monthRows.sumOf { it.totalMinutes }
                    val monthProd = monthRows.sumOf { it.productiveMinutes }
                    val monthDist = monthRows.sumOf { it.distractingMinutes }
                    val monthActive = monthRows.count { it.totalMinutes > 0 }
                    val monthGoals = monthRows.count { it.totalMinutes in 1..settings.dailyGoalMinutes }
                    totalMins += monthSum
                    prodMinsSum += monthProd
                    distMinsSum += monthDist
                    activeDays += monthActive
                    goalsMet += monthGoals
                    val avgForMonth = if (monthActive > 0) monthSum / monthActive else 0
                    val shortMonth = monthDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
                    DailyUsagePoint(
                        dateIso = "${targetYear}_m$monthVal",
                        label = shortMonth,
                        totalMinutes = avgForMonth,
                        productiveMinutes = if (monthActive > 0) monthProd / monthActive else 0,
                        distractingMinutes = if (monthActive > 0) monthDist / monthActive else 0,
                        goalMinutes = settings.dailyGoalMinutes,
                        subtitleDate = "$shortMonth $targetYear"
                    )
                }

                val rangeStartMillis = yearStart.atStartOfDay(zone).toInstant().toEpochMilli()
                val yearFullEndMillis = yearEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val rangeEndMillis = minOf(yearFullEndMillis, System.currentTimeMillis())
                val yearAppsSnap = if (granted && rangeEndMillis > rangeStartMillis) {
                    usageStatsDataSource.queryUsageSnapshot(rangeStartMillis, rangeEndMillis, overridesMap)
                } else {
                    UsagePeriodSnapshot(0L, 0L, 0L, emptyList())
                }
                if (granted && totalMins == 0 && yearAppsSnap.totalTimeMillis > 0L) {
                    totalMins = (yearAppsSnap.totalTimeMillis / 60_000L).toInt()
                }

                val prevYearStart = LocalDate.of(targetYear - 1, 1, 1)
                val prevYearEnd = LocalDate.of(targetYear - 1, 12, 31)
                val prevComparisonEnd = AnalyticsCalculator.previousPeriodComparisonEnd(
                    currentStart = yearStart,
                    currentEnd = yearEnd,
                    previousStart = prevYearStart,
                    previousFullEnd = prevYearEnd,
                    today = today,
                    offsetPeriods = offsetPeriods
                )
                val prevTotalMins = if (granted) {
                    dao.getDailyUsageBetween(prevYearStart.toString(), prevComparisonEnd.toString())
                        .sumOf { it.totalMinutes }
                } else 0
                val comparison = AnalyticsCalculator.computePeriodComparison(totalMins, prevTotalMins)

                val periodFocusMins = dao.getCompletedFocusMinutesBetween(rangeStartMillis, yearFullEndMillis)
                val scoreFocusMins = if (activeDays > 0) {
                    (periodFocusMins / activeDays).coerceAtLeast(if (periodFocusMins >= 25) 10 else 0)
                } else periodFocusMins

                val avgMins = if (activeDays > 0) totalMins / activeDays else 0
                val prodTotal = prodMinsSum.takeIf { it > 0 } ?: (yearAppsSnap.productiveTimeMillis / 60_000L).toInt()
                val distTotal = distMinsSum.takeIf { it > 0 } ?: (yearAppsSnap.distractingTimeMillis / 60_000L).toInt()
                val neutTotal = (totalMins - prodTotal - distTotal).coerceAtLeast(0)
                val prodPct = if (totalMins > 0) ((prodTotal * 100.0) / totalMins).roundToInt().coerceIn(0, 100) else 0
                val (score, scoreLabel) = com.example.domain.model.MindfulScoreCalculator.calculate(
                    totalMinutes = avgMins,
                    goalMinutes = settings.dailyGoalMinutes,
                    productiveMinutes = if (activeDays > 0) prodTotal / activeDays else 0,
                    distractingMinutes = if (activeDays > 0) distTotal / activeDays else 0,
                    lateNightMinutes = 0,
                    focusMinutes = scoreFocusMins,
                    hasUsageData = granted && totalMins > 0
                )
                val catSummaries = AnalyticsCalculator.buildCategorySummaries(yearAppsSnap.apps)
                val catTrends = buildProportionalCategoryTrends(points, catSummaries)
                val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val heatmapRows = buildDailyPatternRows(currentWeekStart, today, granted, overridesMap, emptyMap())
                val effectiveDays = AnalyticsCalculator.effectiveDaysInPeriod(
                    yearStart, yearEnd, today, offsetPeriods
                )

                StatisticsBundle(
                    periodLabel = targetYear.toString(),
                    chartPoints = points,
                    totalMinutes = totalMins,
                    averageDailyMinutes = avgMins,
                    productiveMinutes = prodTotal,
                    neutralMinutes = neutTotal,
                    distractingMinutes = distTotal,
                    goalsMetCount = goalsMet,
                    totalDaysInPeriod = effectiveDays,
                    percentChangeVsPrevious = comparison.percentChange,
                    apps = yearAppsSnap.apps,
                    hasUsagePermission = granted,
                    screenPickups = yearAppsSnap.screenPickups,
                    totalAppLaunches = yearAppsSnap.totalAppLaunches,
                    averageSessionSeconds = yearAppsSnap.averageSessionSeconds,
                    longestSessionMinutes = (yearAppsSnap.longestSessionMillis / 60_000L).toInt(),
                    longestSessionAppName = yearAppsSnap.longestSessionAppName,
                    hourlyMinutes = yearAppsSnap.hourlyMinutes,
                    morningMinutes = yearAppsSnap.morningMinutes,
                    afternoonMinutes = yearAppsSnap.afternoonMinutes,
                    eveningMinutes = yearAppsSnap.eveningMinutes,
                    lateNightMinutes = yearAppsSnap.lateNightMinutes,
                    peakHour = yearAppsSnap.peakHour,
                    firstActivityMillis = yearAppsSnap.firstActivityMillis,
                    lastActivityMillis = yearAppsSnap.lastActivityMillis,
                    mindfulScore = score,
                    mindfulScoreLabel = scoreLabel,
                    insights = buildWellbeingInsights(yearAppsSnap, settings.dailyGoalMinutes, periodFocusMins, comparison.percentChange),
                    previousPeriodMinutes = prevTotalMins,
                    deltaMinutes = comparison.deltaMinutes,
                    productivePercent = prodPct,
                    categorySummaries = catSummaries,
                    categoryTrends = catTrends,
                    dailyPatternRows = heatmapRows,
                    categoryInsight = buildCategoryInsight(catSummaries, totalMins)
                )
            }
        }
    }

    private fun buildProportionalCategoryTrends(
        points: List<DailyUsagePoint>,
        summaries: List<CategoryUsageSummary>
    ): CategoryTrendData {
        val entShare = (summaries.firstOrNull { it.category == DetailedAppCategory.ENTERTAINMENT }?.percentage ?: 0) / 100f
        val socShare = (summaries.firstOrNull { it.category == DetailedAppCategory.SOCIAL }?.percentage ?: 0) / 100f
        val prodShare = (summaries.firstOrNull { it.category == DetailedAppCategory.PRODUCTIVITY }?.percentage ?: 0) / 100f
        return CategoryTrendData(
            labels = points.map { it.label },
            entertainmentMinutes = points.map { (it.totalMinutes * entShare).toInt() },
            socialMinutes = points.map { (it.totalMinutes * socShare).toInt() },
            productivityMinutes = points.map {
                if (it.productiveMinutes > 0) it.productiveMinutes else (it.totalMinutes * prodShare).toInt()
            }
        )
    }

    private fun buildDailyPatternRows(
        weekStart: LocalDate,
        today: LocalDate,
        granted: Boolean,
        overridesMap: Map<String, AppCategoryOverrideEntity>,
        cachedSnaps: Map<LocalDate, UsagePeriodSnapshot>
    ): List<DailyPatternRow> {
        return (0..6).map { dayIndex ->
            val date = weekStart.plusDays(dayIndex.toLong())
            val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3)
            val snap = cachedSnaps[date] ?: if (granted && !date.isAfter(today)) {
                usageStatsDataSource.queryDaySnapshot(date, overridesMap)
            } else null
            // 9 two-hour slots: 6a..7a, 8a..9a, 10a..11a, 12p..1p, 2p..3p, 4p..5p, 6p..7p, 8p..9p, 10p..11p
            val slots = (0 until 9).map { slotIdx ->
                val startHour = 6 + (slotIdx * 2)
                if (snap == null) 0
                else snap.hourlyMinutes.getOrElse(startHour) { 0 } + snap.hourlyMinutes.getOrElse(startHour + 1) { 0 }
            }
            DailyPatternRow(dayLabel = dayLabel, twoHourSlotMinutes = slots)
        }
    }

    private fun buildCategoryInsight(summaries: List<CategoryUsageSummary>, totalMinutes: Int): String {
        if (totalMinutes <= 0) {
            return "Use your device normally with Usage Access enabled to uncover category patterns."
        }
        val top = summaries.firstOrNull { it.totalMinutes > 0 }
            ?: return "Your category breakdown will appear here as usage accumulates."
        val prod = summaries.firstOrNull { it.category == DetailedAppCategory.PRODUCTIVITY }
        return when {
            top.category == DetailedAppCategory.PRODUCTIVITY ->
                "Productivity leads your screen time at ${top.percentage}%. Great intentional focus!"
            (prod?.percentage ?: 0) >= 30 ->
                "Productivity accounts for ${prod?.percentage}% of your time while ${top.category.displayName} leads at ${top.percentage}%."
            else ->
                "${top.category.displayName} accounts for ${top.percentage}% of your screen time this period."
        }
    }

    private fun buildWellbeingInsights(
        snap: UsagePeriodSnapshot,
        goalMinutes: Int,
        totalFocusMinutes: Int,
        deltaPercent: Int?
    ): List<com.example.domain.model.WellbeingInsight> {
        val list = mutableListOf<com.example.domain.model.WellbeingInsight>()
        val totalMins = (snap.totalTimeMillis / 60_000L).toInt()
        if (totalMins <= 0) {
            if (totalFocusMinutes > 0) {
                list.add(
                    com.example.domain.model.WellbeingInsight(
                        title = "Focus momentum",
                        body = "You have logged $totalFocusMinutes minutes of calm, intentional focus time.",
                        badge = "Focus",
                        isPositive = true
                    )
                )
            }
            return list
        }

        if (deltaPercent != null && deltaPercent <= -10) {
            list.add(
                com.example.domain.model.WellbeingInsight(
                    title = "Screen time trending down",
                    body = "Your usage dropped by ${-deltaPercent}% compared to the prior period. Keep this serene pace.",
                    badge = "${deltaPercent}%",
                    isPositive = true
                )
            )
        } else if (deltaPercent != null && deltaPercent >= 15) {
            list.add(
                com.example.domain.model.WellbeingInsight(
                    title = "Higher screen activity",
                    body = "Usage rose by +$deltaPercent% vs. previous period. Try a short 25-minute Focus session to reset.",
                    badge = "+$deltaPercent%",
                    isPositive = false
                )
            )
        }

        snap.peakHour?.let { peak ->
            val label = if (peak >= 22 || peak < 5) "Late-night peak" else "Peak attention window"
            val tip = if (peak >= 22 || peak < 5) {
                "Most activity clustered late at night. Setting a gentle wind-down goal can help sleep quality."
            } else {
                "Your highest screen activity occurs around ${if (peak == 0) 12 else if (peak > 12) peak - 12 else peak} ${if (peak < 12) "AM" else "PM"}."
            }
            list.add(
                com.example.domain.model.WellbeingInsight(
                    title = label,
                    body = tip,
                    badge = if (peak >= 22 || peak < 5) "Wind-down" else "Rhythm",
                    isPositive = peak in 7..20
                )
            )
        }

        if (snap.totalAppLaunches > 0) {
            val avgSec = snap.averageSessionSeconds
            if (avgSec in 1..75) {
                list.add(
                    com.example.domain.model.WellbeingInsight(
                        title = "Frequent micro-checks",
                        body = "Average app visit lasts ${avgSec}s across ${snap.totalAppLaunches} opens. Batching notifications can restore deep focus.",
                        badge = "${avgSec}s avg",
                        isPositive = false
                    )
                )
            } else if (avgSec > 75) {
                list.add(
                    com.example.domain.model.WellbeingInsight(
                        title = "Intentional sessions",
                        body = "You stay engaged for ~${avgSec / 60}m per app open with fewer scattered context switches.",
                        badge = "${avgSec / 60}m avg",
                        isPositive = true
                    )
                )
            }
        }

        val topDistracting = snap.apps.firstOrNull { it.category == AppCategory.DISTRACTING }
        if (topDistracting != null && topDistracting.percentageOfTotal >= 25) {
            list.add(
                com.example.domain.model.WellbeingInsight(
                    title = "${topDistracting.appName} leads leisure time",
                    body = "${topDistracting.appName} accounts for ${topDistracting.percentageOfTotal}% of screen time. Consider setting a daily limit to stay balanced.",
                    badge = "${topDistracting.percentageOfTotal}%",
                    isPositive = false
                )
            )
        }

        return list.take(3)
    }

    fun getExceededLimitedAppsToday(): List<AppUsageItem> {
        return _todaySnapshot.value.apps.filter { it.isOverLimit }
    }

    suspend fun getAllManageableApps(): List<AppUsageItem> = withContext(Dispatchers.IO) {
        val overrides = dao.getAppOverridesSync().associateBy { it.packageName }
        val installed = usageStatsDataSource.getInstalledLaunchableApps(overrides)
        val todayApps = _todaySnapshot.value.apps.associateBy { it.packageName }
        installed.map { item ->
            val today = todayApps[item.packageName]
            if (today != null) {
                today.copy(
                    category = item.category,
                    dailyLimitMinutes = item.dailyLimitMinutes
                )
            } else {
                item
            }
        }.sortedWith(
            compareByDescending<AppUsageItem> { it.isOverLimit }
                .thenByDescending { it.dailyLimitMinutes != null }
                .thenByDescending { it.totalTimeMillis }
                .thenBy { it.appName.lowercase() }
        )
    }

    suspend fun updateAppCategoryAndLimit(
        packageName: String,
        appName: String,
        category: AppCategory,
        dailyLimitMinutes: Int?
    ) = withContext(Dispatchers.IO) {
        val normalizedLimit = dailyLimitMinutes?.takeIf { it > 0 }
        dao.upsertAppOverride(
            AppCategoryOverrideEntity(
                packageName = packageName,
                appName = appName,
                category = category.name,
                dailyLimitMinutes = normalizedLimit
            )
        )
        accessibilityBlockerHelper.syncLockAfterLimitChange(packageName, normalizedLimit)
        // Re-sync today's snapshot immediately so Productive/Distracting updates live
        initializeAndSync()
    }

    suspend fun recordCompletedFocusSession(
        sessionType: FocusSessionType,
        plannedMinutes: Int,
        completedMinutes: Int,
        sessionAwardKey: String
    ): Int = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val xpEarned = (completedMinutes.coerceAtLeast(1) * 2).coerceIn(10, 120)
            val now = System.currentTimeMillis()
            val recorded = dao.recordFocusSessionAndAwardOnce(
                award = GamificationAwardEntity(sessionAwardKey),
                session = FocusSessionEntity(
                    sessionType = sessionType.label,
                    plannedMinutes = plannedMinutes,
                    completedMinutes = completedMinutes,
                    completed = true,
                    xpEarned = xpEarned,
                    startedAtMillis = now - (completedMinutes * 60_000L),
                    completedAtMillis = now
                ),
                tx = XpTransactionEntity(
                    source = "${sessionType.label} Focus ($completedMinutes min)",
                    amount = xpEarned,
                    timestampMillis = now
                )
            )
            if (!recorded) return@withLock 0

            val settings = preferences.getSettingsSync()
            val today = LocalDate.now()
            // Focus session can also maintain daily mindful streak even when usage stats aren't granted
            if (settings.lastStreakDateIso != today.toString()) {
                val nextStreak = if (settings.lastStreakDateIso == today.minusDays(1).toString()) {
                    settings.currentStreak + 1
                } else {
                    1
                }
                preferences.updateStreak(nextStreak, maxOf(settings.longestStreak, nextStreak), today.toString())
            }

            val updatedSettings = preferences.getSettingsSync()
            refreshChallenges(updatedSettings, today)
            evaluateAchievements(updatedSettings)
            xpEarned
        }
    }

    suspend fun claimChallengeReward(challengeId: String) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val current = dao.getChallengesSync().firstOrNull { it.id == challengeId } ?: return@withLock
            if (!current.completed || current.claimed) return@withLock
            // Daily goals settle automatically at end of day (10:00 PM – 11:59 PM), never manually mid-day.
            if (current.type == "DAILY" && !AnalyticsCalculator.isInAutomaticSettlementWindow()) {
                return@withLock
            }

            val awarded = dao.awardXpOnce(
                award = GamificationAwardEntity("challenge:$challengeId"),
                tx = XpTransactionEntity(
                    source = "Quest: ${current.title}",
                    amount = current.xpReward
                )
            )
            dao.upsertChallenge(current.copy(claimed = true))
            if (awarded) {
                _newlyUnlockedBanner.value = "+${current.xpReward} XP earned for ${current.title}"
            }
            evaluateAchievements(preferences.getSettingsSync())
        }
    }

    suspend fun redeemStreakFreezeWithXp(): Boolean = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val settings = preferences.getSettingsSync()
            if (settings.streakFreezeCount >= AnalyticsCalculator.MAX_STREAK_FREEZES) {
                _newlyUnlockedBanner.value = "Streak Freeze slots are full (${AnalyticsCalculator.MAX_STREAK_FREEZES}/${AnalyticsCalculator.MAX_STREAK_FREEZES})"
                return@withLock false
            }
            val totalXp = dao.getTotalXpSync()
            val spendableXp = (totalXp - settings.streakFreezeSpentXp).coerceAtLeast(0)
            if (spendableXp < AnalyticsCalculator.STREAK_FREEZE_XP_COST) {
                val needed = AnalyticsCalculator.STREAK_FREEZE_XP_COST - spendableXp
                _newlyUnlockedBanner.value = "Earn $needed more XP to unlock a Streak Freeze"
                return@withLock false
            }
            preferences.redeemStreakFreezeWithXp(
                xpCost = AnalyticsCalculator.STREAK_FREEZE_XP_COST,
                maxFreezes = AnalyticsCalculator.MAX_STREAK_FREEZES
            )
            val newCount = (settings.streakFreezeCount + 1).coerceAtMost(AnalyticsCalculator.MAX_STREAK_FREEZES)
            _weeklyWellbeingRecap.value = _weeklyWellbeingRecap.value?.copy(streakFreezeCount = newCount)
            _newlyUnlockedBanner.value = "Streak Freeze equipped! ($newCount/${AnalyticsCalculator.MAX_STREAK_FREEZES})"
            true
        }
    }

    suspend fun setOnboardingCompleted() = preferences.setOnboardingCompleted(true)
    suspend fun setThemePreference(theme: ThemePreference) = preferences.setThemePreference(theme)
    suspend fun setAccentPalette(palette: AccentPalette) = preferences.setAccentPalette(palette)
    suspend fun setDailyGoalMinutes(minutes: Int) {
        preferences.setDailyGoalMinutes(minutes)
        withContext(Dispatchers.IO) {
            dao.recalculateDailyGoal(LocalDate.now().toString(), minutes)
        }
        initializeAndSync()
    }
    suspend fun updateGoals(dailyMinutes: Int, socialMinutes: Int, adaptive: Boolean) {
        preferences.setDailyGoalMinutes(dailyMinutes)
        preferences.setSocialLimitMinutes(socialMinutes)
        preferences.setAdaptiveGoalsEnabled(adaptive)
        withContext(Dispatchers.IO) {
            dao.recalculateDailyGoal(LocalDate.now().toString(), dailyMinutes)
        }
        initializeAndSync()
    }
    suspend fun setAdaptiveGoalsEnabled(enabled: Boolean) {
        preferences.setAdaptiveGoalsEnabled(enabled)
        initializeAndSync()
    }
    suspend fun setSocialLimitMinutes(minutes: Int) {
        preferences.setSocialLimitMinutes(minutes)
        initializeAndSync()
    }
    suspend fun setNotificationsEnabled(enabled: Boolean) = preferences.setNotificationsEnabled(enabled)
    suspend fun setMotionIntensity(intensity: MotionIntensity) = preferences.setMotionIntensity(intensity)
    suspend fun setSoundEffectsEnabled(enabled: Boolean) = preferences.setSoundEffectsEnabled(enabled)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = preferences.setHapticFeedbackEnabled(enabled)
    suspend fun setCelebrationFrequency(frequency: CelebrationFrequency) =
        preferences.setCelebrationFrequency(frequency)
    suspend fun setReminderHour(hour: Int) = preferences.setReminderHour(hour)
    suspend fun setCustomFocusMinutes(minutes: Int) = preferences.setCustomFocusMinutes(minutes)
    suspend fun setHardBlockingEnabled(enabled: Boolean) {
        preferences.setHardBlockingEnabled(enabled)
        if (!enabled) {
            accessibilityBlockerHelper.clearAllSnoozes()
            accessibilityBlockerHelper.clearAllLocks()
        }
    }
    suspend fun setBlockDistractingDuringFocus(enabled: Boolean) =
        preferences.setBlockDistractingDuringFocus(enabled)
    suspend fun setStrictBlockMode(enabled: Boolean) {
        preferences.setStrictBlockMode(enabled)
        if (enabled) accessibilityBlockerHelper.clearAllSnoozes()
    }
    suspend fun setAccessibilityDisclosureAccepted(accepted: Boolean) =
        preferences.setAccessibilityDisclosureAccepted(accepted)
    suspend fun saveActiveFocusSession(endMillis: Long, totalSeconds: Int, sessionTypeName: String) =
        preferences.saveActiveFocusSession(endMillis, totalSeconds, sessionTypeName)
    suspend fun clearActiveFocusSession() = preferences.clearActiveFocusSession()

    suspend fun saveCustomDailyGoal(title: String, durationMinutes: Int, blockedPackages: List<String>) =
        preferences.saveCustomDailyGoal(title, durationMinutes, blockedPackages)

    suspend fun togglePlannedBreak(dateIso: String): Boolean = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val date = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                ?: return@withLock false
            val today = LocalDate.now()
            if (date !in today.plusDays(1)..today.plusDays(14)) return@withLock false
            dao.pruneOldPlannedBreaks(today.minusDays(13).toString())
            val breaks = dao.observePlannedBreaks().first()
            if (breaks.any { it.dateIso == dateIso }) {
                dao.deletePlannedBreak(dateIso)
                return@withLock true
            }
            val upcomingBreaks = breaks.count {
                val plannedDate = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
                plannedDate != null && plannedDate in today.plusDays(1)..today.plusDays(14)
            }
            if (upcomingBreaks >= 2) {
                _newlyUnlockedBanner.value = "You can plan up to two breaks in the next 14 days."
                return@withLock false
            }
            dao.upsertPlannedBreak(PlannedBreakEntity(dateIso))
            true
        }
    }

    suspend fun startCustomDailyGoal(goalId: String): Boolean = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val settings = preferences.getSettingsSync()
            if (settings.activeCustomGoalId.isNotBlank()) return@withLock false
            val goal = preferences.customDailyGoalsFlow.first().firstOrNull { it.id == goalId }
                ?: return@withLock false
            preferences.startCustomDailyGoal(
                goalId = goal.id,
                endMillis = System.currentTimeMillis() + goal.durationMinutes * 60_000L,
                blockedPackages = goal.blockedPackages
            )
            true
        }
    }

    suspend fun completeCustomDailyGoal(goalId: String) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val settings = preferences.getSettingsSync()
            if (settings.activeCustomGoalId != goalId ||
                settings.activeCustomGoalEndMillis > System.currentTimeMillis()
            ) return@withLock
            val goal = preferences.customDailyGoalsFlow.first().firstOrNull { it.id == goalId }
                ?: return@withLock
            val today = LocalDate.now()
            val awarded = dao.awardXpOnce(
                award = GamificationAwardEntity("custom-goal:$goalId:$today"),
                tx = XpTransactionEntity(source = "Custom Goal: ${goal.title}", amount = 40)
            )
            preferences.completeCustomDailyGoal(goalId)
            if (awarded) _newlyUnlockedBanner.value = "+40 XP earned for ${goal.title}"
            evaluateAchievements(preferences.getSettingsSync())
        }
    }

    suspend fun resetAllLocalData() = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            dao.clearDailyUsage()
            dao.clearAppOverrides()
            dao.clearFocusSessions()
            dao.clearChallenges()
            dao.clearAchievements()
            dao.clearXpTransactions()
            dao.clearGamificationAwards()
            dao.clearPlannedBreaks()
            accessibilityBlockerHelper.clearAllLocks()
            accessibilityBlockerHelper.clearAllSnoozes()
            preferences.resetUserProgress()
            initializeAndSyncLocked()
        }
    }

    private suspend fun evaluateStreak(today: LocalDate, settings: UserSettings) {
        val recentRows = dao.getDailyUsageBetween(today.minusDays(30).toString(), today.toString())
        dao.pruneOldPlannedBreaks(today.minusDays(13).toString())
        val plannedBreakDates = dao.observePlannedBreaks().first().mapNotNull { plannedBreak ->
            runCatching { LocalDate.parse(plannedBreak.dateIso) }.getOrNull()
        }.toSet()
        val rowsByDate = recentRows.mapNotNull { row ->
            runCatching { LocalDate.parse(row.dateIso) to row }.getOrNull()
        }.toMap()
        val result = AnalyticsCalculator.evaluateStreak(
            today = today,
            dailyGoalMinutes = settings.dailyGoalMinutes,
            recentRowsByDate = rowsByDate,
            currentStreak = settings.currentStreak,
            longestStreak = settings.longestStreak,
            lastStreakDateIso = settings.lastStreakDateIso,
            streakFreezeCount = settings.streakFreezeCount,
            lastFrozenDateIso = settings.lastFrozenDateIso,
            lastFreezeMilestoneStreak = settings.lastFreezeMilestoneStreak,
            plannedBreakDates = plannedBreakDates
        )
        val newFrozenDate = result.freezeConsumedForDateIso ?: settings.lastFrozenDateIso
        if (result.currentStreak != settings.currentStreak ||
            result.longestStreak != settings.longestStreak ||
            result.lastStreakDateIso != settings.lastStreakDateIso ||
            result.remainingFreezes != settings.streakFreezeCount ||
            newFrozenDate != settings.lastFrozenDateIso ||
            result.updatedMilestoneStreak != settings.lastFreezeMilestoneStreak
        ) {
            preferences.updateStreak(
                currentStreak = result.currentStreak,
                longestStreak = result.longestStreak,
                lastDateIso = result.lastStreakDateIso,
                streakFreezeCount = result.remainingFreezes,
                lastFrozenDateIso = newFrozenDate,
                lastFreezeMilestoneStreak = result.updatedMilestoneStreak
            )
        }
        if (result.freezeConsumedForDateIso != null) {
            _newlyUnlockedBanner.value = "Streak Freeze protected your ${result.currentStreak}-day streak!"
        } else if (result.freezesEarnedFromMilestone > 0) {
            _newlyUnlockedBanner.value = "${result.updatedMilestoneStreak}-day milestone! Earned +${result.freezesEarnedFromMilestone} Streak Freeze"
        }
    }

    private suspend fun refreshChallenges(settings: UserSettings, today: LocalDate) {
        val dailyKey = today.toString()
        val yesterday = today.minusDays(1)
        val yesterdayKey = yesterday.toString()
        val weekFields = WeekFields.of(Locale.getDefault())
        val weeklyKey = "${today.year}-W${today.get(weekFields.weekOfWeekBasedYear())}"
        val zone = ZoneId.systemDefault()
        val todayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val yesterdayStartMillis = yesterday.atStartOfDay(zone).toInstant().toEpochMilli()

        // 1. Catch-up automatic settlement for yesterday if user wasn't active during 10-11:59 PM
        if (settings.lastSettledGoalsDateIso != yesterdayKey &&
            settings.lastSettledGoalsDateIso != dailyKey
        ) {
            settleYesterdayMissedWindow(
                settings = settings,
                yesterdayKey = yesterdayKey,
                yesterdayStartMillis = yesterdayStartMillis,
                todayStartMillis = todayStartMillis
            )
        }

        dao.pruneOldDailyChallenges(dailyKey)
        dao.pruneOldWeeklyChallenges(weeklyKey)

        val existing = dao.getChallengesSync().associateBy { it.id }
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekStartMillis = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()

        val todaySnap = _todaySnapshot.value
        val todayTotalMins = (todaySnap.totalTimeMillis / 60_000L).toInt()
        val todayDistractingMins = (todaySnap.distractingTimeMillis / 60_000L).toInt()
        val productiveAppCount = todaySnap.apps.count {
            it.category == AppCategory.PRODUCTIVE && it.totalTimeMillis > 0L
        }
        val todayFocusCount = dao.getCompletedFocusSessionsSince(todayStartMillis) -
            dao.getCompletedFocusSessionsByTypeSince(FocusSessionType.MINDFUL_BREAK.label, todayStartMillis)
        val todayFocusMinutes = dao.getDeepFocusMinutesBetween(
            FocusSessionType.MINDFUL_BREAK.label,
            todayStartMillis,
            System.currentTimeMillis()
        )
        val mindfulBreakCount = dao.getCompletedFocusSessionsByTypeSince(
            FocusSessionType.MINDFUL_BREAK.label,
            todayStartMillis
        )
        val weekFocusCount = dao.getCompletedFocusSessionsSince(weekStartMillis)
        val hasPermission = _hasUsagePermission.value
        val morningEndMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val morningWindowComplete = LocalTime.now(zone) >= LocalTime.of(10, 0)
        val socialBeforeTenMillis = if (hasPermission && morningWindowComplete) {
            usageStatsDataSource.queryUsageSnapshot(
                startMillis = todayStartMillis,
                endMillis = morningEndMillis,
                overrides = dao.getAppOverridesSync().associateBy { it.packageName },
                allowAggregatedFallback = false
            ).apps
                .filter { it.detailedCategory == DetailedAppCategory.SOCIAL }
                .sumOf { it.totalTimeMillis }
        } else 0L
        val weekRows = if (hasPermission) {
            dao.getDailyUsageBetween(weekStart.toString(), today.toString())
        } else emptyList()
        val weekGoalsMet = weekRows.count {
            it.goalMinutes > 0 && it.totalMinutes in 1..it.goalMinutes
        }
        val weekScreenTimeMinutes = weekRows.sumOf { it.totalMinutes }
        val weekScreenTimeTarget = settings.dailyGoalMinutes * 7
        val weekScreenTimeTargetText = if (weekScreenTimeTarget % 60 == 0) {
            "${weekScreenTimeTarget / 60}h"
        } else {
            "${weekScreenTimeTarget / 60}h ${weekScreenTimeTarget % 60}m"
        }
        val weekEnd = weekStart.plusDays(6)

        fun makeChallenge(
            id: String,
            title: String,
            description: String,
            type: String,
            metricKey: String,
            current: Int,
            target: Int,
            unit: String,
            xp: Int,
            completed: Boolean,
            periodKey: String
        ): ChallengeEntity {
            val prev = existing[id]
            return ChallengeEntity(
                id = id,
                title = title,
                description = description,
                type = type,
                metricKey = metricKey,
                currentValue = current,
                targetValue = target,
                unitLabel = unit,
                xpReward = xp,
                completed = completed || (prev?.claimed == true),
                claimed = prev?.claimed ?: false,
                periodKey = periodKey
            )
        }

        val dailyGoalHoursText = if (settings.dailyGoalMinutes % 60 == 0) {
            "${settings.dailyGoalMinutes / 60}h"
        } else {
            "${settings.dailyGoalMinutes / 60}h ${settings.dailyGoalMinutes % 60}m"
        }
        val socialLimitText = if (settings.socialLimitMinutes >= 60 && settings.socialLimitMinutes % 60 == 0) {
            "${settings.socialLimitMinutes / 60}h"
        } else {
            "${settings.socialLimitMinutes}m"
        }

        val inSettlementWindow = AnalyticsCalculator.isInAutomaticSettlementWindow(LocalTime.now())

        val dailyList = listOf(
            makeChallenge(
                id = "daily_goal_$dailyKey",
                title = "Stay under $dailyGoalHoursText of screen time",
                description = "Keep today's total screen time within your mindful daily goal. Auto-settles at 10 PM.",
                type = "DAILY",
                metricKey = "screen_time",
                current = todayTotalMins,
                target = settings.dailyGoalMinutes,
                unit = "min",
                xp = 50,
                completed = hasPermission && todayTotalMins in 1..settings.dailyGoalMinutes,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_social_$dailyKey",
                title = "Keep distracting apps under $socialLimitText",
                description = "Maintain calm boundaries with social and entertainment apps. Auto-settles at 10 PM.",
                type = "DAILY",
                metricKey = "social_time",
                current = todayDistractingMins,
                target = settings.socialLimitMinutes,
                unit = "min",
                xp = 30,
                completed = hasPermission && todayTotalMins > 0 && todayDistractingMins <= settings.socialLimitMinutes,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_focus_$dailyKey",
                title = "Complete one focus session",
                description = "Finish a dedicated focus timer session without distraction. Auto-settles at 10 PM.",
                type = "DAILY",
                metricKey = "focus_count",
                current = todayFocusCount,
                target = 1,
                unit = "session",
                xp = 25,
                completed = todayFocusCount >= 1,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_productive_apps_$dailyKey",
                title = "Use 2 productive apps",
                description = "Spend time in at least two apps you marked as productive.",
                type = "DAILY",
                metricKey = "productive_apps",
                current = productiveAppCount,
                target = 2,
                unit = "apps",
                xp = 10,
                completed = hasPermission && productiveAppCount >= 2,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_social_before_ten_$dailyKey",
                title = "No social media before 10 AM",
                description = "Start the morning with a little space before opening social apps.",
                type = "DAILY",
                metricKey = "social_before_ten",
                current = if (socialBeforeTenMillis == 0L && morningWindowComplete) 1 else 0,
                target = 1,
                unit = "goal",
                xp = 10,
                completed = hasPermission && morningWindowComplete && socialBeforeTenMillis == 0L,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_evening_$dailyKey",
                title = "Keep late-night screen time under 30 minutes",
                description = "Give your evening a calmer finish by limiting usage after 10 PM.",
                type = "DAILY",
                metricKey = "late_night_time",
                current = todaySnap.lateNightMinutes,
                target = 30,
                unit = "min",
                xp = 25,
                completed = hasPermission && todayTotalMins > 0 && todaySnap.lateNightMinutes <= 30,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_pickups_$dailyKey",
                title = "Check your phone fewer than 60 times",
                description = "Create a little more space between screen checks today.",
                type = "DAILY",
                metricKey = "screen_pickups",
                current = todaySnap.screenPickups,
                target = 60,
                unit = "pickups",
                xp = 25,
                completed = hasPermission && todayTotalMins > 0 && todaySnap.screenPickups < 60,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_focus_minutes_$dailyKey",
                title = "Spend 30 minutes in focus",
                description = "Build a steady focus habit with dedicated timer sessions.",
                type = "DAILY",
                metricKey = "focus_minutes",
                current = todayFocusMinutes,
                target = 30,
                unit = "min",
                xp = 35,
                completed = todayFocusMinutes >= 30,
                periodKey = dailyKey
            ),
            makeChallenge(
                id = "daily_mindful_break_$dailyKey",
                title = "Take one mindful break",
                description = "Complete a timed mindful break from the Focus screen.",
                type = "DAILY",
                metricKey = "mindful_break",
                current = mindfulBreakCount,
                target = 1,
                unit = "break",
                xp = 20,
                completed = mindfulBreakCount >= 1,
                periodKey = dailyKey
            )
        )

        var autoAwardedXp = 0
        val settledDailyList = if (inSettlementWindow) {
            dailyList.map { goal ->
                if (goal.completed && !goal.claimed) {
                    autoAwardedXp += goal.xpReward
                    val awarded = dao.awardXpOnce(
                        award = GamificationAwardEntity(
                            "daily-goal:${dailyKey}:${goal.metricKey}"
                        ),
                        tx = XpTransactionEntity(
                            source = "Evening Goal: ${goal.title}",
                            amount = goal.xpReward
                        )
                    )
                    if (awarded) autoAwardedXp += goal.xpReward
                    goal.copy(claimed = true)
                } else {
                    goal
                }
            }
        } else {
            dailyList
        }

        if (inSettlementWindow && settings.lastSettledGoalsDateIso != dailyKey &&
            (autoAwardedXp > 0 || settledDailyList.any { it.claimed })
        ) {
            preferences.markDailyGoalsSettled(dailyKey)
        }
        if (autoAwardedXp > 0) {
            _newlyUnlockedBanner.value = "Evening Goals Settled automatically: +$autoAwardedXp XP!"
        }

        val weeklyList = listOf(
            makeChallenge(
                id = "weekly_screen_time_$weeklyKey",
                title = "Stay under $weekScreenTimeTargetText this week",
                description = "Keep your total screen time within seven daily goals.",
                type = "WEEKLY",
                metricKey = "weekly_screen_time",
                current = weekScreenTimeMinutes,
                target = weekScreenTimeTarget,
                unit = "min",
                xp = 120,
                completed = hasPermission && today == weekEnd &&
                    weekScreenTimeMinutes in 1..weekScreenTimeTarget,
                periodKey = weeklyKey
            ),
            makeChallenge(
                id = "weekly_goals_$weeklyKey",
                title = "Meet your daily goal 5 times",
                description = "Stay within your screen-time target on at least 5 days this week.",
                type = "WEEKLY",
                metricKey = "weekly_goals",
                current = weekGoalsMet,
                target = 5,
                unit = "days",
                xp = 120,
                completed = weekGoalsMet >= 5,
                periodKey = weeklyKey
            ),
            makeChallenge(
                id = "weekly_focus_$weeklyKey",
                title = "Complete 4 focus sessions",
                description = "Build deep work momentum with four focused sessions this week.",
                type = "WEEKLY",
                metricKey = "weekly_focus",
                current = weekFocusCount,
                target = 4,
                unit = "sessions",
                xp = 90,
                completed = weekFocusCount >= 4,
                periodKey = weeklyKey
            ),
            makeChallenge(
                id = "weekly_streak_$weeklyKey",
                title = "Maintain a 3-day mindful streak",
                description = "Show up consistently for three consecutive days.",
                type = "WEEKLY",
                metricKey = "weekly_streak",
                current = settings.currentStreak,
                target = 3,
                unit = "days",
                xp = 75,
                completed = settings.currentStreak >= 3,
                periodKey = weeklyKey
            ),
            makeChallenge(
                id = "weekly_productive_$weeklyKey",
                title = "Spend 4 hours in productive apps",
                description = "Make room for learning, creating, and meaningful work this week.",
                type = "WEEKLY",
                metricKey = "weekly_productive",
                current = weekRows.sumOf { it.productiveMinutes },
                target = 240,
                unit = "min",
                xp = 100,
                completed = weekRows.sumOf { it.productiveMinutes } >= 240,
                periodKey = weeklyKey
            )
        )

        dao.upsertChallenges(settledDailyList + weeklyList)
    }

    /**
     * Automatically settles yesterday's daily goals if the device did not sync during
     * yesterday's 10:00 PM – 11:59 PM window, using yesterday's finalized usage & focus logs.
     */
    private suspend fun settleYesterdayMissedWindow(
        settings: UserSettings,
        yesterdayKey: String,
        yesterdayStartMillis: Long,
        todayStartMillis: Long
    ) {
        val yesterdayChallenges = dao.getChallengesSync()
            .filter { it.type == "DAILY" && it.periodKey == yesterdayKey }
            .associateBy { it.metricKey }
        val yesterdayUsage = dao.getDailyUsageBetween(yesterdayKey, yesterdayKey).firstOrNull()
        val yesterdayFocusMins = dao.getCompletedFocusMinutesBetween(yesterdayStartMillis, todayStartMillis)

        // Only run catch-up if we actually have recorded activity from yesterday
        if (yesterdayUsage == null && yesterdayFocusMins <= 0 && yesterdayChallenges.isEmpty()) {
            return
        }

        var catchUpXp = 0
        val hasUsage = yesterdayUsage != null && yesterdayUsage.totalMinutes > 0

        if (hasUsage && yesterdayUsage!!.totalMinutes <= yesterdayUsage.goalMinutes &&
            yesterdayChallenges["screen_time"]?.claimed != true
        ) {
            if (dao.awardXpOnce(
                award = GamificationAwardEntity("catch-up:$yesterdayKey:screen-time"),
                tx = XpTransactionEntity(
                    source = "Yesterday's Screen-Time Goal",
                    amount = 50
                )
            )) catchUpXp += 50
        }
        if (hasUsage && yesterdayUsage!!.distractingMinutes <= yesterdayUsage.socialLimitMinutes &&
            yesterdayChallenges["social_time"]?.claimed != true
        ) {
            if (dao.awardXpOnce(
                award = GamificationAwardEntity("catch-up:$yesterdayKey:social-time"),
                tx = XpTransactionEntity(
                    source = "Yesterday's Distracting Cap Goal",
                    amount = 30
                )
            )) catchUpXp += 30
        }
        if (yesterdayFocusMins > 0 && yesterdayChallenges["focus_count"]?.claimed != true) {
            if (dao.awardXpOnce(
                award = GamificationAwardEntity("catch-up:$yesterdayKey:focus"),
                tx = XpTransactionEntity(
                    source = "Yesterday's Focus Session Goal",
                    amount = 25
                )
            )) catchUpXp += 25
        }

        preferences.markDailyGoalsSettled(yesterdayKey)
        if (catchUpXp > 0) {
            _newlyUnlockedBanner.value = "Yesterday's goals settled automatically: +$catchUpXp XP!"
        }
    }

    private suspend fun ensureAchievementsSeeded() {
        val catalog = listOf(
            AchievementEntity("first_step", "First Step", "Begin your digital wellbeing journey in Mindful", "SPECIAL", "mountain", 25, false, null, 0, 1),
            AchievementEntity("usage_guardian", "Usage Aware", "Grant Usage Access to track habits privately", "USAGE", "shield", 30, false, null, 0, 1),
            AchievementEntity("focus_starter", "Focus Starter", "Complete your first focus session", "FOCUS", "layers", 40, false, null, 0, 1),
            AchievementEntity("deep_work", "Deep Work", "Complete 5 focus sessions", "FOCUS", "target", 80, false, null, 0, 5),
            AchievementEntity("zen_hour", "Hour of Calm", "Accumulate 60 minutes of focused time", "FOCUS", "timer", 75, false, null, 0, 60),
            AchievementEntity("focus_master", "Focus Artisan", "Accumulate 5 hours of focused time", "FOCUS", "spark", 150, false, null, 0, 300),
            AchievementEntity("streak_3", "Steady Rhythm", "Maintain a 3-day mindful streak", "STREAKS", "flame", 50, false, null, 0, 3),
            AchievementEntity("week_warrior", "Week Warrior", "Maintain a 7-day mindful streak", "STREAKS", "flame", 120, false, null, 0, 7),
            AchievementEntity("fortnight_calm", "Nordic Calm", "Maintain a 14-day mindful streak", "STREAKS", "crown", 200, false, null, 0, 14),
            AchievementEntity("under_control", "Under Control", "Stay within your daily goal 3 times", "USAGE", "bars", 70, false, null, 0, 3),
            AchievementEntity("digital_balance", "Digital Balance", "Stay within your daily goal 7 times", "USAGE", "leaf", 140, false, null, 0, 7),
            AchievementEntity("boundary_setter", "Boundary Setter", "Set a custom daily limit for an app", "USAGE", "limit", 45, false, null, 0, 1),
            AchievementEntity("quest_hunter", "Quest Seeker", "Claim your first completed challenge", "SPECIAL", "star", 35, false, null, 0, 1),
            AchievementEntity("level_3", "Mindful Walker", "Reach Level 3 in Mindful", "SPECIAL", "mountain", 60, false, null, 0, 3),
            AchievementEntity("level_5", "Habit Builder", "Reach Level 5 in Mindful", "SPECIAL", "compass", 110, false, null, 0, 5),
            AchievementEntity("level_8", "Digital Explorer", "Reach Level 8 in Mindful", "SPECIAL", "trophy", 200, false, null, 0, 8),
            AchievementEntity("focus_10", "Focus Regular", "Complete 10 focused sessions", "FOCUS", "timer", 100, false, null, 0, 10),
            AchievementEntity("focus_600", "Deep Work Devotee", "Accumulate 10 hours of focused time", "FOCUS", "spark", 220, false, null, 0, 600),
            AchievementEntity("streak_30", "Month of Mindfulness", "Maintain a 30-day mindful streak", "STREAKS", "crown", 350, false, null, 0, 30),
            AchievementEntity("balance_14", "Mindful Fortnight", "Stay within your daily goal 14 times", "USAGE", "leaf", 220, false, null, 0, 14),
            AchievementEntity("balance_30", "Digital Harmony", "Stay within your daily goal 30 times", "USAGE", "bars", 400, false, null, 0, 30),
            AchievementEntity("quest_5", "Quest Collector", "Claim 5 completed challenges", "SPECIAL", "trophy", 130, false, null, 0, 5),
            AchievementEntity("adaptive_path", "Adaptive Path", "Turn on adaptive screen-time goals", "USAGE", "compass", 40, false, null, 0, 1)
        )
        dao.insertAchievementsIgnore(catalog)
    }

    private suspend fun evaluateAchievements(settings: UserSettings, allowLevelRecheck: Boolean = true) {
        val currentList = dao.getAchievementsSync()
        val focusCount = dao.getCompletedFocusSessionCountSync()
        val focusMinutes = dao.getTotalFocusMinutesSync()
        val goalsMet = dao.getGoalsMetCountSync()
        val appLimitsSet = dao.getAppOverridesSync().count { it.dailyLimitMinutes != null }
        val claimedQuests = dao.getChallengesSync().count { it.claimed }
        val totalXp = dao.getTotalXpSync()
        val level = com.example.domain.model.LevelCalculator.fromXp(totalXp).level
        val hasPerm = _hasUsagePermission.value
        var unlockedAny = false

        currentList.forEach { ach ->
            val progress = when (ach.id) {
                "first_step" -> if (settings.onboardingCompleted) 1 else 0
                "usage_guardian" -> if (hasPerm) 1 else 0
                "focus_starter" -> focusCount.coerceAtMost(1)
                "deep_work" -> focusCount.coerceAtMost(5)
                "zen_hour" -> focusMinutes.coerceAtMost(60)
                "focus_master" -> focusMinutes.coerceAtMost(300)
                "streak_3" -> settings.longestStreak.coerceAtMost(3)
                "week_warrior" -> settings.longestStreak.coerceAtMost(7)
                "fortnight_calm" -> settings.longestStreak.coerceAtMost(14)
                "streak_30" -> settings.longestStreak.coerceAtMost(30)
                "under_control" -> goalsMet.coerceAtMost(3)
                "digital_balance" -> goalsMet.coerceAtMost(7)
                "balance_14" -> goalsMet.coerceAtMost(14)
                "balance_30" -> goalsMet.coerceAtMost(30)
                "boundary_setter" -> appLimitsSet.coerceAtMost(1)
                "quest_hunter" -> claimedQuests.coerceAtMost(1)
                "quest_5" -> claimedQuests.coerceAtMost(5)
                "focus_10" -> focusCount.coerceAtMost(10)
                "focus_600" -> focusMinutes.coerceAtMost(600)
                "adaptive_path" -> if (settings.adaptiveGoalsEnabled) 1 else 0
                "level_3" -> level.coerceAtMost(3)
                "level_5" -> level.coerceAtMost(5)
                "level_8" -> level.coerceAtMost(8)
                else -> ach.progressCurrent
            }

            val shouldUnlock = !ach.unlocked && progress >= ach.progressTarget
            if (shouldUnlock) {
                unlockedAny = true
                val now = System.currentTimeMillis()
                dao.awardXpOnce(
                    award = GamificationAwardEntity("achievement:${ach.id}"),
                    tx = XpTransactionEntity(
                        source = "Achievement: ${ach.title}",
                        amount = ach.xpReward,
                        timestampMillis = now
                    )
                )
                dao.upsertAchievement(
                    ach.copy(
                        unlocked = true,
                        unlockedAtMillis = now,
                        progressCurrent = ach.progressTarget
                    )
                )
                _newlyUnlockedBanner.value = "Achievement unlocked: ${ach.title} (+${ach.xpReward} XP)"
            } else if (progress != ach.progressCurrent) {
                dao.upsertAchievement(ach.copy(progressCurrent = progress))
            }
        }

        if (unlockedAny && allowLevelRecheck) {
            evaluateAchievements(settings, allowLevelRecheck = false)
        }
    }
}
