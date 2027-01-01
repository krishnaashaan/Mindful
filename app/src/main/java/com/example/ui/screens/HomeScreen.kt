package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChallengeEntity
import com.example.domain.model.AppCategory
import com.example.domain.model.AppUsageItem
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.LocalMotionEnabled
import com.example.ui.components.LocalMotionIntensity
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.ExpressiveEyebrowLabel
import com.example.ui.components.ExpressiveWavyProgressBar
import com.example.ui.components.MindfulCard
import com.example.ui.components.ScallopedLevelBadge
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.WeeklyWellbeingRecapCard
import com.example.ui.components.XpPillBadge
import com.example.ui.components.formatDurationMillis
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.MindfulCrestMark
import com.example.ui.components.MultiAppDonutChart
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.MindfulMotion
import com.example.ui.theme.expressiveGroupedCardShape
import com.example.ui.viewmodel.HomeUiState
import java.time.LocalDate
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAppUsage: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenFocus: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onClaimQuest: (String) -> Unit
) {
    val feedback = LocalMindfulFeedback.current
    val motionEnabled = LocalMotionEnabled.current
    val motionIntensity = LocalMotionIntensity.current
    var previousLevel by remember { mutableIntStateOf(state.levelInfo.level) }
    val levelPulse = remember { Animatable(1f) }
    LaunchedEffect(state.levelInfo.level) {
        if (state.levelInfo.level > previousLevel) {
            feedback?.perform(MindfulFeedbackEvent.LEVEL_UP)
            if (motionEnabled) {
                levelPulse.animateTo(1.1f, tween((180 * motionIntensity.scale).toInt()))
                levelPulse.animateTo(1f, tween((280 * motionIntensity.scale).toInt()))
            }
        }
        previousLevel = state.levelInfo.level
    }
    var previousStreak by remember { mutableIntStateOf(state.currentStreak) }
    val streakPulse = remember { Animatable(1f) }
    LaunchedEffect(state.currentStreak) {
        if (state.currentStreak > previousStreak) {
            if (state.currentStreak % 7 == 0) {
                feedback?.perform(MindfulFeedbackEvent.STREAK_MILESTONE)
            }
            if (motionEnabled) {
                streakPulse.animateTo(
                    1.1f,
                    tween((150 * motionIntensity.scale).toInt())
                )
                streakPulse.animateTo(
                    1f,
                    tween((260 * motionIntensity.scale).toInt())
                )
            }
        }
        previousStreak = state.currentStreak
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val artworkVariant = remember { LocalDate.now().dayOfYear % 4 }
        val heroHeight = (maxHeight * 0.4f).coerceIn(260.dp, 380.dp)
        val landscapeEntrance = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            if (motionEnabled) {
                landscapeEntrance.animateTo(
                    1f,
                    tween(
                        MindfulMotion.duration(620, motionIntensity, motionEnabled),
                        easing = FastOutSlowInEasing
                    )
                )
            } else {
                landscapeEntrance.snapTo(1f)
            }
        }
        val displayedMinutes by animateIntAsState(
            targetValue = state.todayMinutes,
            animationSpec = tween(
                MindfulMotion.duration(500, motionIntensity, motionEnabled),
                easing = FastOutSlowInEasing
            ),
            label = "home_screen_time_number"
        )
        val displayedXp by animateIntAsState(
            targetValue = state.levelInfo.totalXp,
            animationSpec = tween(
                MindfulMotion.duration(420, motionIntensity, motionEnabled),
                easing = FastOutSlowInEasing
            ),
            label = "home_xp_counter"
        )
        val ringColor by animateColorAsState(
            targetValue = when {
                state.isOverGoal -> MindfulTheme.colors.distractingWarm
                state.goalProgress >= 0.85f -> MindfulTheme.colors.streakWarm
                else -> MaterialTheme.colorScheme.primary
            },
            animationSpec = tween(
                MindfulMotion.duration(450, motionIntensity, motionEnabled),
                easing = FastOutSlowInEasing
            ),
            label = "home_usage_ring_color"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(heroHeight)) {
                    ScandinavianForestLandscape(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = landscapeEntrance.value
                            translationY = (1f - landscapeEntrance.value) * 14.dp.toPx()
                        },
                        bottomFadeColor = MaterialTheme.colorScheme.background,
                        alpha = 1f,
                        variant = artworkVariant
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        MindfulCrestMark(
                                            Modifier.size(26.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "M I N D F U L",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Surface(
                                onClick = onOpenSettings,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder.copy(alpha = 0.8f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Notifications,
                                        "Open reminders and settings",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(
                                tween(MindfulMotion.duration(420, motionIntensity, motionEnabled))
                            ) + slideInVertically(
                                animationSpec = tween(
                                    MindfulMotion.duration(420, motionIntensity, motionEnabled),
                                    easing = FastOutSlowInEasing
                                ),
                                initialOffsetY = { it / 7 }
                            )
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    state.greeting,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    "A more mindful tomorrow starts today.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
            if (!state.hasUsagePermission) item {
                MindfulCard(onClick = onGrantUsageAccess, containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .88f), borderColor = MaterialTheme.colorScheme.primary.copy(alpha = .35f), modifier = Modifier.testTag("home_permission_banner")) {
                    Text("Connect screen time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Allow usage access to see your daily progress and insights.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .8f))
                }
            }
            item {
                MindfulCard(onClick = onOpenStats, cornerRadius = 26.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .96f), modifier = Modifier.testTag("home_screen_time_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedCircularProgressRing(
                            progress = if (state.hasUsagePermission) state.goalProgress else 0f,
                            modifier = Modifier.size(132.dp), strokeWidth = 10.dp,
                            progressColor = ringColor
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (state.hasUsagePermission) formatDurationMinutes(displayedMinutes) else "--", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text("of ${formatDurationMinutes(state.dailyGoalMinutes)}", style = MaterialTheme.typography.labelSmall, color = MindfulTheme.colors.mutedText)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Today's screen time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            val delta = state.weeklyComparisonPercent
                            Text(
                                text = when { delta == null -> "Tracking your progress"; delta <= 0 -> "↓ ${-delta}% less than last week"; else -> "↑ $delta% more than last week" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if ((delta ?: 0) <= 0) MindfulTheme.colors.productiveSage else MindfulTheme.colors.distractingWarm
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HomeInsightChip(
                                    icon = Icons.Rounded.BarChart,
                                    label = "Peak",
                                    value = state.peakHour?.let(::formatPeakHour) ?: "No peak",
                                    modifier = Modifier.weight(1f)
                                )
                                HomeInsightChip(
                                    icon = Icons.Rounded.HourglassBottom,
                                    label = "Time left",
                                    value = formatDurationMinutes((state.dailyGoalMinutes - state.todayMinutes).coerceAtLeast(0)),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            item {
                val quest = state.dailyQuests.firstOrNull()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeDailyGoalCard(
                        quest = quest,
                        state = state,
                        onClick = onOpenChallenges,
                        modifier = Modifier.weight(1.1f)
                    )
                    HomeStreakCard(
                        streak = state.currentStreak,
                        onClick = onOpenChallenges,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MindfulCard(
                        onClick = onOpenAppUsage,
                        cornerRadius = 22.dp,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .96f),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("App usage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = MindfulTheme.colors.mutedText, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        if (state.topApps.isEmpty()) {
                            Text("Your most-used apps will appear here.", style = MaterialTheme.typography.bodySmall, color = MindfulTheme.colors.mutedText)
                        } else {
                            state.topApps.take(3).forEach { app ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AppIconAvatar(app.packageName, app.appName, app.category, size = 28.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(app.appName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(formatDurationMinutes(app.totalMinutes), style = MaterialTheme.typography.labelMedium, color = MindfulTheme.colors.mutedText)
                                }
                            }
                        }
                    }
                    MindfulCard(
                        onClick = onOpenStats,
                        cornerRadius = 22.dp,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .96f),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Usage by category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                            Icon(Icons.Rounded.ChevronRight, null, tint = MindfulTheme.colors.mutedText, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        MultiAppDonutChart(state.topApps, state.todayMinutes, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MockupQuickAction(Modifier.weight(1f), "Focus now", "25 min", Icons.Rounded.PlayArrow, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, onOpenFocus, "home_focus_launcher_card")
                    MockupQuickAction(Modifier.weight(1f), "App limits", "${state.configuredLimitsCount} apps limited", Icons.Rounded.HourglassTop, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, onOpenAppLimits, "home_app_limits_card")
                }
            }
            item {
                MindfulCard(onClick = onOpenStats, cornerRadius = 22.dp, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .96f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BarChart, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("This week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${formatDurationMinutes(state.todayMinutes)} today • ${state.totalAppLaunches} opens", style = MaterialTheme.typography.bodySmall, color = MindfulTheme.colors.mutedText)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MindfulTheme.colors.mutedText)
                    }
                }
            }
            item {
                MindfulCard(onClick = onOpenChallenges, cornerRadius = 22.dp, containerColor = MindfulTheme.colors.productiveSage.copy(alpha = .18f), borderColor = MindfulTheme.colors.productiveSage.copy(alpha = .42f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MindfulTheme.colors.productiveSage, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Time saved", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${formatDurationMinutes((state.dailyGoalMinutes - state.todayMinutes).coerceAtLeast(0))} under your daily goal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDailyGoalCard(
    quest: ChallengeEntity?,
    state: HomeUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (quest != null && quest.targetValue > 0) {
        (quest.currentValue.toFloat() / quest.targetValue).coerceIn(0f, 1f)
    } else {
        state.goalProgress
    }
    val percent = (progress * 100).toInt()
    MindfulCard(
        onClick = onClick,
        cornerRadius = 24.dp,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.testTag("home_daily_goal_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.TrackChanges,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Daily Goal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    "Stay under ${formatDurationMinutes(state.dailyGoalMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "$percent%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(10.dp))
        AnimatedLinearProgress(
            progress = if (state.hasUsagePermission) progress else 0f,
            height = 8.dp,
            fillColor = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HomeStreakCard(
    streak: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MindfulCard(
        onClick = onClick,
        cornerRadius = 24.dp,
        containerColor = MindfulTheme.colors.streakWarm.copy(alpha = 0.16f),
        borderColor = MindfulTheme.colors.streakWarm.copy(alpha = 0.3f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.testTag("home_streak_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MindfulTheme.colors.streakWarm.copy(alpha = 0.18f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = MindfulTheme.colors.streakWarm,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "$streak",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Day streak",
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
        }
    }
}

@Composable
private fun HomeInsightChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MindfulTheme.colors.accentGoldText,
                modifier = Modifier.size(17.dp)
            )
            Column {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 1
                )
                Text(
                    value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatPeakHour(hour: Int): String {
    val normalized = hour.coerceIn(0, 23)
    val displayHour = when (val twelveHour = normalized % 12) {
        0 -> 12
        else -> twelveHour
    }
    val suffix = if (normalized < 12) "AM" else "PM"
    return "$displayHour $suffix"
}

@Composable
private fun MockupQuickAction(modifier: Modifier, title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, container: Color, content: Color, onClick: () -> Unit, testTag: String) {
    MindfulCard(onClick = onClick, cornerRadius = 22.dp, containerColor = container, borderColor = if (container == MaterialTheme.colorScheme.primary) container else MindfulTheme.colors.cardBorder, modifier = modifier.testTag(testTag), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = content.copy(alpha = .16f), modifier = Modifier.size(36.dp)) { Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = content, modifier = Modifier.size(20.dp)) } }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = content, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = .8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LegacyHomeScreen(
    state: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAppUsage: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenFocus: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onClaimQuest: (String) -> Unit
) {
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.formattedDate.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MindfulTheme.colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Here is your digital wellbeing snapshot.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Expressive pill streak badge (+ Streak Freeze frost indicator)
                        Surface(
                            shape = CircleShape,
                            color = if (state.isYesterdayFrozen) {
                                Color(0xFF72C6E8).copy(alpha = 0.22f)
                            } else {
                                MindfulTheme.colors.accentGoldContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (state.isYesterdayFrozen) {
                                    Color(0xFF72C6E8).copy(alpha = 0.65f)
                                } else {
                                    MindfulTheme.colors.accentGold.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Current streak",
                                    tint = MindfulTheme.colors.streakWarm,
                                    modifier = Modifier.size(18.dp).graphicsLayer {
                                        scaleX = streakPulse.value
                                        scaleY = streakPulse.value
                                    }
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${state.currentStreak}d",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MindfulTheme.colors.accentGoldText
                                )
                                if (state.streakFreezeCount > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = "${state.streakFreezeCount} Streak Freezes equipped",
                                        tint = Color(0xFF72C6E8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "${state.streakFreezeCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF72C6E8)
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = onOpenSettings,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_notifications_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Reminders and settings",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Permission Banner if Usage Access is not yet granted
            if (!state.hasUsagePermission) {
                item {
                    MindfulCard(
                        cornerRadius = 26.dp,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.testTag("home_permission_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_usage_banner_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.home_usage_banner_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                            Button(
                                onClick = onGrantUsageAccess,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("home_enable_usage_button")
                            ) {
                                Text("Enable", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Weekly Wellbeing Recap — Expanded automatically on Sundays, collapsible preview any day
            state.weeklyRecap?.let { recap ->
                item {
                    StaggeredEntrance(index = 0) {
                        WeeklyWellbeingRecapCard(
                            recap = recap,
                            initiallyExpanded = recap.isSunday
                        )
                    }
                }
            }

            item {
                val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                MindfulCard(
                    onClick = onOpenStats,
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_screen_time_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(primaryGlow, Color.Transparent),
                                    radius = 520f
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.home_screen_time_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val delta = state.weeklyComparisonPercent
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if ((delta ?: 0) <= 0) {
                                                Icons.AutoMirrored.Rounded.TrendingDown
                                            } else {
                                                Icons.AutoMirrored.Rounded.TrendingUp
                                            },
                                            contentDescription = null,
                                            tint = if ((delta ?: 0) <= 0) {
                                                MindfulTheme.colors.productiveSage
                                            } else {
                                                MindfulTheme.colors.distractingWarm
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when {
                                                delta == null -> "Weekly trend"
                                                delta > 0 -> "+$delta% vs last wk"
                                                else -> "$delta% vs last wk"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AnimatedCircularProgressRing(
                                    progress = if (state.hasUsagePermission) state.goalProgress else 0f,
                                    modifier = Modifier.size(144.dp),
                                    strokeWidth = 12.dp,
                                    progressColor = if (state.isOverGoal) {
                                        MindfulTheme.colors.distractingWarm
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    wavyWhenActive = state.hasUsagePermission && state.todayMinutes > 0
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (state.hasUsagePermission) {
                                                formatDurationMinutes(state.todayMinutes)
                                            } else "--",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "of ${formatDurationMinutes(state.dailyGoalMinutes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MindfulTheme.colors.mutedText
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(18.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    BalanceSplitRow(
                                        label = "Productive",
                                        value = if (state.hasUsagePermission) {
                                            formatDurationMinutes(state.productiveMinutes)
                                        } else "--",
                                        dotColor = MindfulTheme.colors.productiveSage
                                    )
                                    BalanceSplitRow(
                                        label = "Leisure",
                                        value = if (state.hasUsagePermission) {
                                            formatDurationMinutes(state.distractingMinutes)
                                        } else "--",
                                        dotColor = MindfulTheme.colors.distractingWarm
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = "Explore deep analytics",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Open statistics",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Calm App Limits Status Strip (shown whenever user has configured soft daily app limits)
            if (state.configuredLimitsCount > 0) {
                item {
                    val hasExceeded = state.exceededLimitApps.isNotEmpty()
                    val hasNear = state.nearLimitApps.isNotEmpty()
                    val accentColor = when {
                        hasExceeded -> MindfulTheme.colors.distractingWarm
                        hasNear -> MindfulTheme.colors.accentGoldText
                        else -> MindfulTheme.colors.productiveSage
                    }
                    val headline = when {
                        hasExceeded -> {
                            val names = state.exceededLimitApps.take(2).joinToString(" & ") { it.appName }
                            if (state.isHardBlockingActive) {
                                "Limit reached (blocked): $names"
                            } else {
                                "Daily limit reached: $names"
                            }
                        }
                        hasNear -> {
                            val first = state.nearLimitApps.first()
                            "${first.appName} has ${first.remainingLimitMinutes ?: 0}m left today"
                        }
                        else -> {
                            val count = state.configuredLimitsCount
                            "All $count app ${if (count == 1) "limit" else "limits"} on track"
                        }
                    }
                    MindfulCard(
                        onClick = onOpenAppLimits,
                        cornerRadius = 22.dp,
                        containerColor = accentColor.copy(alpha = 0.12f),
                        borderColor = accentColor.copy(alpha = 0.30f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_app_limits_status_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = headline,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.isHardBlockingActive) {
                                        "Hard blocking active • Tap to manage limits"
                                    } else {
                                        "Tap to review or adjust daily app limits"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open app limits",
                                tint = MindfulTheme.colors.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MindfulCard(
                        onClick = onOpenStats,
                        cornerRadius = 26.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_mindful_score_card")
                    ) {
                        Text(
                            text = "MINDFUL SCORE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MindfulTheme.colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.mindfulScore > 0) "${state.mindfulScore}" else "--",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = state.mindfulScoreLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                                Text(
                                    text = "out of 100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        }
                    }

                    // Right: Quick Focus Expressive Pill Action + Pickups
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MindfulCard(
                            onClick = onOpenFocus,
                            cornerRadius = 22.dp,
                            containerColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_focus_launcher_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Focus Now",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "25m • +50 XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Start focus",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        MindfulCard(
                            onClick = onOpenStats,
                            cornerRadius = 22.dp,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (state.hasUsagePermission) {
                                            "${state.totalAppLaunches} opens"
                                        } else "Activity",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (state.averageSessionSeconds > 0) {
                                            val avgM = state.averageSessionSeconds / 60
                                            if (avgM > 0) "${avgM}m avg visit" else "${state.averageSessionSeconds}s avg visit"
                                        } else "Tap for details",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expressive Level & Wavy XP Progress Card
            item {
                StaggeredEntrance(index = 3) {
                    MindfulCard(
                        cornerRadius = 26.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_level_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScallopedLevelBadge(
                                level = state.levelInfo.level,
                                size = 56.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = levelPulse.value
                                    scaleY = levelPulse.value
                                }
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Level ${state.levelInfo.level} • ${state.levelInfo.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${numberFormat.format(displayedXp)} / ${numberFormat.format(state.levelInfo.nextLevelTargetXp)} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MindfulTheme.colors.mutedText
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                ExpressiveWavyProgressBar(
                                    progress = state.levelInfo.progressFraction.coerceAtLeast(0.06f),
                                    height = 14.dp,
                                    waveColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Daily Goals — Automatic End-of-Day Settlement (10:00 PM) + Interactive Progress Stack
            item {
                StaggeredEntrance(index = 4) {
                    val dailyQuests = state.dailyQuests
                    val totalDailyXp = dailyQuests.sumOf { it.xpReward }
                    val earnedDailyXp = dailyQuests.filter { it.claimed }.sumOf { it.xpReward }
                    val queuedXp = dailyQuests.filter { it.completed && !it.claimed }.sumOf { it.xpReward }
                    val allClaimed = dailyQuests.isNotEmpty() && dailyQuests.all { it.claimed }
                    val allMet = dailyQuests.isNotEmpty() && state.completedQuestsCount == dailyQuests.size

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_daily_goals_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ExpressiveEyebrowLabel(
                                    text = "TODAY'S TARGETS",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.home_daily_goals_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (allMet) {
                                            MindfulTheme.colors.productiveSage.copy(alpha = 0.2f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = if (allMet) {
                                                "All ${dailyQuests.size} Met"
                                            } else {
                                                "${state.completedQuestsCount}/${dailyQuests.size} On Track"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (allMet) {
                                                MindfulTheme.colors.productiveSage
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = onOpenChallenges,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("home_see_all_quests_button")
                            ) {
                                Text("All Quests", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (dailyQuests.isEmpty()) {
                            MindfulCard(
                                cornerRadius = 24.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Your daily wellbeing goals will appear here once synced.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        } else {
                            val totalCards = dailyQuests.size + 1
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                // Top Summary Strip: 3-segment completion bar + Automatic 10 PM Settlement status
                                MindfulCard(
                                    shape = expressiveGroupedCardShape(0, totalCards),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    allClaimed -> Icons.Rounded.CheckCircle
                                                    state.isInEveningSettlementWindow -> Icons.Rounded.AutoAwesome
                                                    else -> Icons.Rounded.NightsStay
                                                },
                                                contentDescription = null,
                                                tint = when {
                                                    allClaimed -> MindfulTheme.colors.productiveSage
                                                    queuedXp > 0 -> MindfulTheme.colors.accentGoldText
                                                    else -> MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = when {
                                                    allClaimed -> "Settled tonight • +$earnedDailyXp XP"
                                                    state.isInEveningSettlementWindow && earnedDailyXp > 0 ->
                                                        "Auto-settled • +$earnedDailyXp / $totalDailyXp XP"
                                                    queuedXp > 0 -> "+$queuedXp XP queued for 10 PM"
                                                    else -> "Auto-settles at 10:00 PM"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when {
                                                    allClaimed -> MindfulTheme.colors.productiveSage
                                                    queuedXp > 0 -> MindfulTheme.colors.accentGoldText
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (state.isInEveningSettlementWindow) {
                                                MindfulTheme.colors.productiveSage.copy(alpha = 0.2f)
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            }
                                        ) {
                                            Text(
                                                text = if (state.isInEveningSettlementWindow) "Settling" else "Auto 10 PM",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (state.isInEveningSettlementWindow) {
                                                    MindfulTheme.colors.productiveSage
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Segmented progress strip reflecting each daily goal's live status
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        dailyQuests.forEach { quest ->
                                            val isExceeded = quest.unitLabel == "min" && quest.currentValue > quest.targetValue
                                            val segmentColor = when {
                                                quest.claimed -> MindfulTheme.colors.productiveSage
                                                quest.completed -> MindfulTheme.colors.accentGold
                                                isExceeded -> MindfulTheme.colors.distractingWarm
                                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(segmentColor)
                                            )
                                        }
                                    }
                                }

                                // Individual Goal Cards with live progress bars, remaining budget & automatic settlement status
                                dailyQuests.forEachIndexed { idx, quest ->
                                    val shape = expressiveGroupedCardShape(idx + 1, totalCards)
                                    MindfulCard(
                                        shape = shape,
                                        containerColor = if (quest.claimed) {
                                            MindfulTheme.colors.productiveSage.copy(alpha = 0.08f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                        onClick = {
                                            when {
                                                quest.metricKey == "focus_count" && !quest.completed -> onOpenFocus()
                                                else -> onOpenChallenges()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_quest_${quest.metricKey}")
                                    ) {
                                        DailyQuestRowContent(
                                            quest = quest,
                                            hasUsagePermission = state.hasUsagePermission,
                                            isInSettlementWindow = state.isInEveningSettlementWindow
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Most Used Applications Preview
            item {
                MindfulCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_most_used_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_most_used_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onOpenAppUsage,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("home_see_all_apps_button")
                        ) {
                            Text("See All", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (state.topApps.isEmpty()) {
                        Text(
                            text = if (state.hasUsagePermission) {
                                "No app activity recorded yet today. Check back after using your device."
                            } else {
                                "Grant Usage Access to view your most-used apps automatically."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            state.topApps.forEach { app ->
                                CompactAppUsageRow(app = app, onClick = onOpenAppUsage)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceSplitRow(
    label: String,
    value: String,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MindfulTheme.colors.mutedText
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DailyQuestRowContent(
    quest: ChallengeEntity,
    hasUsagePermission: Boolean,
    isInSettlementWindow: Boolean
) {
    val isQueuedForSettlement = quest.completed && !quest.claimed
    val isMinuteBudget = quest.unitLabel == "min"
    val isOverBudget = isMinuteBudget && quest.currentValue > quest.targetValue
    val rawRatio = if (quest.targetValue > 0) {
        quest.currentValue.toFloat() / quest.targetValue.toFloat()
    } else 0f
    val progress = rawRatio.coerceIn(0f, 1f)

    val icon = when {
        quest.claimed -> Icons.Rounded.CheckCircle
        isOverBudget -> Icons.Rounded.WarningAmber
        quest.metricKey == "screen_time" -> Icons.Rounded.TrackChanges
        quest.metricKey == "social_time" -> Icons.Rounded.HourglassTop
        else -> Icons.Rounded.Timer
    }

    val accentColor = when {
        quest.claimed -> MindfulTheme.colors.productiveSage
        isQueuedForSettlement -> MindfulTheme.colors.accentGoldText
        isOverBudget -> MindfulTheme.colors.distractingWarm
        quest.metricKey == "social_time" -> MindfulTheme.colors.accentGoldText
        else -> MaterialTheme.colorScheme.primary
    }

    val barColor = when {
        quest.claimed -> MindfulTheme.colors.productiveSage
        isOverBudget -> MindfulTheme.colors.distractingWarm
        isMinuteBudget && rawRatio >= 0.8f -> MindfulTheme.colors.accentGold
        isQueuedForSettlement -> MindfulTheme.colors.accentGold
        else -> MaterialTheme.colorScheme.primary
    }

    val metricSubtitle = when {
        isMinuteBudget && !hasUsagePermission -> "Grant Usage Access to track live progress"
        isMinuteBudget && isOverBudget -> {
            val overBy = (quest.currentValue - quest.targetValue).coerceAtLeast(1)
            "${formatDurationMinutes(quest.currentValue)} / ${formatDurationMinutes(quest.targetValue)} • Over by ${formatDurationMinutes(overBy)}"
        }
        isMinuteBudget -> {
            val left = (quest.targetValue - quest.currentValue).coerceAtLeast(0)
            "${formatDurationMinutes(quest.currentValue)} / ${formatDurationMinutes(quest.targetValue)} • ${formatDurationMinutes(left)} left"
        }
        quest.claimed -> "${quest.currentValue} / ${quest.targetValue} ${quest.unitLabel} • Settled"
        quest.completed -> "${quest.currentValue} / ${quest.targetValue} ${quest.unitLabel} • Awards at 10 PM"
        else -> "${quest.currentValue} / ${quest.targetValue} ${quest.unitLabel} • Tap to start focus"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = if (quest.completed) "Goal met" else "Goal in progress",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isQueuedForSettlement || quest.claimed) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = metricSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverBudget) {
                        MindfulTheme.colors.distractingWarm
                    } else {
                        MindfulTheme.colors.mutedText
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val badgeKey = when {
                quest.claimed -> "claimed"
                isOverBudget -> "over"
                isQueuedForSettlement -> "queued"
                quest.metricKey == "focus_count" -> "focus"
                else -> "xp"
            }

            AnimatedContent(
                targetState = badgeKey,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dailyGoalStatusPill"
            ) { stateKey ->
                when (stateKey) {
                    "claimed" -> XpPillBadge(xpAmount = quest.xpReward, claimed = true)
                    "over" -> Surface(
                        shape = CircleShape,
                        color = MindfulTheme.colors.distractingWarm.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Over limit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MindfulTheme.colors.distractingWarm,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    "queued" -> Surface(
                        shape = CircleShape,
                        color = MindfulTheme.colors.accentGoldContainer
                    ) {
                        Text(
                            text = if (isInSettlementWindow) "Settling +${quest.xpReward}" else "+${quest.xpReward} • 10 PM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MindfulTheme.colors.accentGoldText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    "focus" -> Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Start +${quest.xpReward}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    else -> XpPillBadge(xpAmount = quest.xpReward, claimed = false)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedLinearProgress(
            progress = if (isOverBudget) 1f else progress,
            height = 6.dp,
            fillColor = barColor
        )
    }
}

@Composable
private fun CompactAppUsageRow(
    app: AppUsageItem,
    onClick: () -> Unit
) {
    val barColor = when (app.category) {
        AppCategory.PRODUCTIVE -> MindfulTheme.colors.productiveSage
        AppCategory.DISTRACTING -> MindfulTheme.colors.distractingWarm
        AppCategory.NEUTRAL -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatDurationMillis(app.totalTimeMillis),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            AnimatedLinearProgress(
                progress = (app.percentageOfTotal / 100f).coerceIn(0.05f, 1f),
                height = 7.dp,
                fillColor = barColor
            )
        }
    }
}
