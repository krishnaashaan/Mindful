package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChallengeEntity
import com.example.domain.model.ChallengeType
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.components.formatDurationMinutes
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ChallengesUiState
import androidx.compose.runtime.getValue

@Composable
fun ChallengesScreen(
    state: ChallengesUiState,
    onSelectTab: (ChallengeType) -> Unit,
    onClaimChallenge: (String) -> Unit,
    onOpenFocusTimer: () -> Unit
) {
    val visibleGoals = listOf("screen_time", "focus_count", "productive_apps", "social_before_ten")
        .mapNotNull { metric -> state.dailyChallenges.firstOrNull { it.metricKey == metric } }
    val weeklyGoal = state.weeklyChallenges.firstOrNull { it.metricKey == "weekly_screen_time" }
        ?: state.weeklyChallenges.firstOrNull { it.metricKey == "weekly_goals" }
    val selectedGoals = if (state.selectedTab == ChallengeType.DAILY) visibleGoals else state.weeklyChallenges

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
        }
    }
}

@Composable
private fun GoalListRow(
    goal: ChallengeEntity,
    onClick: () -> Unit
) {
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
            Text(
                text = goal.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
