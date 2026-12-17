package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageFilter
import com.example.domain.model.AppUsageItem
import com.example.domain.model.StatsPeriod
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.AppTimerPickerDialog
import com.example.ui.components.ExpressiveEyebrowLabel
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.formatDurationMillis
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.expressiveGroupedCardShape
import com.example.ui.viewmodel.StatisticsUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AppUsageScreen(
    state: StatisticsUiState,
    isHardBlockingActive: Boolean = false,
    onBack: () -> Unit,
    onSelectFilter: (AppUsageFilter) -> Unit,
    onUpdateApp: (AppUsageItem, AppCategory, Int?) -> Unit
) {
    var editingApp by remember { mutableStateOf<AppUsageItem?>(null) }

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("app_usage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        ExpressiveEyebrowLabel(state.periodLabel, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(R.string.app_usage_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item {
                MindfulSegmentedPill(
                    options = AppUsageFilter.entries.map { it.label },
                    selectedIndex = AppUsageFilter.entries.indexOf(state.appFilter),
                    onOptionSelected = { idx -> onSelectFilter(AppUsageFilter.entries[idx]) },
                    testTagPrefix = "app_usage_filter"
                )
            }

            if (state.filteredApps.isEmpty()) {
                item {
                    MindfulCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (state.hasUsagePermission) {
                                "No apps match this filter for the selected period."
                            } else {
                                "Grant Usage Access from Home or Settings to view detailed per-app usage, launch counts, and session timestamps."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            } else {
                itemsIndexed(state.filteredApps, key = { _, app -> app.packageName }) { idx, app ->
                    AppUsageDetailRowCard(
                        app = app,
                        isDailyPeriod = state.period == StatsPeriod.DAY,
                        shape = expressiveGroupedCardShape(idx, state.filteredApps.size, outerRadius = 24.dp, innerRadius = 10.dp),
                        onClick = { editingApp = app }
                    )
                }
            }
        }
    }

    editingApp?.let { app ->
        AppDetailAndLimitDialog(
            app = app,
            isHardBlockingActive = isHardBlockingActive,
            onDismiss = { editingApp = null },
            onSave = { category, limit ->
                onUpdateApp(app, category, limit)
                editingApp = null
            }
        )
    }
}

@Composable
private fun AppUsageDetailRowCard(
    app: AppUsageItem,
    isDailyPeriod: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    val barColor = when (app.category) {
        AppCategory.PRODUCTIVE -> MindfulTheme.colors.productiveSage
        AppCategory.DISTRACTING -> MindfulTheme.colors.distractingWarm
        AppCategory.NEUTRAL -> MaterialTheme.colorScheme.primary
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }
    val lastUsedText = remember(app.lastTimeUsedMillis) {
        if (app.lastTimeUsedMillis > 0L) {
            Instant.ofEpochMilli(app.lastTimeUsedMillis)
                .atZone(ZoneId.systemDefault())
                .format(timeFormatter)
        } else null
    }

    MindfulCard(
        shape = shape,
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_usage_row_${app.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconAvatar(
                packageName = app.packageName,
                appName = app.appName,
                category = app.category,
                size = 44.dp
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
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatDurationMillis(app.totalTimeMillis),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${app.percentageOfTotal}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MindfulTheme.colors.mutedText
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedLinearProgress(
                    progress = (app.percentageOfTotal / 100f).coerceIn(0.05f, 1f),
                    height = 7.dp,
                    fillColor = barColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = buildString {
                            append(app.category.displayName)
                            if (app.launchCount > 0) append(" • ${app.launchCount} opens")
                            if (app.averageSessionMillis > 0L) append(" • Avg ${formatDurationMillis(app.averageSessionMillis)}")
                            if (lastUsedText != null) append(" • $lastUsedText")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MindfulTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    app.dailyLimitMinutes?.let { limit ->
                        val showOverLimit = isDailyPeriod && app.isOverLimit
                        Text(
                            text = when {
                                showOverLimit -> "Over ${formatDurationMinutes(limit)} limit"
                                isDailyPeriod -> "Limit ${formatDurationMinutes(limit)}"
                                else -> "Daily limit ${formatDurationMinutes(limit)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (showOverLimit) FontWeight.Bold else FontWeight.Normal,
                            color = if (showOverLimit) {
                                MindfulTheme.colors.distractingWarm
                            } else {
                                MindfulTheme.colors.accentGoldText
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            val hasLimit = app.dailyLimitMinutes != null
            Icon(
                imageVector = if (hasLimit) Icons.Rounded.HourglassBottom else Icons.Rounded.HourglassEmpty,
                contentDescription = "Set app timer",
                tint = when {
                    isDailyPeriod && app.isOverLimit -> MindfulTheme.colors.distractingWarm
                    hasLimit -> MaterialTheme.colorScheme.primary
                    else -> MindfulTheme.colors.subtleText
                },
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun AppDetailAndLimitDialog(
    app: AppUsageItem,
    isHardBlockingActive: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (AppCategory, Int?) -> Unit
) {
    AppTimerPickerDialog(
        app = app,
        isHardBlockingActive = isHardBlockingActive,
        onDismiss = onDismiss,
        onSave = onSave
    )
}
