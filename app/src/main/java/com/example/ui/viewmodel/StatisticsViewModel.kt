package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MindfulRepository
import com.example.domain.model.AnalyticsCalculator
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageFilter
import com.example.domain.model.AppUsageItem
import com.example.domain.model.CategoryTrendData
import com.example.domain.model.CategoryUsageSummary
import com.example.domain.model.DailyPatternRow
import com.example.domain.model.DailyUsagePoint
import com.example.domain.model.DetailedStatsTab
import com.example.domain.model.StatsPeriod
import com.example.domain.model.WellbeingInsight
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StatisticsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val offsetPeriods: Int = 0,
    val periodLabel: String = "",
    val selectedDetailedTab: DetailedStatsTab = DetailedStatsTab.APPS,
    val chartPoints: List<DailyUsagePoint> = emptyList(),
    val selectedBarIndex: Int? = null,
    val selectedTrendPointIndex: Int? = null,
    val selectedHeatmapCell: Pair<Int, Int>? = null,
    val selectedDonutCategory: AppCategory? = null,
    val totalMinutes: Int = 0,
    val previousPeriodMinutes: Int = 0,
    val deltaMinutes: Int? = null,
    val productivePercent: Int = 0,
    val averageDailyMinutes: Int = 0,
    val productiveMinutes: Int = 0,
    val neutralMinutes: Int = 0,
    val distractingMinutes: Int = 0,
    val dailyGoalMinutes: Int = 240,
    val goalsMetCount: Int = 0,
    val totalDaysInPeriod: Int = 7,
    val percentChangeVsPrevious: Int? = null,
    val apps: List<AppUsageItem> = emptyList(),
    val appFilter: AppUsageFilter = AppUsageFilter.ALL,
    val hasUsagePermission: Boolean = false,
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
    val insights: List<WellbeingInsight> = emptyList(),
    val categorySummaries: List<CategoryUsageSummary> = emptyList(),
    val categoryTrends: CategoryTrendData = CategoryTrendData(emptyList(), emptyList(), emptyList(), emptyList()),
    val dailyPatternRows: List<DailyPatternRow> = emptyList(),
    val categoryInsight: String = "",
    val weeklyRecap: AnalyticsCalculator.WeeklyWellbeingRecap? = null,
    val isLoading: Boolean = true,
    val loadError: String? = null
) {
    val filteredApps: List<AppUsageItem>
        get() = when (appFilter) {
            AppUsageFilter.ALL -> apps
            AppUsageFilter.DISTRACTING -> apps.filter { it.category == AppCategory.DISTRACTING }
            AppUsageFilter.PRODUCTIVE -> apps.filter { it.category == AppCategory.PRODUCTIVE }
        }
}

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val repository: MindfulRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadData()
        viewModelScope.launch {
            repository.weeklyWellbeingRecap.collect { recap ->
                _uiState.update { it.copy(weeklyRecap = recap) }
            }
        }
        viewModelScope.launch {
            repository.lastSyncedAtMillis
                .drop(1)
                .collect { syncedAt ->
                    if (syncedAt > 0L) {
                        loadData()
                    }
                }
        }
    }

    fun selectPeriod(period: StatsPeriod) {
        _uiState.update {
            it.copy(
                period = period,
                offsetPeriods = 0,
                selectedBarIndex = null,
                selectedTrendPointIndex = null,
                selectedHeatmapCell = null,
                selectedDonutCategory = null
            )
        }
        loadData()
    }

    fun jumpToCurrentPeriod() {
        if (_uiState.value.offsetPeriods != 0) {
            _uiState.update {
                it.copy(
                    offsetPeriods = 0,
                    selectedBarIndex = null,
                    selectedTrendPointIndex = null
                )
            }
            loadData()
        } else {
            loadData()
        }
    }

    fun selectDetailedTab(tab: DetailedStatsTab) {
        _uiState.update { it.copy(selectedDetailedTab = tab) }
    }

    fun stepPeriod(delta: Int) {
        val nextOffset = (_uiState.value.offsetPeriods + delta).coerceAtMost(0)
        if (nextOffset != _uiState.value.offsetPeriods) {
            _uiState.update {
                it.copy(
                    offsetPeriods = nextOffset,
                    selectedBarIndex = null,
                    selectedTrendPointIndex = null
                )
            }
            loadData()
        }
    }

    fun selectBar(index: Int) {
        _uiState.update { current ->
            val next = if (current.selectedBarIndex == index) null else index
            current.copy(selectedBarIndex = next)
        }
    }

    fun selectTrendPoint(index: Int) {
        _uiState.update { current ->
            val next = if (current.selectedTrendPointIndex == index) null else index
            current.copy(selectedTrendPointIndex = next)
        }
    }

    fun selectHeatmapCell(dayIndex: Int, slotIndex: Int) {
        _uiState.update { current ->
            val target = dayIndex to slotIndex
            val next = if (current.selectedHeatmapCell == target) null else target
            current.copy(selectedHeatmapCell = next)
        }
    }

    fun selectDonutCategory(category: AppCategory?) {
        _uiState.update { it.copy(selectedDonutCategory = category) }
    }

    fun selectAppFilter(filter: AppUsageFilter) {
        _uiState.update { it.copy(appFilter = filter) }
    }

    fun updateAppSettings(
        app: AppUsageItem,
        category: AppCategory,
        dailyLimitMinutes: Int?
    ) {
        viewModelScope.launch {
            repository.updateAppCategoryAndLimit(
                packageName = app.packageName,
                appName = app.appName,
                category = category,
                dailyLimitMinutes = dailyLimitMinutes
            )
            loadData()
        }
    }

    fun loadData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val current = _uiState.value
                val settings = repository.settingsFlow.first()
                val bundle = repository.loadStatistics(current.period, current.offsetPeriods)
                val defaultTrendIdx = bundle.chartPoints
                    .withIndex()
                    .maxByOrNull { it.value.totalMinutes }
                    ?.takeIf { it.value.totalMinutes > 0 }
                    ?.index
                _uiState.update {
                    it.copy(
                    periodLabel = bundle.periodLabel,
                    chartPoints = bundle.chartPoints,
                    selectedTrendPointIndex = it.selectedTrendPointIndex
                        ?.takeIf { idx -> idx in bundle.chartPoints.indices }
                        ?: defaultTrendIdx,
                    totalMinutes = bundle.totalMinutes,
                    previousPeriodMinutes = bundle.previousPeriodMinutes,
                    deltaMinutes = bundle.deltaMinutes,
                    productivePercent = bundle.productivePercent,
                    averageDailyMinutes = bundle.averageDailyMinutes,
                    productiveMinutes = bundle.productiveMinutes,
                    neutralMinutes = bundle.neutralMinutes,
                    distractingMinutes = bundle.distractingMinutes,
                    dailyGoalMinutes = settings.dailyGoalMinutes,
                    goalsMetCount = bundle.goalsMetCount,
                    totalDaysInPeriod = bundle.totalDaysInPeriod,
                    percentChangeVsPrevious = bundle.percentChangeVsPrevious,
                    apps = bundle.apps,
                    hasUsagePermission = bundle.hasUsagePermission,
                    screenPickups = bundle.screenPickups,
                    totalAppLaunches = bundle.totalAppLaunches,
                    averageSessionSeconds = bundle.averageSessionSeconds,
                    longestSessionMinutes = bundle.longestSessionMinutes,
                    longestSessionAppName = bundle.longestSessionAppName,
                    hourlyMinutes = bundle.hourlyMinutes,
                    morningMinutes = bundle.morningMinutes,
                    afternoonMinutes = bundle.afternoonMinutes,
                    eveningMinutes = bundle.eveningMinutes,
                    lateNightMinutes = bundle.lateNightMinutes,
                    peakHour = bundle.peakHour,
                    firstActivityMillis = bundle.firstActivityMillis,
                    lastActivityMillis = bundle.lastActivityMillis,
                    mindfulScore = bundle.mindfulScore,
                    mindfulScoreLabel = bundle.mindfulScoreLabel,
                    insights = bundle.insights,
                    categorySummaries = bundle.categorySummaries,
                    categoryTrends = bundle.categoryTrends,
                    dailyPatternRows = bundle.dailyPatternRows,
                    categoryInsight = bundle.categoryInsight,
                        isLoading = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = error.message?.takeIf(String::isNotBlank)
                            ?: "Statistics could not be refreshed. Please try again."
                    )
                }
            }
        }
    }
}
