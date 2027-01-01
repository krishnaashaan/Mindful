package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AchievementEntity
import com.example.domain.model.AchievementCategory
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.ExpressiveEyebrowLabel
import com.example.ui.components.ExpressiveWavyProgressBar
import com.example.ui.components.HexagonEmblemBadge
import com.example.ui.components.MindfulCard
import com.example.ui.components.LocalMindfulFeedback
import com.example.ui.components.MindfulFeedbackEvent
import com.example.ui.components.LocalMotionEnabled
import com.example.ui.components.LocalMotionIntensity
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.XpPillBadge
import com.example.ui.theme.BadgeBerryMuted
import com.example.ui.theme.BadgeIndigoMuted
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.MindfulMotion
import com.example.ui.viewmodel.AchievementsUiState

@Composable
fun AchievementsScreen(
    state: AchievementsUiState,
    onSelectCategory: (AchievementCategory) -> Unit
) {
    var selectedAchievement by remember { mutableStateOf<AchievementEntity?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StaggeredEntrance(index = 0) {
                    Column {
                        ExpressiveEyebrowLabel(
                            text = "Milestones & Badges",
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.achievements_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${state.unlockedCount} / ${state.totalCount} Unlocked",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.completionPercent}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ExpressiveWavyProgressBar(
                            progress = state.completionFraction.coerceAtLeast(0.05f),
                            height = 14.dp
                        )
                    }
                }
            }

            item {
                StaggeredEntrance(index = 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AchievementCategory.entries.forEach { cat ->
                            val isSelected = state.selectedCategory == cat
                            Surface(
                                onClick = { onSelectCategory(cat) },
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MindfulTheme.colors.cardBorder
                                ),
                                modifier = Modifier.testTag("achievement_filter_${cat.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(state.filteredAchievements, key = { _, it -> it.id }) { idx, achievement ->
                StaggeredEntrance(index = (idx + 2).coerceAtMost(8)) {
                    AchievementListRowCard(
                        achievement = achievement,
                        onClick = { selectedAchievement = achievement }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    selectedAchievement?.let { ach ->
        AchievementDetailDialog(
            achievement = ach,
            onDismiss = { selectedAchievement = null }
        )
    }
}

@Composable
private fun AchievementListRowCard(
    achievement: AchievementEntity,
    onClick: () -> Unit
) {
    val feedback = LocalMindfulFeedback.current
    val motionEnabled = LocalMotionEnabled.current
    val motionIntensity = LocalMotionIntensity.current
    var wasUnlocked by remember(achievement.id) { mutableStateOf(achievement.unlocked) }
    LaunchedEffect(achievement.unlocked) {
        if (achievement.unlocked && !wasUnlocked) {
            feedback?.perform(MindfulFeedbackEvent.ACHIEVEMENT_UNLOCK)
        }
        wasUnlocked = achievement.unlocked
    }
    val accent = achievementAccentColor(achievement.iconKey)
    val icon = achievementIcon(achievement.iconKey)
    val fraction = if (achievement.progressTarget > 0) {
        (achievement.progressCurrent.toFloat() / achievement.progressTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val badgeScale by animateFloatAsState(
        targetValue = if (achievement.unlocked) 1.04f else 1f,
        animationSpec = tween(
            MindfulMotion.duration(650, motionIntensity, motionEnabled)
        ),
        label = "badge_unlock_scale_${achievement.id}"
    )
    val badgeBorder by animateColorAsState(
        targetValue = if (achievement.unlocked) accent else MindfulTheme.colors.cardBorder,
        animationSpec = tween(
            MindfulMotion.duration(500, motionIntensity, motionEnabled)
        ),
        label = "badge_unlock_border_${achievement.id}"
    )

    MindfulCard(
        onClick = onClick,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (achievement.unlocked) 1f else 0.78f)
            .testTag("achievement_card_${achievement.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(60.dp),
                contentAlignment = Alignment.Center
            ) {
                if (achievement.unlocked) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(accent.copy(alpha = 0.13f), CircleShape)
                    )
                }
                HexagonEmblemBadge(
                    icon = if (achievement.iconKey == "mountain") null else icon,
                    useMountainCrest = achievement.iconKey == "mountain",
                    size = 52.dp,
                    accentColor = accent,
                    borderColor = badgeBorder,
                    locked = !achievement.unlocked,
                    modifier = Modifier.scale(badgeScale)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = achievement.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!achievement.unlocked && achievement.progressTarget > 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedLinearProgress(
                        progress = fraction,
                        height = 5.dp,
                        fillColor = accent
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = if (achievement.unlocked) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (achievement.unlocked) "Unlocked" else "Locked",
                tint = if (achievement.unlocked) MaterialTheme.colorScheme.primary else MindfulTheme.colors.subtleText,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun AchievementDetailDialog(
    achievement: AchievementEntity,
    onDismiss: () -> Unit
) {
    val accent = achievementAccentColor(achievement.iconKey)
    val icon = achievementIcon(achievement.iconKey)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            HexagonEmblemBadge(
                icon = if (achievement.iconKey == "mountain") null else icon,
                useMountainCrest = achievement.iconKey == "mountain",
                size = 68.dp,
                accentColor = accent,
                borderColor = accent,
                locked = !achievement.unlocked
            )
        },
        title = {
            Text(
                text = achievement.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = achievement.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindfulTheme.colors.mutedText,
                    textAlign = TextAlign.Center
                )
                XpPillBadge(xpAmount = achievement.xpReward, claimed = achievement.unlocked)
                Text(
                    text = if (achievement.unlocked) {
                        "Unlocked (${achievement.progressTarget} / ${achievement.progressTarget})"
                    } else {
                        "Progress: ${achievement.progressCurrent} / ${achievement.progressTarget}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun achievementAccentColor(iconKey: String): Color = when (iconKey) {
    "flame" -> MindfulTheme.colors.streakWarm
    "layers", "spark" -> BadgeIndigoMuted
    "target", "limit" -> BadgeBerryMuted
    "crown", "star", "trophy" -> MindfulTheme.colors.accentGold
    else -> MaterialTheme.colorScheme.primary
}

private fun achievementIcon(iconKey: String): ImageVector = when (iconKey) {
    "shield" -> Icons.Rounded.Shield
    "layers" -> Icons.Rounded.Layers
    "target" -> Icons.Rounded.TrackChanges
    "timer" -> Icons.Rounded.Timer
    "spark" -> Icons.Rounded.AutoAwesome
    "flame" -> Icons.Rounded.LocalFireDepartment
    "crown" -> Icons.Rounded.WorkspacePremium
    "bars" -> Icons.Rounded.BarChart
    "leaf" -> Icons.Rounded.Eco
    "limit" -> Icons.Rounded.HourglassBottom
    "star" -> Icons.Rounded.Star
    "compass" -> Icons.Rounded.Explore
    "trophy" -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.EmojiEvents
}
