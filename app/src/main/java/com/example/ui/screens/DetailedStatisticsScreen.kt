package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppCategory
import com.example.domain.model.DetailedAppCategory
import com.example.domain.model.DetailedStatsTab
import com.example.domain.model.StatsPeriod
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CurvyMultiLineCategoryChart
import com.example.ui.components.CurvyTrendAreaChart
import com.example.ui.components.DailyPatternHeatmap
import com.example.ui.components.ExpressiveEyebrowLabel
import com.example.ui.components.ExpressiveWavyProgressBar
import com.example.ui.components.HourlyRhythmChart
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.MultiAppDonutChart
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.formatDurationMillis
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.formatHourRange
import com.example.ui.theme.ChartEntertainment
import com.example.ui.theme.ChartOthers
import com.example.ui.theme.ChartProductivity
import com.example.ui.theme.ChartSocial
import com.example.ui.theme.ChartUtilities
import com.example.ui.theme.ChartWebSearch
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.ScallopedCookieShape
import com.example.ui.theme.expressiveGroupedCardShape
import com.example.ui.viewmodel.StatisticsUiState

@Composable
fun DetailedStatisticsScreen(
    state: StatisticsUiState,
    onBack: () -> Unit,
    onSelectTab: (DetailedStatsTab) -> Unit,
    onSelectTrendPoint: (Int) -> Unit,
    onSelectHeatmapCell: (Int, Int) -> Unit,
    onSelectDonutCategory: (AppCategory?) -> Unit,
    onOpenAllApps: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Top App Bar: <- Detailed Statistics
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detailed_stats_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Detailed Statistics",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.periodLabel.isNotBlank()) {
                        Text(
                            text = state.periodLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            }

            // 4-Tab Expressive Connected Pill: Overview | Apps | Categories | Trends
            MindfulSegmentedPill(
                options = DetailedStatsTab.entries.map { it.label },
                selectedIndex = DetailedStatsTab.entries.indexOf(state.selectedDetailedTab),
                onOptionSelected = { idx -> onSelectTab(DetailedStatsTab.entries[idx]) },
                testTagPrefix = "detailed_tab",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            // Animated horizontal slide + fade tab transitions
            AnimatedContent(
                targetState = state.selectedDetailedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()
                    val exit = slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut()
                    enter togetherWith exit
                },
                label = "detailed_stats_tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    DetailedStatsTab.OVERVIEW -> DetailedOverviewTab(
                        state = state,
                        onSelectDonutCategory = onSelectDonutCategory
                    )
                    DetailedStatsTab.APPS -> DetailedAppsTab(
                        state = state,
                        onOpenAllApps = onOpenAllApps
                    )
                    DetailedStatsTab.CATEGORIES -> DetailedCategoriesTab(
                        state = state,
                        onSwitchToTrends = { onSelectTab(DetailedStatsTab.TRENDS) }
                    )
                    DetailedStatsTab.TRENDS -> DetailedTrendsTab(
                        state = state,
                        onSelectTrendPoint = onSelectTrendPoint,
                        onSelectHeatmapCell = onSelectHeatmapCell
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedAppsTab(
    state: StatisticsUiState,
    onOpenAllApps: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Usage Donut Card
        item {
            StaggeredEntrance(index = 0) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_apps_donut_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Usage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Total: ${formatDurationMinutes(state.totalMinutes)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    MultiAppDonutChart(
                        apps = state.apps,
                        totalMinutes = state.totalMinutes
                    )
                }
            }
        }

        // Top Apps Card with wavy progress bars + See All ->
        item {
            StaggeredEntrance(index = 1) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_top_apps_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Top Apps",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onOpenAllApps,
                            modifier = Modifier.testTag("detailed_see_all_apps_button")
                        ) {
                            Text(
                                text = "See All",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (state.apps.isEmpty()) {
                        Text(
                            text = if (state.hasUsagePermission) {
                                "No app usage recorded for this period yet."
                            } else {
                                "Enable Usage Access to view your top apps."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        val maxAppMillis = state.apps.first().totalTimeMillis.coerceAtLeast(1L)
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            state.apps.take(5).forEachIndexed { idx, app ->
                                val ratio = (app.totalTimeMillis.toFloat() / maxAppMillis.toFloat()).coerceIn(0.08f, 1f)
                                val waveColor = when (idx) {
                                    0 -> ChartEntertainment
                                    1 -> ChartSocial
                                    2 -> ChartWebSearch
                                    3 -> ChartUtilities
                                    else -> ChartProductivity
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenAllApps)
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIconAvatar(
                                        packageName = app.packageName,
                                        appName = app.appName,
                                        category = app.category,
                                        size = 42.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = app.appName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = formatDurationMillis(app.totalTimeMillis),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${app.percentageOfTotal}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MindfulTheme.colors.mutedText
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        ExpressiveWavyProgressBar(
                                            progress = ratio,
                                            height = 12.dp,
                                            waveColor = waveColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedCategoriesTab(
    state: StatisticsUiState,
    onSwitchToTrends: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Usage by Category card (6 detailed categories with icons + wavy curvy bars)
        item {
            StaggeredEntrance(index = 0) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_categories_list_card")
                ) {
                    Text(
                        text = "Usage by Category",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val categories = state.categorySummaries
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        categories.forEach { summary ->
                            val (icon, color) = categoryVisuals(summary.category)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = color.copy(alpha = 0.16f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = summary.category.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = "${summary.percentage}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MindfulTheme.colors.mutedText
                                            )
                                            Text(
                                                text = formatDurationMinutes(summary.totalMinutes),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    ExpressiveWavyProgressBar(
                                        progress = (summary.percentage / 100f).coerceIn(
                                            if (summary.totalMinutes > 0) 0.06f else 0f,
                                            1f
                                        ),
                                        height = 12.dp,
                                        waveColor = color
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Trend smooth curvy multi-line chart
        item {
            StaggeredEntrance(index = 1) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_category_trend_card")
                ) {
                    Text(
                        text = "Category Trend",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CurvyMultiLineCategoryChart(trendData = state.categoryTrends)
                }
            }
        }

        // Insight banner card
        item {
            StaggeredEntrance(index = 2) {
                MindfulCard(
                    cornerRadius = 24.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    onClick = onSwitchToTrends,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Insight",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.categoryInsight.ifBlank {
                                    "Your category distribution updates automatically as you use apps."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedTrendsTab(
    state: StatisticsUiState,
    onSelectTrendPoint: (Int) -> Unit,
    onSelectHeatmapCell: (Int, Int) -> Unit
) {
    var showTrendInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Usage Trend curvy spline card with interactive tooltip
        item {
            StaggeredEntrance(index = 0) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_usage_trend_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Usage Trend",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { showTrendInfo = !showTrendInfo },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About Usage Trend",
                                    tint = MindfulTheme.colors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showTrendInfo) {
                        Text(
                            text = "Tap any point along the curve to inspect exact usage for that day or time block.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindfulTheme.colors.mutedText,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    CurvyTrendAreaChart(
                        points = state.chartPoints,
                        selectedIndex = state.selectedTrendPointIndex,
                        onSelectPoint = onSelectTrendPoint
                    )
                }
            }
        }

        // Weekly / Period Comparison Card
        item {
            StaggeredEntrance(index = 1) {
                val isCurrentPeriod = state.offsetPeriods == 0
                val (cardTitle, currentLabel, previousLabel) = when (state.period) {
                    StatsPeriod.DAY -> if (isCurrentPeriod) {
                        Triple("Daily Comparison", "Today", "Yesterday")
                    } else {
                        Triple("Daily Comparison", "Selected day", "Prior day")
                    }
                    StatsPeriod.WEEK -> if (isCurrentPeriod) {
                        Triple("Weekly Comparison", "This week", "Last week (same days)")
                    } else {
                        Triple("Weekly Comparison", "Selected week", "Prior week")
                    }
                    StatsPeriod.MONTH -> if (isCurrentPeriod) {
                        Triple("Monthly Comparison", "This month", "Last month (same days)")
                    } else {
                        Triple("Monthly Comparison", "Selected month", "Prior month")
                    }
                    StatsPeriod.YEAR -> if (isCurrentPeriod) {
                        Triple("Yearly Comparison", "This year", "Last year (same days)")
                    } else {
                        Triple("Yearly Comparison", "Selected year", "Prior year")
                    }
                }
                val maxComp = maxOf(state.totalMinutes, state.previousPeriodMinutes, 1)
                val currFrac = (state.totalMinutes.toFloat() / maxComp.toFloat()).coerceIn(0f, 1f)
                val prevFrac = (state.previousPeriodMinutes.toFloat() / maxComp.toFloat()).coerceIn(0f, 1f)
                val pct = state.percentChangeVsPrevious
                val isBetter = (pct ?: 0) <= 0

                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_comparison_card")
                ) {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = currentLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatDurationMinutes(state.totalMinutes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                ExpressiveWavyProgressBar(
                                    progress = currFrac,
                                    height = 13.dp,
                                    waveColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = previousLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                    Text(
                                        text = formatDurationMinutes(state.previousPeriodMinutes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                AnimatedLinearProgress(
                                    progress = prevFrac,
                                    height = 8.dp,
                                    fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isBetter) {
                                MindfulTheme.colors.productiveSage.copy(alpha = 0.16f)
                            } else {
                                MindfulTheme.colors.distractingWarm.copy(alpha = 0.16f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isBetter) MindfulTheme.colors.productiveSage.copy(alpha = 0.35f)
                                else MindfulTheme.colors.distractingWarm.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.size(width = 74.dp, height = 74.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = pct?.let { if (it > 0) "+$it%" else "$it%" } ?: "--",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBetter) MindfulTheme.colors.productiveSage else MindfulTheme.colors.distractingWarm
                                )
                                if (pct != null) {
                                    Text(
                                        text = if (isBetter) "↓" else "↑",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBetter) MindfulTheme.colors.productiveSage else MindfulTheme.colors.distractingWarm
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Pattern 7x9 Heatmap Card
        item {
            StaggeredEntrance(index = 2) {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detailed_daily_pattern_card")
                ) {
                    Text(
                        text = "Daily Pattern",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    DailyPatternHeatmap(
                        rows = state.dailyPatternRows,
                        selectedCell = state.selectedHeatmapCell,
                        onCellClick = onSelectHeatmapCell
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedOverviewTab(
    state: StatisticsUiState,
    onSelectDonutCategory: (AppCategory?) -> Unit
) {
    val cookieShape = remember { ScallopedCookieShape(lobes = 10, amplitudeFraction = 0.07f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mindful Balance Score + Pattern Insights
        item {
            StaggeredEntrance(index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MindfulCard(
                        shape = expressiveGroupedCardShape(0, state.insights.size + 1, outerRadius = 26.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(cookieShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.mindfulScore > 0) "${state.mindfulScore}" else "--",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                ExpressiveEyebrowLabel(
                                    text = "Mindful Balance Score",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = state.mindfulScoreLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Combines daily goal pace, productive balance, late-night calm, and focus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        }
                    }
                    state.insights.forEachIndexed { idx, insight ->
                        MindfulCard(
                            shape = expressiveGroupedCardShape(idx + 1, state.insights.size + 1, outerRadius = 26.dp),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (insight.isPositive) MindfulTheme.colors.productiveSage else MindfulTheme.colors.accentGoldText,
                                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = insight.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = insight.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pickups & Session Depth
        item {
            StaggeredEntrance(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OverviewBentoCard(
                        icon = Icons.Rounded.TouchApp,
                        tint = MindfulTheme.colors.productiveSage,
                        eyebrow = "Pickups & Opens",
                        value = if (state.screenPickups > 0) "${state.screenPickups}" else "${state.totalAppLaunches}",
                        subtitle = "${state.totalAppLaunches} launches",
                        modifier = Modifier.weight(1f)
                    )
                    val avgStr = when {
                        state.averageSessionSeconds <= 0 -> "--"
                        state.averageSessionSeconds < 60 -> "${state.averageSessionSeconds}s"
                        else -> "${state.averageSessionSeconds / 60}m ${state.averageSessionSeconds % 60}s"
                    }
                    OverviewBentoCard(
                        icon = Icons.Rounded.HourglassTop,
                        tint = MindfulTheme.colors.distractingWarm,
                        eyebrow = "Avg. Visit",
                        value = avgStr,
                        subtitle = if (state.longestSessionMinutes > 0 && state.longestSessionAppName != null) {
                            "Max ${state.longestSessionMinutes}m (${state.longestSessionAppName})"
                        } else {
                            "Session continuity"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Productive vs Leisure Donut
        item {
            StaggeredEntrance(index = 2) {
                MindfulCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    ExpressiveEyebrowLabel("Attention Composition")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Productive vs. Leisure Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CategoryDonutChart(
                        productiveMinutes = state.productiveMinutes,
                        neutralMinutes = state.neutralMinutes,
                        distractingMinutes = state.distractingMinutes,
                        selectedCategory = state.selectedDonutCategory,
                        onSelectCategory = onSelectDonutCategory
                    )
                }
            }
        }

        // 24-Hour Circadian Rhythm Card
        item {
            StaggeredEntrance(index = 3) {
                MindfulCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            ExpressiveEyebrowLabel("24-Hour Rhythm")
                            Text(
                                text = "When You Use Your Phone",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        state.peakHour?.let { peak ->
                            Surface(
                                shape = CircleShape,
                                color = MindfulTheme.colors.accentGoldContainer
                            ) {
                                Text(
                                    text = "Peak ${formatHourRange(peak)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MindfulTheme.colors.accentGoldText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HourlyRhythmChart(
                        hourlyMinutes = state.hourlyMinutes,
                        peakHour = state.peakHour
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OverviewPhaseChip(Icons.Rounded.WbTwilight, "Morning", state.morningMinutes, Modifier.weight(1f))
                        OverviewPhaseChip(Icons.Rounded.LightMode, "Afternoon", state.afternoonMinutes, Modifier.weight(1f))
                        OverviewPhaseChip(Icons.Rounded.NightsStay, "Evening", state.eveningMinutes, Modifier.weight(1f))
                        OverviewPhaseChip(
                            Icons.Rounded.Bedtime,
                            "Night",
                            state.lateNightMinutes,
                            Modifier.weight(1f),
                            MindfulTheme.colors.distractingWarm
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewBentoCard(
    icon: ImageVector,
    tint: Color,
    eyebrow: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    MindfulCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveEyebrowLabel(eyebrow)
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MindfulTheme.colors.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverviewPhaseChip(
    icon: ImageVector,
    label: String,
    minutes: Int,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = formatDurationMinutes(minutes),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MindfulTheme.colors.mutedText,
                maxLines = 1
            )
        }
    }
}

private fun categoryVisuals(category: DetailedAppCategory): Pair<ImageVector, Color> = when (category) {
    DetailedAppCategory.ENTERTAINMENT -> Icons.Rounded.SportsEsports to ChartEntertainment
    DetailedAppCategory.SOCIAL -> Icons.Rounded.Groups to ChartSocial
    DetailedAppCategory.WEB_SEARCH -> Icons.Rounded.Public to ChartWebSearch
    DetailedAppCategory.PRODUCTIVITY -> Icons.AutoMirrored.Rounded.MenuBook to ChartProductivity
    DetailedAppCategory.UTILITIES -> Icons.Rounded.Build to ChartUtilities
    DetailedAppCategory.OTHERS -> Icons.Rounded.MoreHoriz to ChartOthers
}
