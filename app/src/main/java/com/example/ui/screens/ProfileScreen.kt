package com.example.ui.screens

import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.MindfulCrestMark
import com.example.ui.components.ScandinavianForestLandscape
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.ScallopedCookieShape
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
    var showAboutDialog by remember { mutableStateOf(false) }
    var showFreezeConfirmation by remember { mutableStateOf(false) }
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }
    val xpRemaining = (state.levelInfo.nextLevelTargetXp - state.levelInfo.totalXp).coerceAtLeast(0)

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    ScandinavianForestLandscape(
                        modifier = Modifier.fillMaxSize(),
                        bottomFadeColor = MaterialTheme.colorScheme.background,
                        alpha = 1f,
                        variant = 2
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 12.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "You",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_title"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = ScallopedCookieShape(lobes = 12, amplitudeFraction = 0.045f),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                            border = androidx.compose.foundation.BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                            ),
                            modifier = Modifier.size(94.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MindfulCrestMark(
                                    modifier = Modifier.size(50.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    sunColor = MindfulTheme.colors.accentGold
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Mindful Explorer",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Level ${state.levelInfo.level} · ${numberFormat.format(state.levelInfo.totalXp)} XP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            AnimatedLinearProgress(
                                progress = state.levelInfo.progressFraction.coerceAtLeast(0.03f),
                                height = 8.dp,
                                fillColor = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = "${numberFormat.format(xpRemaining)} XP to Level ${state.levelInfo.level + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ProfileStatTile(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = state.currentStreak,
                        label = "Day streak",
                        tint = MindfulTheme.colors.streakWarm,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        icon = Icons.Rounded.TrackChanges,
                        value = state.goalsMetCount,
                        label = "Goals done",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatTile(
                        icon = Icons.Rounded.AutoAwesome,
                        value = state.unlockedAchievements.size,
                        label = "Badges",
                        tint = MindfulTheme.colors.productiveSage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    onClick = { showFreezeConfirmation = true },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("profile_streak_freeze_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Streak freezes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${state.streakFreezeCount} available · ${numberFormat.format(state.spendableXp)} XP to spend",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                        Text(
                            if (state.isYesterdayFrozen) "Protected" else "Manage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Surface(
                    onClick = onOpenAchievements,
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("profile_badge_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Recent badges",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "See all",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.unlockedAchievements.isEmpty()) {
                            Text(
                                "Your first badge is waiting for you.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindfulTheme.colors.mutedText
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.unlockedAchievements.take(3).forEach { achievement ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                achievement.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "My Badges",
                            tag = "profile_my_badges_row",
                            onClick = onOpenAchievements
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MindfulTheme.colors.cardBorder
                        )
                        ProfileActionRow(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "Achievements",
                            tag = "profile_achievements_row",
                            onClick = onOpenMyProgress
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MindfulTheme.colors.cardBorder
                        )
                        ProfileActionRow(
                            icon = Icons.Rounded.Person,
                            title = "About Me",
                            tag = "profile_about_me_row",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            shape = RoundedCornerShape(28.dp),
            icon = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MindfulCrestMark(
                            modifier = Modifier.size(34.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            title = { Text("About Mindful") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "A calmer relationship with your screen, one small step at a time.",
                        textAlign = TextAlign.Center,
                        color = MindfulTheme.colors.mutedText
                    )
                    Text(
                        "Your usage data stays on this device.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAboutDialog = false
                    onOpenSettings()
                }) { Text("Settings") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAboutDialog = false
                    onOpenAppLimits()
                }) { Text("App limits") }
            }
        )
    }

    if (showFreezeConfirmation) {
        AlertDialog(
            onDismissRequest = { showFreezeConfirmation = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Redeem a streak freeze?") },
            text = {
                Text(
                    "This spends XP to add a freeze to your balance. You currently have ${state.streakFreezeCount}."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showFreezeConfirmation = false
                    onRedeemStreakFreeze()
                }) { Text("Redeem") }
            },
            dismissButton = {
                TextButton(onClick = { showFreezeConfirmation = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: Int,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val animatedValue by animateIntAsState(
        targetValue = value,
        label = "profile_stat_$label"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MindfulTheme.colors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                animatedValue.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MindfulTheme.colors.mutedText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MindfulTheme.colors.mutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
