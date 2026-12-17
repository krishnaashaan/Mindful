package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.MindfulCard
import com.example.ui.components.XpPillBadge
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ProfileUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AppLimitsScreen(
    apps: List<AppUsageItem>,
    isAccessibilityEnabled: Boolean,
    hardBlockingEnabled: Boolean,
    strictModeEnabled: Boolean,
    onLoadApps: () -> Unit,
    onRequestHardBlocking: () -> Unit,
    onBack: () -> Unit,
    onUpdateApp: (AppUsageItem, AppCategory, Int?) -> Unit
) {
    LaunchedEffect(Unit) { onLoadApps() }
    var editingApp by remember { mutableStateOf<AppUsageItem?>(null) }
    val isHardBlockingActive = isAccessibilityEnabled && hardBlockingEnabled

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
                        modifier = Modifier.testTag("app_limits_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_limits_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isHardBlockingActive) {
                                "Apps are automatically paused when they hit their daily limit"
                            } else {
                                "Tap any app to set a daily limit or category"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            }

            item {
                MindfulCard(
                    containerColor = if (isHardBlockingActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    borderColor = if (isHardBlockingActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MindfulTheme.colors.cardBorder
                    },
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_limits_hard_block_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isHardBlockingActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isHardBlockingActive) Icons.Rounded.Block else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (isHardBlockingActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isHardBlockingActive && strictModeEnabled -> "Strict Hard Blocking Active"
                                    isHardBlockingActive -> "Hard Blocking Active"
                                    isAccessibilityEnabled -> "Hard Blocking Paused"
                                    else -> "Enable Hard Blocking"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isHardBlockingActive ->
                                        "Blocked apps are paused via Accessibility when limits are reached."
                                    isAccessibilityEnabled ->
                                        "Accessibility is granted. Tap Enable to resume enforcing limits."
                                    else ->
                                        "Grant Accessibility access to hard-block apps after their daily limit."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        if (!isHardBlockingActive) {
                            Button(
                                onClick = onRequestHardBlocking,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("app_limits_enable_hard_block_button")
                            ) {
                                Text("Enable", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (apps.isEmpty()) {
                item {
                    MindfulCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No launchable apps found yet. Tap back and return after apps finish loading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            } else {
                items(apps, key = { it.packageName }) { app ->
                    val limitFraction = app.usedFractionOfLimit
                    val statusColor = when {
                        app.isOverLimit -> MindfulTheme.colors.distractingWarm
                        app.isNearLimit -> MindfulTheme.colors.accentGoldText
                        app.dailyLimitMinutes != null -> MaterialTheme.colorScheme.primary
                        else -> MindfulTheme.colors.subtleText
                    }
                    MindfulCard(
                        onClick = { editingApp = app },
                        borderColor = if (app.isOverLimit) {
                            MindfulTheme.colors.distractingWarm.copy(alpha = 0.45f)
                        } else {
                            MindfulTheme.colors.cardBorder
                        },
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_limit_row_${app.packageName}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconAvatar(
                                    packageName = app.packageName,
                                    appName = app.appName,
                                    category = app.category,
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val subText = when {
                                        app.dailyLimitMinutes != null -> {
                                            val usedStr = formatDurationMinutes(app.totalMinutes)
                                            val limitStr = formatDurationMinutes(app.dailyLimitMinutes)
                                            "${app.category.displayName} • $usedStr / $limitStr today"
                                        }
                                        app.totalMinutes > 0 -> {
                                            "${app.category.displayName} • ${formatDurationMinutes(app.totalMinutes)} today"
                                        }
                                        else -> app.category.displayName
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                                Text(
                                    text = when {
                                        app.isOverLimit -> "Locked"
                                        app.dailyLimitMinutes != null -> "${formatDurationMinutes(app.remainingLimitMinutes ?: 0)} left"
                                        else -> "Set timer"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (app.isOverLimit) FontWeight.Bold else FontWeight.Medium,
                                    color = statusColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (app.dailyLimitMinutes != null) {
                                        statusColor.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (app.dailyLimitMinutes != null) {
                                                Icons.Rounded.HourglassBottom
                                            } else {
                                                Icons.Rounded.HourglassEmpty
                                            },
                                            contentDescription = "Set app timer",
                                            tint = if (app.dailyLimitMinutes != null) {
                                                statusColor
                                            } else {
                                                MindfulTheme.colors.mutedText
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (limitFraction != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AnimatedLinearProgress(
                                    progress = limitFraction.coerceAtLeast(if (app.totalTimeMillis > 0L) 0.04f else 0f),
                                    height = 6.dp,
                                    fillColor = statusColor
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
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
fun MyProgressScreen(
    state: ProfileUiState,
    onBack: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("my_progress_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.my_progress_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MindfulCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Longest Streak",
                            style = MaterialTheme.typography.labelMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.longestStreak} days",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    MindfulCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${state.levelInfo.totalXp} XP",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                MindfulCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Recent Daily Goals",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.recentDailyUsage.isEmpty()) {
                        Text(
                            text = "Your daily screen-time history will appear here once usage is recorded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    } else {
                        val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.recentDailyUsage.forEach { day ->
                                val formattedDay = remember(day.dateIso) {
                                    runCatching { LocalDate.parse(day.dateIso).format(dateFormatter) }
                                        .getOrDefault(day.dateIso)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (day.goalMet) {
                                                Icons.Rounded.CheckCircle
                                            } else {
                                                Icons.Rounded.RadioButtonUnchecked
                                            },
                                            contentDescription = null,
                                            tint = if (day.goalMet) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MindfulTheme.colors.subtleText
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = formattedDay,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${formatDurationMinutes(day.totalMinutes)} / ${formatDurationMinutes(day.goalMinutes)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                MindfulCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Recent XP Earned",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.recentXpTransactions.isEmpty()) {
                        Text(
                            text = "Complete a focus session or daily quest to start earning XP.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.recentXpTransactions.forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tx.source,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    XpPillBadge(xpAmount = tx.amount)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
