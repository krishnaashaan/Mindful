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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.MindfulCard
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.StreakFreezeCard
import com.example.ui.components.formatDurationMinutes
import com.example.ui.components.BreathingHalo
import com.example.ui.components.gentleFloat
import com.example.ui.theme.BadgeBerryMuted
import com.example.ui.theme.MindfulTheme
import com.example.ui.viewmodel.ProfileUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onOpenSettings: () -> Unit,
    onOpenAppLimits: () -> Unit,
    onOpenMyProgress: () -> Unit,
    onOpenAchievements: () -> Unit,
    onRedeemStreakFreeze: () -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.getDefault())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        ScandinavianForestLandscape(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.BottomCenter),
            bottomFadeColor = MaterialTheme.colorScheme.background,
            alpha = 0.40f
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "You",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Your progress, at a glance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_settings_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item {
                StaggeredEntrance(index = 0) {
                    MindfulCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth().gentleFloat()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                                BreathingHalo(MaterialTheme.colorScheme.primary, Modifier.size(64.dp))
                                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${state.levelInfo.level}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("LEVEL ${state.levelInfo.level}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(state.levelInfo.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(10.dp))
                                com.example.ui.components.AnimatedLinearProgress(
                                    progress = state.levelInfo.progressFraction.coerceAtLeast(0.03f),
                                    height = 8.dp,
                                    fillColor = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(7.dp))
                                Text(
                                    text = "${numberFormat.format(state.levelInfo.totalXp)} / ${numberFormat.format(state.levelInfo.nextLevelTargetXp)} XP to next level",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MindfulTheme.colors.mutedText
                                )
                            }
                        }
                    }
                }
            }

            // 3 Summary Stat Tiles: Day Streak | Goals Met | Focus Time
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileMetricTile(
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconTint = MindfulTheme.colors.streakWarm,
                        value = "${state.currentStreak}",
                        label = "Day Streak",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricTile(
                        icon = Icons.Rounded.TrackChanges,
                        iconTint = BadgeBerryMuted,
                        value = "${state.goalsMetCount}",
                        label = "Goals Met",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricTile(
                        icon = Icons.Rounded.Timer,
                        iconTint = MaterialTheme.colorScheme.primary,
                        value = formatDurationMinutes(state.totalFocusMinutes),
                        label = "Focus Time",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Duolingo-style Streak Freeze Protection Card
            item {
                StaggeredEntrance(index = 1) {
                    StreakFreezeCard(
                        freezeCount = state.streakFreezeCount,
                        currentStreak = state.currentStreak,
                        spendableXp = state.spendableXp,
                        isYesterdayFrozen = state.isYesterdayFrozen,
                        onRedeemWithXp = onRedeemStreakFreeze
                    )
                }
            }

            item {
                MindfulCard(
                    onClick = onOpenAchievements,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Your badges",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${state.unlockedAchievements.size} of ${state.totalAchievements} earned · Tap to view all",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "View all badges",
                            tint = MindfulTheme.colors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (state.unlockedAchievements.isEmpty()) {
                        Text(
                            "Your first badge is waiting. Try a focus session or set a gentle limit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindfulTheme.colors.mutedText
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.unlockedAchievements.take(4).forEach { achievement ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = com.example.ui.theme.SoftCloverShape(),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when (achievement.iconKey) {
                                                    "flame" -> Icons.Rounded.LocalFireDepartment
                                                    "spark", "star" -> Icons.Rounded.AutoAwesome
                                                    "mountain", "crown", "trophy" -> Icons.Rounded.EmojiEvents
                                                    else -> Icons.Rounded.TrackChanges
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        achievement.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Menu List Card
            item {
                MindfulCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    ProfileMenuRow(
                        icon = Icons.Rounded.BarChart,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "My Progress",
                        subtitle = "Trends, streaks, and XP history",
                        testTag = "profile_my_progress_row",
                        onClick = onOpenMyProgress
                    )
                    HorizontalDivider(
                        color = MindfulTheme.colors.cardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.HourglassBottom,
                        iconTint = MindfulTheme.colors.accentGoldText,
                        title = "App Limits",
                        subtitle = "Manage app categories and daily limits",
                        testTag = "profile_app_limits_row",
                        onClick = onOpenAppLimits
                    )
                    HorizontalDivider(
                        color = MindfulTheme.colors.cardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Settings,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = "Settings",
                        subtitle = "Appearance, goals, notifications & privacy",
                        testTag = "profile_settings_row",
                        onClick = onOpenSettings
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ProfileMetricTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    MindfulCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = com.example.ui.theme.SoftCloverShape(),
                color = iconTint.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MindfulTheme.colors.mutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MindfulTheme.colors.subtleText
            )
        }
    }
}
