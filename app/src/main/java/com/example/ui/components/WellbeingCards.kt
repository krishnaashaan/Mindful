package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalyticsCalculator
import com.example.ui.theme.MindfulTheme
import kotlin.math.abs

private val FrostAccent = Color(0xFF72C6E8)
private val FrostAccentDark = Color(0xFF3E94BA)

/**
 * Animated Sunday Weekly Wellbeing Recap card highlighting time saved vs prior week,
 * calmest day of the week, peak distraction window, and goal/streak progress.
 */
@Composable
fun WeeklyWellbeingRecapCard(
    recap: AnalyticsCalculator.WeeklyWellbeingRecap,
    initiallyExpanded: Boolean = recap.isSunday,
    modifier: Modifier = Modifier
) {
    var expanded by remember(recap.weekLabel, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "recapChevronRotation"
    )

    val pulseTransition = rememberInfiniteTransition(label = "recapGlow")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recapGlowAlpha"
    )

    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha)

    MindfulCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(0.dp),
        borderColor = if (recap.isSunday) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MindfulTheme.colors.cardBorder
        },
        onClick = { expanded = !expanded },
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("weekly_wellbeing_recap_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        radius = 540f
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExpressiveEyebrowLabel(
                                text = if (recap.isSunday) "SUNDAY RECAP" else "WEEKLY RECAP",
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = recap.weekLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MindfulTheme.colors.mutedText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = recap.headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (expanded) 3 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse recap" else "Expand recap",
                        tint = MindfulTheme.colors.mutedText,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(chevronRotation)
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(220)) + expandVertically(
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                    ),
                    exit = fadeOut(tween(160)) + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))

                        val savedMins = recap.timeSavedMinutes
                        val savedPositive = (savedMins ?: 0) >= 0
                        val timeSavedValue = when {
                            savedMins == null -> "Baseline wk"
                            savedMins > 0 -> "${formatDurationMinutes(savedMins)} saved"
                            savedMins == 0 -> "Steady pace"
                            else -> "+${formatDurationMinutes(abs(savedMins))}"
                        }
                        val timeSavedSub = recap.percentChangeVsPrevious?.let { pct ->
                            if (pct <= 0) "${pct}% vs last week" else "+${pct}% vs last week"
                        } ?: "Comparing next week"

                        val calmestValue = recap.calmestDayLabel ?: "Pending"
                        val calmestSub = recap.calmestDayMinutes?.let {
                            formatDurationMinutes(it)
                        } ?: "Track a full day"

                        val peakValue = recap.peakDistractionWindow ?: "Not enough data"
                        val streakValue = "${recap.goalsMetCount}/${recap.totalTrackedDays} goals"
                        val streakSub = "${recap.currentStreak}d streak" +
                            if (recap.streakFreezeCount > 0) " • ${recap.streakFreezeCount} freeze" else ""

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RecapHighlightTile(
                                icon = if (savedPositive) {
                                    Icons.AutoMirrored.Rounded.TrendingDown
                                } else {
                                    Icons.AutoMirrored.Rounded.TrendingUp
                                },
                                iconTint = if (savedPositive) {
                                    MindfulTheme.colors.productiveSage
                                } else {
                                    MindfulTheme.colors.distractingWarm
                                },
                                label = "Time Saved",
                                value = timeSavedValue,
                                subtitle = timeSavedSub,
                                modifier = Modifier.weight(1f)
                            )
                            RecapHighlightTile(
                                icon = Icons.Rounded.Spa,
                                iconTint = MaterialTheme.colorScheme.primary,
                                label = "Calmest Day",
                                value = calmestValue,
                                subtitle = calmestSub,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RecapHighlightTile(
                                icon = Icons.Rounded.Schedule,
                                iconTint = MindfulTheme.colors.accentGoldText,
                                label = "Peak Window",
                                value = peakValue,
                                subtitle = "Highest activity",
                                modifier = Modifier.weight(1f)
                            )
                            RecapHighlightTile(
                                icon = Icons.Rounded.LocalFireDepartment,
                                iconTint = MindfulTheme.colors.streakWarm,
                                label = "Goal Streak",
                                value = streakValue,
                                subtitle = streakSub,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapHighlightTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, MindfulTheme.colors.cardBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MindfulTheme.colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Duolingo-inspired Streak Freeze card showing equipped frost shields, 7-day milestone
 * progress, and one-tap XP redemption (without ever lowering the user's Level).
 */
@Composable
fun StreakFreezeCard(
    freezeCount: Int,
    maxFreezes: Int = AnalyticsCalculator.MAX_STREAK_FREEZES,
    currentStreak: Int,
    spendableXp: Int,
    isYesterdayFrozen: Boolean,
    onRedeemWithXp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val xpCost = AnalyticsCalculator.STREAK_FREEZE_XP_COST
    val canRedeem = freezeCount < maxFreezes && spendableXp >= xpCost
    val daysIntoCycle = currentStreak % AnalyticsCalculator.STREAK_FREEZE_MILESTONE_DAYS
    val daysUntilFreeFreeze = if (daysIntoCycle == 0 && currentStreak > 0) {
        AnalyticsCalculator.STREAK_FREEZE_MILESTONE_DAYS
    } else {
        AnalyticsCalculator.STREAK_FREEZE_MILESTONE_DAYS - daysIntoCycle
    }

    val pulseTransition = rememberInfiniteTransition(label = "frostPulse")
    val frostGlow by pulseTransition.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "frostGlowAlpha"
    )

    val frostColor = if (MindfulTheme.colors.cardBorder.alpha > 0.2f) FrostAccent else FrostAccentDark

    MindfulCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(0.dp),
        borderColor = if (freezeCount > 0) frostColor.copy(alpha = 0.45f) else MindfulTheme.colors.cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_streak_freeze_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            frostColor.copy(alpha = if (freezeCount > 0) frostGlow else 0.06f),
                            Color.Transparent
                        ),
                        radius = 460f
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = frostColor.copy(alpha = 0.18f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "Streak Freeze",
                                    tint = frostColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Streak Freeze",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isYesterdayFrozen) {
                                    "Saved your streak yesterday!"
                                } else {
                                    "Protects your streak if you miss a busy day"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isYesterdayFrozen) frostColor else MindfulTheme.colors.mutedText
                            )
                        }
                    }

                    // 3 animated Streak Freeze shield slots
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(maxFreezes) { idx ->
                            val filled = idx < freezeCount
                            val slotScale by animateFloatAsState(
                                targetValue = if (filled) 1f else 0.86f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "freezeSlotScale_$idx"
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (filled) {
                                    frostColor.copy(alpha = 0.24f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (filled) frostColor else MindfulTheme.colors.cardBorder
                                ),
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = slotScale
                                        scaleY = slotScale
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = null,
                                        tint = if (filled) frostColor else MindfulTheme.colors.subtleText.copy(alpha = 0.4f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 7-day milestone progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Free freeze at every 7-day streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MindfulTheme.colors.mutedText
                    )
                    Text(
                        text = "$daysUntilFreeFreeze days to next",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = frostColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedLinearProgress(
                    progress = (daysIntoCycle.toFloat() / AnalyticsCalculator.STREAK_FREEZE_MILESTONE_DAYS.toFloat())
                        .coerceIn(0.04f, 1f),
                    height = 6.dp,
                    fillColor = frostColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Footer: Spendable XP + Unlock button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$spendableXp XP available",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Redeeming keeps your Level intact",
                            style = MaterialTheme.typography.labelSmall,
                            color = MindfulTheme.colors.mutedText
                        )
                    }

                    AnimatedContent(
                        targetState = freezeCount >= maxFreezes,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "freezeRedeemButton"
                    ) { isFull ->
                        if (isFull) {
                            Surface(
                                shape = CircleShape,
                                color = frostColor.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Max $maxFreezes/$maxFreezes",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = frostColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = onRedeemWithXp,
                                enabled = canRedeem,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = frostColor,
                                    contentColor = Color(0xFF0E212B)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("redeem_streak_freeze_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Equip • $xpCost XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
