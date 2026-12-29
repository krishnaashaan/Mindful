package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DetailedStatsTab
import com.example.domain.model.StatsPeriod
import com.example.ui.components.GradientScreenTimeBarChart
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.WeeklyWellbeingRecapCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.StatisticsUiState
import kotlin.math.abs

@Composable
fun StatisticsScreen(
    state: StatisticsUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectBar: (Int) -> Unit,
    onOpenDetailedStats: (DetailedStatsTab) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRetry: () -> Unit
) {
    val selectedPoint = state.selectedBarIndex?.let { state.chartPoints.getOrNull(it) }
    val animatedUsageMinutes by animateIntAsState(
        targetValue = selectedPoint?.totalMinutes ?: state.averageDailyMinutes,
        label = "statistics_usage_minutes"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: "Statistics" + subtitle + Calendar action
            item {
                StaggeredEntrance(index = 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.stats_title),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "A deeper look at your digital habits",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        IconButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.testTag("stats_calendar_today_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Jump to current period",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // 4-Segment Period Selector: Day | Week | Month | Year
            item {
                StaggeredEntrance(index = 1) {
                    MindfulSegmentedPill(
                        options = StatsPeriod.entries.map { it.label },
                        selectedIndex = StatsPeriod.entries.indexOf(state.period),
                        onOptionSelected = { idx -> onSelectPeriod(StatsPeriod.entries[idx]) },
                        testTagPrefix = "stats_period"
                    )
                    AnimatedVisibility(visible = state.isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // Date Range Navigator: < Dec 9 – Dec 15 >
            item {
                StaggeredEntrance(index = 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onStepPeriod(-1) },
                            modifier = Modifier.testTag("stats_prev_period_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous period",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = state.periodLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(
                            onClick = { onStepPeriod(1) },
                            enabled = state.offsetPeriods < 0,
                            modifier = Modifier.testTag("stats_next_period_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next period",
                                tint = if (state.offsetPeriods < 0) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MindfulTheme.colors.subtleText.copy(alpha = 0.35f)
                                }
                            )
                        }
                    }
                }
            }

            if (state.loadError != null) {
                item {
                    MindfulCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.62f)) {
                        Text(
                            state.loadError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRetry, shape = CircleShape) { Text("Try again") }
                    }
                }
            }

            // Usage permission card when needed
            if (!state.hasUsagePermission) {
                item {
                    StaggeredEntrance(index = 3) {
                        MindfulCard(
                            cornerRadius = 24.dp,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("stats_permission_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Usage Access Needed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Enable Usage Access in Android Settings to unlock live charts, trends, categories, and heatmaps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onGrantUsageAccess,
                                shape = CircleShape,
                                modifier = Modifier.testTag("stats_grant_access_button")
                            ) {
                                Text("Grant Usage Access")
                            }
                        }
                    }
                }
            }

            // Primary Avg. Screen Time Card with Lavender Gradient Bar Chart
            item {
                StaggeredEntrance(index = 3) {
                    MindfulCard(
                        cornerRadius = 26.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                selectedPoint != null -> "Selected • ${selectedPoint.subtitleDate}"
                                state.period == StatsPeriod.DAY -> "Total Screen Time"
                                else -> "Avg. Screen Time"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatDurationMinutes(animatedUsageMinutes),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedPoint == null && state.period != StatsPeriod.DAY) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "/ day",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MindfulTheme.colors.mutedText,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }

                        val delta = state.percentChangeVsPrevious
                        if (delta != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val isBetter = delta <= 0
                            val comparisonLabel = when (state.period) {
                                StatsPeriod.DAY -> "vs. previous day"
                                StatsPeriod.WEEK -> "vs. previous week"
                                StatsPeriod.MONTH -> "vs. previous month"
                                StatsPeriod.YEAR -> "vs. previous year"
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isBetter) {
                                        Icons.AutoMirrored.Rounded.TrendingDown
                                    } else {
                                        Icons.AutoMirrored.Rounded.TrendingUp
                                    },
                                    contentDescription = null,
                                    tint = if (isBetter) {
                                        MindfulTheme.colors.productiveSage
                                    } else {
                                        MindfulTheme.colors.distractingWarm
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (delta > 0) "+$delta%" else "$delta%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isBetter) {
                                        MindfulTheme.colors.productiveSage
                                    } else {
                                        MindfulTheme.colors.distractingWarm
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = comparisonLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        }

                        AnimatedVisibility(visible = selectedPoint != null) {
                            selectedPoint?.let { pt ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            append("${pt.subtitleDate}: ${formatDurationMinutes(pt.totalMinutes)}")
                                            if (pt.productiveMinutes > 0 || pt.distractingMinutes > 0) {
                                                append("  •  Prod ${formatDurationMinutes(pt.productiveMinutes)}")
                                                append("  •  Leisure ${formatDurationMinutes(pt.distractingMinutes)}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (state.chartPoints.isNotEmpty()) {
                            GradientScreenTimeBarChart(
                                points = state.chartPoints,
                                goalMinutes = if (state.period == StatsPeriod.DAY) {
                                    (state.dailyGoalMinutes / 6).coerceAtLeast(15)
                                } else {
                                    state.dailyGoalMinutes
                                },
                                selectedIndex = state.selectedBarIndex,
                                onBarSelected = onSelectBar
                            )
                        }
                    }
                }
            }

            // 2x2 Summary Bento Grid: Total Time, Goal Met, Change, Productive
            item {
                StaggeredEntrance(index = 4) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatsCompactMetricCard(
                                icon = Icons.Rounded.Schedule,
                                iconTint = MaterialTheme.colorScheme.primary,
                                label = "Total Time",
                                value = formatDurationMinutes(state.totalMinutes),
                                modifier = Modifier.weight(1f)
                            )
                            StatsCompactMetricCard(
                                icon = Icons.Rounded.TrackChanges,
                                iconTint = MaterialTheme.colorScheme.secondary,
                                label = "Goal Met",
                                value = "${state.goalsMetCount} / ${state.totalDaysInPeriod} ${if (state.totalDaysInPeriod == 1) "day" else "days"}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val deltaMins = state.deltaMinutes
                            val changeText = when {
                                deltaMins == null -> "--"
                                deltaMins == 0 -> "0m"
                                deltaMins < 0 -> "-${formatDurationMinutes(abs(deltaMins))}"
                                else -> "+${formatDurationMinutes(deltaMins)}"
                            }
                            StatsCompactMetricCard(
                                icon = if ((deltaMins ?: 0) <= 0) {
                                    Icons.AutoMirrored.Rounded.TrendingDown
                                } else {
                                    Icons.AutoMirrored.Rounded.TrendingUp
                                },
                                iconTint = if ((deltaMins ?: 0) <= 0) {
                                    MindfulTheme.colors.productiveSage
                                } else {
                                    MindfulTheme.colors.distractingWarm
                                },
                                label = "Change",
                                value = changeText,
                                modifier = Modifier.weight(1f)
                            )
                            StatsCompactMetricCard(
                                icon = Icons.Rounded.Percent,
                                iconTint = MaterialTheme.colorScheme.primary,
                                label = "Productive",
                                value = "${state.productivePercent}%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Weekly Insight Interactive Banner -> Detailed Statistics
            item {
                StaggeredEntrance(index = 5) {
                    val insightHeadline = when (state.period) {
                        StatsPeriod.DAY -> "Daily Insight"
                        StatsPeriod.WEEK -> "Weekly Insight"
                        StatsPeriod.MONTH -> "Monthly Insight"
                        StatsPeriod.YEAR -> "Yearly Insight"
                    }
                    val insightSummary = when {
                        !state.hasUsagePermission -> "Grant Usage Access to unlock trend curves, heatmaps, and category insights."
                        state.percentChangeVsPrevious != null && state.percentChangeVsPrevious <= -5 ->
                            "Your screen time is ${-state.percentChangeVsPrevious}% lower than last period. Great progress!"
                        state.percentChangeVsPrevious != null && state.percentChangeVsPrevious >= 10 ->
                            "Screen time rose +${state.percentChangeVsPrevious}% vs. last period. Tap to inspect trends."
                        state.insights.isNotEmpty() -> state.insights.first().body
                        else -> "Explore curvy usage trends, category breakdowns, and daily activity heatmaps."
                    }

                    MindfulCard(
                        cornerRadius = 24.dp,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        onClick = { onOpenDetailedStats(DetailedStatsTab.TRENDS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_weekly_insight_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = insightHeadline,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = insightSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open Detailed Statistics",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Weekly Wellbeing Recap Summary Card on Week tab
            if (state.period == StatsPeriod.WEEK && state.weeklyRecap != null) {
                item {
                    StaggeredEntrance(index = 6) {
                        WeeklyWellbeingRecapCard(
                            recap = state.weeklyRecap,
                            initiallyExpanded = true
                        )
                    }
                }
            }

            // Quick-Access Detailed Statistics Shortcuts (Apps, Categories, Trends)
            item {
                StaggeredEntrance(index = 6) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailedShortcutChip(
                            icon = Icons.Rounded.Apps,
                            label = "Apps",
                            onClick = { onOpenDetailedStats(DetailedStatsTab.APPS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_shortcut_apps")
                        )
                        DetailedShortcutChip(
                            icon = Icons.Rounded.Category,
                            label = "Categories",
                            onClick = { onOpenDetailedStats(DetailedStatsTab.CATEGORIES) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_shortcut_categories")
                        )
                        DetailedShortcutChip(
                            icon = Icons.Rounded.Insights,
                            label = "Trends",
                            onClick = { onOpenDetailedStats(DetailedStatsTab.TRENDS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_shortcut_trends")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsCompactMetricCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    MindfulCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DetailedShortcutChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
