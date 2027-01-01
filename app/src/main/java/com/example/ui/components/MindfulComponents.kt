package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.core.graphics.createBitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppCategory
import com.example.domain.model.DailyUsagePoint
import com.example.ui.theme.MindfulMotion
import com.example.ui.theme.MindfulTheme
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun MindfulCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MindfulTheme.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null) {
        val feedback = LocalMindfulFeedback.current
        val motionIntensity = LocalMotionIntensity.current
        val motionEnabled = LocalMotionEnabled.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.975f else 1f,
            animationSpec = if (motionEnabled) {
                MindfulMotion.interactiveSpring(motionIntensity)
            } else {
                tween(durationMillis = 0)
            },
            label = "card_press_scale"
        )
        Surface(
            onClick = {
                feedback?.perform(MindfulFeedbackEvent.TAP)
                onClick()
            },
            interactionSource = interactionSource,
            modifier = modifier.scale(scale),
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun ExpressiveEyebrowLabel(
    text: String,
    color: Color = MindfulTheme.colors.mutedText,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = modifier
    )
}

@Composable
fun XpPillBadge(
    xpAmount: Int,
    claimed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = if (claimed) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MindfulTheme.colors.accentGoldContainer
    }
    val textColor = if (claimed) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MindfulTheme.colors.accentGoldText
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (claimed) "Claimed" else "+$xpAmount XP",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

/**
 * Material 3 Expressive Connected Button Group:
 * Active segment morphs into a soft full pill while inactive segments keep subtle 12dp corners,
 * with bouncy spring physics and weight expansion.
 */
@Composable
fun MindfulSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val cornerRadius by animateDpAsState(
                targetValue = if (isSelected) 26.dp else 12.dp,
                animationSpec = MindfulMotion.expressiveSpring(),
                label = "seg_corner_$index"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = tween(220),
                label = "seg_bg_$index"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220),
                label = "seg_text_$index"
            )
            val weight by animateFloatAsState(
                targetValue = if (isSelected) 1.18f else 1f,
                animationSpec = MindfulMotion.expressiveSpring(),
                label = "seg_weight_$index"
            )

            Surface(
                onClick = { onOptionSelected(index) },
                modifier = Modifier
                    .weight(weight)
                    .height(46.dp)
                    .testTag("${testTagPrefix}_${label.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(cornerRadius),
                color = bgColor,
                border = if (isSelected) null else BorderStroke(1.dp, MindfulTheme.colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = MindfulTheme.colors.trackBackground,
    fillColor: Color = MaterialTheme.colorScheme.primary
) {
    val motionIntensity = LocalMotionIntensity.current
    val motionEnabled = LocalMotionEnabled.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (motionEnabled) {
            MindfulMotion.interactiveSpring(motionIntensity)
        } else {
            tween(durationMillis = 0)
        },
        label = "linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(fillColor)
        )
    }
}

/**
 * Material 3 Expressive Wavy Linear Progress Indicator:
 * Active portion flows with a calm, gently animated sine wave while the remaining track stays serene and flat.
 */
