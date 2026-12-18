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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ChallengeEntity
import com.example.domain.model.ChallengeType
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.MindfulCard
import com.example.ui.components.MindfulSegmentedPill
import com.example.ui.components.XpPillBadge
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.gentleFloat
import com.example.ui.components.StaggeredEntrance
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ChallengesUiState

@Composable
fun ChallengesScreen(
    state: ChallengesUiState,
    onSelectTab: (ChallengeType) -> Unit,
    onClaimChallenge: (String) -> Unit,
    onOpenFocusTimer: () -> Unit
) {
    val activeList = if (state.selectedTab == ChallengeType.DAILY) {
        state.dailyChallenges
    } else {
        state.weeklyChallenges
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quests",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Small commitments, real progress.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                    Button(
                        onClick = onOpenFocusTimer,
                        shape = androidx.compose.foundation.shape.CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("challenges_open_focus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Focus", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                MindfulSegmentedPill(
                    options = ChallengeType.entries.map { it.label },
                    selectedIndex = ChallengeType.entries.indexOf(state.selectedTab),
                    onOptionSelected = { idx -> onSelectTab(ChallengeType.entries[idx]) },
                    testTagPrefix = "challenges_tab"
                )
            }

            item {
                val completed = activeList.count { it.completed }
                val totalXp = activeList.filter { !it.claimed }.sumOf { it.xpReward }
                MindfulCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth().gentleFloat()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$completed of ${activeList.size} complete",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (totalXp > 0) "$totalXp XP still available" else "All rewards collected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Text(
                            text = if (activeList.isEmpty()) "—" else "${(completed * 100 / activeList.size)}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (state.selectedTab == ChallengeType.DAILY) {
                item {
                    MindfulCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Adaptive quests learn from your recent on-device habits and set a gentle next step — never a one-size-fits-all target.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (state.selectedTab == ChallengeType.DAILY) {
                item {
                    MindfulCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Daily goals settle automatically every night at 10:00 PM based on your full day's habits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            itemsIndexed(activeList, key = { _, item -> item.id }) { index, challenge ->
                StaggeredEntrance(index = index) {
                    ChallengeCard(
                        challenge = challenge,
                        onClaim = { onClaimChallenge(challenge.id) },
                        onStartFocus = onOpenFocusTimer
                    )
                }
            }

            // Focus Session Summary Card at bottom of Challenges
            item {
                MindfulCard(
                    onClick = onOpenFocusTimer,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenges_focus_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Need quiet focus?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.totalFocusMinutes > 0) {
                                    "Total focused: ${formatDurationMinutes(state.totalFocusMinutes)} — start another session"
                                } else {
                                    "Launch a 25-min Pomodoro or 50-min Deep Work timer"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: ChallengeEntity,
    onClaim: () -> Unit,
    onStartFocus: () -> Unit
) {
    val icon = when (challenge.metricKey) {
        "screen_time", "weekly_goals", "adaptive_screen_time", "launches" -> Icons.Rounded.TrackChanges
        "social_time" -> Icons.Rounded.HourglassTop
        "weekly_streak", "productive_time" -> Icons.Rounded.LocalFireDepartment
        else -> Icons.Rounded.Timer
    }
    val iconTint = when (challenge.metricKey) {
        "social_time" -> MindfulTheme.colors.accentGoldText
        "weekly_streak" -> MindfulTheme.colors.streakWarm
        else -> MaterialTheme.colorScheme.primary
    }

    val isMinuteBudget = challenge.metricKey in setOf("screen_time", "social_time", "adaptive_screen_time")
    val isOverBudget = isMinuteBudget && challenge.currentValue > challenge.targetValue
    val rawRatio = if (challenge.targetValue > 0) {
        challenge.currentValue.toFloat() / challenge.targetValue.toFloat()
    } else 0f
    val progress = rawRatio.coerceIn(0f, 1f)

    val progressCaption = when {
        isMinuteBudget && isOverBudget -> {
            val overBy = (challenge.currentValue - challenge.targetValue).coerceAtLeast(1)
            "${formatDurationMinutes(challenge.currentValue)} / ${formatDurationMinutes(challenge.targetValue)} • Over by ${formatDurationMinutes(overBy)}"
        }
        isMinuteBudget -> {
            val left = (challenge.targetValue - challenge.currentValue).coerceAtLeast(0)
            "${formatDurationMinutes(challenge.currentValue)} / ${formatDurationMinutes(challenge.targetValue)} • ${formatDurationMinutes(left)} left"
        }
        else -> "${challenge.currentValue} / ${challenge.targetValue} ${challenge.unitLabel}"
    }

    val barColor = when {
        challenge.claimed -> MindfulTheme.colors.productiveSage
        isOverBudget -> MindfulTheme.colors.distractingWarm
        isMinuteBudget && rawRatio >= 0.8f -> MindfulTheme.colors.accentGold
        else -> MaterialTheme.colorScheme.primary
    }

    MindfulCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_card_${challenge.metricKey}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = iconTint.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    XpPillBadge(xpAmount = challenge.xpReward, claimed = challenge.claimed)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = challenge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )

                Spacer(modifier = Modifier.height(12.dp))
                AnimatedLinearProgress(
                    progress = if (isOverBudget) 1f else progress,
                    height = 8.dp,
                    fillColor = barColor
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = progressCaption,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOverBudget) {
                            MindfulTheme.colors.distractingWarm
                        } else {
                            MindfulTheme.colors.mutedText
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    val isDaily = challenge.type == "DAILY"
                    if (!isDaily && challenge.completed && !challenge.claimed) {
                        Button(
                            onClick = onClaim,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("claim_challenge_${challenge.metricKey}")
                        ) {
                            Text(
                                text = "Claim +${challenge.xpReward} XP",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (isDaily && challenge.completed && !challenge.claimed) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MindfulTheme.colors.accentGoldContainer
                        ) {
                            Text(
                                text = "Auto-awards 10 PM",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MindfulTheme.colors.accentGoldText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (!challenge.completed && (challenge.metricKey == "focus_count" || challenge.metricKey == "weekly_focus")) {
                        Button(
                            onClick = onStartFocus,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Text("Start Focus", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (isOverBudget) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MindfulTheme.colors.distractingWarm.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Over limit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MindfulTheme.colors.distractingWarm,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
