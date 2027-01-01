package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChallengeEntity
import com.example.data.local.CustomDailyGoal
import com.example.domain.model.AppUsageItem
import com.example.domain.model.ChallengeType
import com.example.domain.model.ConsistencyRating
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ChallengesUiState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ChallengesScreen(
    state: ChallengesUiState,
    manageableApps: List<AppUsageItem>,
    onSelectTab: (ChallengeType) -> Unit,
    onClaimChallenge: (String) -> Unit,
    onTogglePlannedBreak: (String) -> Unit,
    onLoadManageableApps: () -> Unit,
    onCreateCustomGoal: (String, Int, List<String>) -> Unit,
    onStartCustomGoal: (String) -> Unit,
    onRequestAccessibilitySetup: () -> Unit,
    onOpenFocusTimer: () -> Unit
) {
    val visibleGoals = state.dailyChallenges
    val weeklyGoal = state.weeklyChallenges.firstOrNull { it.metricKey == "weekly_screen_time" }
        ?: state.weeklyChallenges.firstOrNull { it.metricKey == "weekly_goals" }
    val selectedGoals = if (state.selectedTab == ChallengeType.DAILY) visibleGoals else state.weeklyChallenges
    var showCustomGoalDialog by remember { mutableStateOf(false) }
    var goalTitle by remember { mutableStateOf("") }
    var goalMinutes by remember { mutableIntStateOf(60) }
    val blockedPackages = remember { mutableStateListOf<String>() }

    LaunchedEffect(showCustomGoalDialog) {
        if (showCustomGoalDialog) onLoadManageableApps()
    }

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
                Text(
                    "Goals",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("goals_title")
                )
            }

            item {
                MindfulSegmentedPill(
                    options = ChallengeType.entries.map { it.label },
                    selectedIndex = ChallengeType.entries.indexOf(state.selectedTab).coerceAtLeast(0),
                    onOptionSelected = { index -> onSelectTab(ChallengeType.entries[index]) },
                    testTagPrefix = "goals_period"
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("goals_hero")
                ) {
                    ScandinavianForestLandscape(
                        modifier = Modifier.fillMaxSize(),
                        bottomFadeColor = MaterialTheme.colorScheme.primaryContainer,
                        alpha = 1f,
                        variant = 0
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            "Today’s Goals",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Small steps, big change.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            item {
                ConsistencySummaryCard(
                    rating = state.consistencyRating,
                    plannedBreakDates = state.plannedBreakDates,
                    onTogglePlannedBreak = onTogglePlannedBreak
                )
            }

            item {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "goals_period_content"
                ) { tab ->
                    if (tab == ChallengeType.DAILY) {
                        MindfulCard(
                            modifier = Modifier.fillMaxWidth().testTag("goals_daily_list"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                visibleGoals.forEachIndexed { index, goal ->
                                    GoalListRow(
                                        goal = goal,
                                        onClick = {
                                            if (goal.metricKey == "focus_count") onOpenFocusTimer()
                                        }
                                    )
                                    if (index < visibleGoals.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 42.dp),
                                            color = MindfulTheme.colors.cardBorder.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().testTag("goals_weekly_list"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            selectedGoals.forEach { goal ->
                                WeeklyGoalCard(goal = goal, onClaim = { onClaimChallenge(goal.id) })
                            }
                        }
                    }
                }
            }

            if (state.selectedTab == ChallengeType.DAILY && weeklyGoal != null) {
                item {
                    WeeklyGoalCard(
                        goal = weeklyGoal,
                        onClaim = { onClaimChallenge(weeklyGoal.id) }
                    )
                }
            }

            if (state.selectedTab == ChallengeType.DAILY) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Custom goals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "Choose a goal and optionally pause apps until it’s done.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Surface(
                            onClick = {
                                goalTitle = ""
                                goalMinutes = 60
                                blockedPackages.clear()
                                showCustomGoalDialog = true
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("custom_goal_add")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Create custom goal",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(22.dp)
                            )
                        }
                    }
                }
                if (state.customGoals.isEmpty()) {
                    item {
                        MindfulCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Create a goal like “Study for one hour” and choose distracting apps to block during the session.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(state.customGoals, key = { it.id }) { goal ->
                        CustomGoalCard(
                            goal = goal,
                            state = state,
                            onStart = onStartCustomGoal,
                            onRequestAccessibilitySetup = onRequestAccessibilitySetup
                        )
                    }
                }
            }
        }
    }

    if (showCustomGoalDialog) {
        AlertDialog(
            onDismissRequest = { showCustomGoalDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Create a custom goal") },
            text = {
                Column(
                    Modifier.fillMaxWidth().height(440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it.take(50) },
                        label = { Text("Goal") },
                        placeholder = { Text("Study for one hour") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_goal_title")
                    )
                    Text("Session length · $goalMinutes min", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = goalMinutes.toFloat(),
                        onValueChange = { goalMinutes = (it / 5f).toInt() * 5 },
                        valueRange = 15f..120f,
                        steps = 20,
                        modifier = Modifier.testTag("custom_goal_duration")
                    )
                    Text("Apps to block until the session ends", style = MaterialTheme.typography.titleSmall)
                    if (manageableApps.isEmpty()) {
                        Text("No launchable apps found.", color = MindfulTheme.colors.mutedText)
                    }
                    manageableApps.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (app.packageName in blockedPackages) blockedPackages.remove(app.packageName)
                                else blockedPackages.add(app.packageName)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in blockedPackages,
                                onCheckedChange = { checked ->
                                    if (checked) blockedPackages.add(app.packageName)
                                    else blockedPackages.remove(app.packageName)
                                }
                            )
                            Text(app.appName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (blockedPackages.isNotEmpty() && !state.accessibilityEnabled) {
                        Text(
                            "Mindful’s Accessibility service must be enabled to block selected apps.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = goalTitle.isNotBlank(),
                    onClick = {
                        onCreateCustomGoal(goalTitle.trim(), goalMinutes, blockedPackages.toList())
                        showCustomGoalDialog = false
                    },
                    modifier = Modifier.testTag("custom_goal_save")
                ) { Text("Save goal") }
            },
            dismissButton = { TextButton(onClick = { showCustomGoalDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ConsistencySummaryCard(
    rating: ConsistencyRating,
    plannedBreakDates: Set<String>,
    onTogglePlannedBreak: (String) -> Unit
) {
    var showPlannedBreakDialog by remember { mutableStateOf(false) }
    MindfulCard(
        modifier = Modifier.fillMaxWidth().testTag("consistency_summary"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "14-day consistency",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${rating.completedDays} of ${rating.eligibleDays} tracked days completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindfulTheme.colors.mutedText
                    )
                }
                Text(
                    "${rating.score}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedLinearProgress(
                progress = rating.score / 100f,
                height = 6.dp,
                fillColor = MaterialTheme.colorScheme.primary
            )
            Text(
                buildString {
                    append("Missed commitments: ${rating.missedCommitments}")
                    if (rating.eligibleDays > 0) {
                        append(" · ")
                        append(
                            when {
                                rating.trendPercentagePoints > 0 -> "+${rating.trendPercentagePoints} pts recently"
                                rating.trendPercentagePoints < 0 -> "${rating.trendPercentagePoints} pts recently"
                                else -> "steady recently"
                            }
                        )
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MindfulTheme.colors.mutedText
            )
            Text(
                rating.suggestion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(
                onClick = { showPlannedBreakDialog = true },
                modifier = Modifier.testTag("planned_break_toggle")
            ) {
                Text("Plan a day off")
            }
        }
    }

    if (showPlannedBreakDialog) {
        val today = LocalDate.now()
        val upcomingDates = (1L..14L).map(today::plusDays)
        val upcomingBreakCount = upcomingDates.count { it.toString() in plannedBreakDates }
        AlertDialog(
            onDismissRequest = { showPlannedBreakDialog = false },
            title = { Text("Plan a break") },
            text = {
                Column(
                    modifier = Modifier.height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "A planned day off won't count as a missed commitment or interrupt your streak. Choose one of the next 14 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindfulTheme.colors.mutedText
                    )
                    upcomingDates.forEach { date ->
                        val dateIso = date.toString()
                        val isPlanned = dateIso in plannedBreakDates
                        TextButton(
                            enabled = isPlanned || upcomingBreakCount < 2,
                            onClick = {
                                onTogglePlannedBreak(dateIso)
                                showPlannedBreakDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isPlanned) {
                                    "Cancel ${date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}"
                                } else {
                                    "Plan ${date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}"
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlannedBreakDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun GoalListRow(
    goal: ChallengeEntity,
    onClick: () -> Unit
) {
    val feedback = com.example.ui.components.LocalMindfulFeedback.current
    var previousCompleted by remember(goal.id) { mutableStateOf(goal.completed) }
    LaunchedEffect(goal.completed) {
        if (goal.completed && !previousCompleted) {
            feedback?.perform(com.example.ui.components.MindfulFeedbackEvent.GOAL_COMPLETE)
        }
        previousCompleted = goal.completed
    }
    val completeTint by animateColorAsState(
        targetValue = if (goal.completed) MindfulTheme.colors.productiveSage else MindfulTheme.colors.mutedText,
        animationSpec = tween(260),
        label = "goal_complete_tint_${goal.metricKey}"
    )
    val rowColor by animateColorAsState(
        targetValue = if (goal.completed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        animationSpec = tween(320),
        label = "goal_complete_highlight_${goal.metricKey}"
    )
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowColor, RoundedCornerShape(14.dp))
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = goal.completed,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "goal_checkbox_${goal.metricKey}"
            ) { completed ->
                Icon(
                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (completed) "Goal complete" else "Goal in progress",
                    tint = completeTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val progress = if (goal.targetValue > 0) {
                    (goal.currentValue.toFloat() / goal.targetValue).coerceIn(0f, 1f)
                } else 0f
                Text(
                    if (goal.unitLabel == "min") {
                        "${formatDurationMinutes(goal.currentValue)} / ${formatDurationMinutes(goal.targetValue)}"
                    } else "${goal.currentValue} / ${goal.targetValue} ${goal.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText
                )
                AnimatedLinearProgress(
                    progress = progress,
                    height = 4.dp,
                    fillColor = if (goal.completed) MindfulTheme.colors.productiveSage
                    else MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(visible = !goal.completed, enter = fadeIn(tween(180)), exit = fadeOut(tween(140))) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.76f)
                ) {
                    Text(
                        text = "+${goal.xpReward} XP",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (goal.metricKey == "focus_count") {
        Surface(
            onClick = onClick,
            color = androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier.fillMaxWidth().testTag("goal_${goal.metricKey}")
        ) { rowContent() }
    } else {
        Box(modifier = Modifier.fillMaxWidth().testTag("goal_${goal.metricKey}")) {
            rowContent()
        }
    }
}

@Composable
private fun CustomGoalCard(
    goal: CustomDailyGoal,
    state: ChallengesUiState,
    onStart: (String) -> Unit,
    onRequestAccessibilitySetup: () -> Unit
) {
    val active = state.activeCustomGoalId == goal.id && state.remainingCustomGoalSeconds > 0
    val complete = goal.completedDateIso == LocalDate.now().toString()
    val otherActive = state.activeCustomGoalId.isNotBlank() && !active
    val progress = if (active) {
        1f - state.remainingCustomGoalSeconds.toFloat() / (goal.durationMinutes * 60f)
    } else if (complete) 1f else 0f
    MindfulCard(
        modifier = Modifier.fillMaxWidth().testTag("custom_goal_${goal.id}"),
        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (complete) Icons.Rounded.CheckCircle else Icons.Rounded.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(goal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${goal.durationMinutes} min · ${goal.blockedPackages.size} apps selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
            if (complete) Text("Done", color = MindfulTheme.colors.productiveSage)
        }
        if (active) {
            Spacer(Modifier.height(9.dp))
            AnimatedLinearProgress(progress.coerceIn(0f, 1f), height = 7.dp)
            Text(
                if (goal.blockedPackages.isEmpty()) "Goal session running"
                else "${(state.remainingCustomGoalSeconds + 59) / 60} min left · selected apps paused",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (!complete) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (goal.blockedPackages.isNotEmpty() && !state.accessibilityEnabled) {
                        onRequestAccessibilitySetup()
                    } else {
                        onStart(goal.id)
                    }
                },
                enabled = !otherActive,
                modifier = Modifier.fillMaxWidth().testTag("custom_goal_start_${goal.id}")
            ) {
                Text(
                    when {
                        otherActive -> "Another session is active"
                        goal.blockedPackages.isNotEmpty() && !state.accessibilityEnabled -> "Set up app blocking"
                        else -> "Start session"
                    }
                )
            }
        }
    }
}

@Composable
private fun WeeklyGoalCard(
    goal: ChallengeEntity,
    onClaim: () -> Unit
) {
    val progress = if (goal.targetValue > 0) {
        (goal.currentValue.toFloat() / goal.targetValue).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isTimeGoal = goal.unitLabel == "min"
    val progressLabel = if (isTimeGoal) {
        "${formatDurationMinutes(goal.currentValue)} of ${formatDurationMinutes(goal.targetValue)}"
    } else {
        "${goal.currentValue} of ${goal.targetValue} ${goal.unitLabel}"
    }

    MindfulCard(
        onClick = if (goal.completed && !goal.claimed) onClaim else null,
        modifier = Modifier.fillMaxWidth().testTag("goals_weekly_card"),
        contentPadding = PaddingValues(15.dp),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Event,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Weekly Goal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    goal.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(9.dp))
        AnimatedLinearProgress(
            progress = progress,
            height = 7.dp,
            fillColor = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(progressLabel, style = MaterialTheme.typography.labelSmall, color = MindfulTheme.colors.mutedText)
            if (goal.completed && !goal.claimed) {
                Text(
                    "+${goal.xpReward} XP · Claim",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