@Composable
fun ExpressiveWavyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    waveColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MindfulTheme.colors.trackBackground,
    animateWave: Boolean = true
) {
    val motionIntensity = LocalMotionIntensity.current
    val motionEnabled = LocalMotionEnabled.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (motionEnabled) {
            MindfulMotion.interactiveSpring(motionIntensity)
        } else {
            tween(durationMillis = 0)
        },
        label = "wavy_progress"
    )
    val phase = remember { Animatable(0f) }
    LaunchedEffect(animateWave) {
        if (animateWave && motionEnabled && motionIntensity != com.example.domain.model.MotionIntensity.MINIMAL) {
            while (true) {
                phase.animateTo(
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = tween(durationMillis = 2800, easing = LinearEasing)
                )
                phase.snapTo(0f)
            }
        } else {
            phase.snapTo(0f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val midY = size.height / 2f
        val strokePx = (size.height * 0.34f).coerceIn(5f, 11f)
        val activeEndX = size.width * animatedProgress

        // Flat subtle track for remaining portion
        val trackStartX = (activeEndX + strokePx * 0.9f).coerceAtMost(size.width)
        if (trackStartX < size.width) {
            drawLine(
                color = trackColor,
                start = Offset(trackStartX, midY),
                end = Offset(size.width - strokePx / 2f, midY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Expressive sine wave for active progress
        if (activeEndX > strokePx) {
            val amplitude = size.height * 0.24f
            val wavelength = 34f
            val effectivePhase = if (animateWave) phase.value else 0f
            val path = Path()
            val step = 3f
            var x = strokePx / 2f
            var first = true
            while (x <= activeEndX) {
                val y = midY + amplitude * sin((x / wavelength) * (2f * PI.toFloat()) - effectivePhase)
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            drawPath(
                path = path,
                color = waveColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun AnimatedCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 12.dp,
    trackColor: Color = MindfulTheme.colors.trackBackground,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    secondaryAccentColor: Color = MaterialTheme.colorScheme.secondary,
    wavyWhenActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val motionIntensity = LocalMotionIntensity.current
    val motionEnabled = LocalMotionEnabled.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (motionEnabled) {
            MindfulMotion.interactiveSpring(motionIntensity)
        } else {
            tween(durationMillis = 0)
        },
        label = "circular_ring"
    )
    val wavePhase = remember { Animatable(0f) }
    LaunchedEffect(wavyWhenActive) {
        if (wavyWhenActive && motionEnabled && motionIntensity != com.example.domain.model.MotionIntensity.MINIMAL) {
            while (true) {
                wavePhase.animateTo(
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = tween(durationMillis = 3600, easing = LinearEasing)
                )
                wavePhase.snapTo(0f)
            }
        } else {
            wavePhase.snapTo(0f)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val diameter = minOf(size.width, size.height) - strokePx * 1.4f
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                if (wavyWhenActive) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = diameter / 2f
                    val waveAmp = strokePx * 0.24f
                    val waveCount = 12
                    val maxAngle = animatedProgress * 2.0 * PI
                    val steps = (140 * animatedProgress).toInt().coerceAtLeast(16)
                    val path = Path()
                    for (i in 0..steps) {
                        val t = i.toDouble() / steps.toDouble()
                        val angle = -PI / 2.0 + t * maxAngle
                        val r = baseR + waveAmp * sin(waveCount * angle - wavePhase.value).toFloat()
                        val x = cx + r * cos(angle).toFloat()
                        val y = cy + r * sin(angle).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.sweepGradient(
                            colors = listOf(progressColor, secondaryAccentColor, progressColor)
                        ),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                } else {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(progressColor, secondaryAccentColor, progressColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
        content()
    }
}

/**
 * Interactive M3 Expressive Stacked Screen-Time Bar Chart:
 * Shows Productive (sage), Neutral (soft secondary), and Distracting (warm terracotta)
 * composition per day/bucket, dashed goal line, and bouncy highlight on selection.
 */
@Composable
fun ScreenTimeBarChart(
    points: List<DailyUsagePoint>,
    goalMinutes: Int,
    selectedIndex: Int?,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val productiveColor = MindfulTheme.colors.productiveSage
    val distractingColor = MindfulTheme.colors.distractingWarm
    val neutralColor = MaterialTheme.colorScheme.secondary
    val mutedText = MindfulTheme.colors.mutedText
    val gridColor = MindfulTheme.colors.cardBorder
    val goldAccent = MindfulTheme.colors.accentGold

    val maxMinutes = remember(points, goalMinutes) {
        val highestData = points.maxOfOrNull { it.totalMinutes } ?: 0
        val rawMax = max(highestData, goalMinutes).coerceAtLeast(60)
        val maxHours = ceil(rawMax / 60.0).toInt().coerceAtLeast(2)
        maxHours * 60
    }
    val maxHours = maxMinutes / 60

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val ticks = listOf(maxHours, (maxHours * 2) / 3, maxHours / 3, 0)
                ticks.forEach { hr ->
                    Text(
                        text = "${hr}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 28.dp)
                ) {
                    val chartH = size.height
                    val chartW = size.width
                    for (i in 0..3) {
                        val y = chartH * (i / 3f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.5f),
                            start = Offset(0f, y),
                            end = Offset(chartW, y),
                            strokeWidth = 1.5f
                        )
                    }
                    val goalFraction = (goalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    val goalY = chartH * (1f - goalFraction)
                    drawLine(
                        color = primary.copy(alpha = 0.78f),
                        start = Offset(0f, goalY),
                        end = Offset(chartW, goalY),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    points.forEachIndexed { index, point ->
                        val isSelected = selectedIndex == index
                        val fraction = (point.totalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                        val animatedFraction by animateFloatAsState(
                            targetValue = fraction,
                            animationSpec = MindfulMotion.expressiveSpring(),
                            label = "bar_$index"
                        )
                        val barCorner by animateDpAsState(
                            targetValue = if (isSelected) 12.dp else 9.dp,
                            animationSpec = MindfulMotion.snappySpring(),
                            label = "bar_corner_$index"
                        )
                        val hasBreakdown = point.productiveMinutes > 0 || point.distractingMinutes > 0
                        val prodRatio = if (hasBreakdown && point.totalMinutes > 0) {
                            (point.productiveMinutes.toFloat() / point.totalMinutes.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val distRatio = if (hasBreakdown && point.totalMinutes > 0) {
                            (point.distractingMinutes.toFloat() / point.totalMinutes.toFloat()).coerceIn(0f, 1f - prodRatio)
                        } else 0f
                        val neutralRatio = (1f - prodRatio - distRatio).coerceAtLeast(0f)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("chart_bar_$index")
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onBarSelected(index) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val minVisibleFraction = if (point.totalMinutes > 0) max(animatedFraction, 0.05f) else 0.02f
                                val barModifier = Modifier
                                    .fillMaxWidth(if (points.size > 8) 0.80f else 0.72f)
                                    .fillMaxHeight(minVisibleFraction)
                                    .clip(RoundedCornerShape(topStart = barCorner, topEnd = barCorner, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                2.dp,
                                                goldAccent,
                                                RoundedCornerShape(topStart = barCorner, topEnd = barCorner, bottomStart = 4.dp, bottomEnd = 4.dp)
                                            )
                                        } else Modifier
                                    )

                                if (hasBreakdown && point.totalMinutes > 0) {
                                    Column(modifier = barModifier) {
                                        if (distRatio > 0.02f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(distRatio)
                                                    .background(distractingColor)
                                            )
                                        }
                                        if (neutralRatio > 0.02f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(neutralRatio)
                                                    .background(neutralColor.copy(alpha = 0.85f))
                                            )
                                        }
                                        if (prodRatio > 0.02f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(prodRatio)
                                                    .background(productiveColor)
                                            )
                                        }
                                    }
                                } else {
                                    val overGoal = point.totalMinutes > goalMinutes && point.totalMinutes > 0
                                    val topColor = when {
                                        isSelected -> goldAccent
                                        overGoal -> distractingColor
                                        else -> primary
                                    }
                                    val bottomColor = when {
                                        isSelected -> primary
                                        overGoal -> distractingColor.copy(alpha = 0.6f)
                                        else -> neutralColor.copy(alpha = 0.65f)
                                    }
                                    Box(
                                        modifier = barModifier.background(
                                            Brush.verticalGradient(listOf(topColor, bottomColor))
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = point.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else mutedText,
                                    textAlign = TextAlign.Center,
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

/**
 * Interactive Material 3 Expressive Category Donut Chart showing Productive, Neutral,
 * and Leisure / Distracting composition with smooth spring arcs.
 */
@Composable
fun CategoryDonutChart(
    productiveMinutes: Int,
    neutralMinutes: Int,
    distractingMinutes: Int,
    selectedCategory: AppCategory?,
    onSelectCategory: (AppCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = (productiveMinutes + neutralMinutes + distractingMinutes).coerceAtLeast(1)
    val prodFrac by animateFloatAsState(
        targetValue = productiveMinutes.toFloat() / total.toFloat(),
        animationSpec = MindfulMotion.gentleSpring(),
        label = "donut_prod"
    )
    val neutFrac by animateFloatAsState(
        targetValue = neutralMinutes.toFloat() / total.toFloat(),
        animationSpec = MindfulMotion.gentleSpring(),
        label = "donut_neut"
    )
    val distFrac by animateFloatAsState(
        targetValue = distractingMinutes.toFloat() / total.toFloat(),
        animationSpec = MindfulMotion.gentleSpring(),
        label = "donut_dist"
    )

    val prodColor = MindfulTheme.colors.productiveSage
    val neutColor = MaterialTheme.colorScheme.secondary
    val distColor = MindfulTheme.colors.distractingWarm
    val trackColor = MindfulTheme.colors.trackBackground

    val hasData = (productiveMinutes + neutralMinutes + distractingMinutes) > 0

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseStroke = 16.dp.toPx()
                val activeStroke = 21.dp.toPx()
                val diameter = minOf(size.width, size.height) - activeStroke
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                if (!hasData) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = baseStroke, cap = StrokeCap.Round)
                    )
                } else {
                    val gap = 6f
                    val segments = listOf(
                        Triple(AppCategory.PRODUCTIVE, prodFrac, prodColor),
                        Triple(AppCategory.NEUTRAL, neutFrac, neutColor),
                        Triple(AppCategory.DISTRACTING, distFrac, distColor)
                    ).filter { it.second > 0.01f }

                    var startAngle = -90f
                    segments.forEach { (cat, frac, color) ->
                        val sweep = (frac * 360f - if (segments.size > 1) gap else 0f).coerceAtLeast(3f)
                        val isHighlighted = selectedCategory == null || selectedCategory == cat
                        val strokeW = if (selectedCategory == cat) activeStroke else baseStroke
                        drawArc(
                            color = color.copy(alpha = if (isHighlighted) 1f else 0.30f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        startAngle += frac * 360f
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val centerMins = when (selectedCategory) {
                    AppCategory.PRODUCTIVE -> productiveMinutes
                    AppCategory.NEUTRAL -> neutralMinutes
                    AppCategory.DISTRACTING -> distractingMinutes
                    null -> productiveMinutes + neutralMinutes + distractingMinutes
                }
                val centerLabel = selectedCategory?.displayName ?: "Total"
                Text(
                    text = if (hasData) formatDurationMinutes(centerMins) else "--",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val rows = listOf(
                Triple(AppCategory.PRODUCTIVE, productiveMinutes, prodColor),
                Triple(AppCategory.NEUTRAL, neutralMinutes, neutColor),
                Triple(AppCategory.DISTRACTING, distractingMinutes, distColor)
            )
            rows.forEach { (cat, mins, color) ->
                val pct = if (hasData) ((mins.toFloat() / total.toFloat()) * 100).toInt() else 0
                val isSelected = selectedCategory == cat
                Surface(
                    onClick = { onSelectCategory(if (isSelected) null else cat) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = if (isSelected) BorderStroke(1.5.dp, color) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("donut_legend_${cat.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (cat == AppCategory.DISTRACTING) "Leisure" else cat.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${formatDurationMinutes(mins)} ($pct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

/**
 * 24-Hour Circadian Rhythm Capsule Chart showing usage intensity across every hour of the day.
 */
@Composable
fun HourlyRhythmChart(
    hourlyMinutes: List<Int>,
    peakHour: Int?,
    modifier: Modifier = Modifier
) {
    val safeHours = if (hourlyMinutes.size == 24) hourlyMinutes else List(24) { 0 }
    val maxHourMins = (safeHours.maxOrNull() ?: 0).coerceAtLeast(15)
    val primary = MaterialTheme.colorScheme.primary
    val lateNightWarm = MindfulTheme.colors.distractingWarm
    val gold = MindfulTheme.colors.accentGold
    val track = MindfulTheme.colors.trackBackground
    val mutedText = MindfulTheme.colors.mutedText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            safeHours.forEachIndexed { hour, mins ->
                val target = (mins.toFloat() / maxHourMins.toFloat()).coerceIn(0f, 1f)
                val animated by animateFloatAsState(
                    targetValue = target,
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "hr_$hour"
                )
                val isLateNight = hour >= 22 || hour < 5
                val isPeak = peakHour == hour && mins > 0
                val barColor = when {
                    mins <= 0 -> track
                    isPeak -> gold
                    isLateNight -> lateNightWarm
                    else -> primary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(if (mins > 0) max(animated, 0.12f) else 0.08f)
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12a", "6a", "12p", "6p", "11p").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
            }
        }
    }
}

@Composable
fun AppIconAvatar(
    packageName: String,
    appName: String,
    category: AppCategory,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceIn(48, 128)
            val height = drawable.intrinsicHeight.coerceIn(48, 128)
            val bmp = createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    val tintBg = when (category) {
        AppCategory.PRODUCTIVE -> MindfulTheme.colors.productiveSage.copy(alpha = 0.18f)
        AppCategory.DISTRACTING -> MindfulTheme.colors.distractingWarm.copy(alpha = 0.20f)
        AppCategory.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant
    }
    val tintText = when (category) {
        AppCategory.PRODUCTIVE -> MindfulTheme.colors.productiveSage
        AppCategory.DISTRACTING -> MindfulTheme.colors.distractingWarm
        AppCategory.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tintBg)
            .border(1.dp, MindfulTheme.colors.cardBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "$appName icon",
                modifier = Modifier
                    .size(size * 0.78f)
                    .clip(RoundedCornerShape(9.dp))
            )
        } else {
            Text(
                text = appName.trim().take(2).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tintText
            )
        }
    }
}

fun formatDurationMinutes(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0m"
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}

fun formatDurationMillis(millis: Long): String {
    val totalMinutes = (millis / 60_000L).toInt()
    if (totalMinutes <= 0 && millis > 0L) return "<1m"
    return formatDurationMinutes(totalMinutes)
}

fun formatHourRange(hour24: Int): String {
    val formatHour: (Int) -> String = { h ->
        val norm = ((h % 24) + 24) % 24
        val amPm = if (norm < 12) "AM" else "PM"
        val h12 = when {
            norm == 0 -> 12
            norm > 12 -> norm - 12
            else -> norm
        }
        "$h12 $amPm"
    }
    return "${formatHour(hour24)} – ${formatHour(hour24 + 1)}"
}
