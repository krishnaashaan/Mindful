package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppUsageItem
import com.example.domain.model.CategoryTrendData
import com.example.domain.model.DailyPatternRow
import com.example.domain.model.DailyUsagePoint
import com.example.ui.theme.ChartEntertainment
import com.example.ui.theme.ChartOthers
import com.example.ui.theme.ChartProductivity
import com.example.ui.theme.ChartSocial
import com.example.ui.theme.ChartUtilities
import com.example.ui.theme.ChartWebSearch
import com.example.ui.theme.MindfulMotion
import com.example.ui.theme.MindfulTheme
import com.example.ui.theme.ScallopedCookieShape
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Staggered smooth entrance container (fade + gentle upward spring glide)
 * used across cards and rows to make every transition feel organic and alive.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (ValueAnimator.areAnimatorsEnabled()) {
            delay((index.coerceAtMost(8) * 42L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        } else {
            progress.snapTo(1f)
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 26f
        }
    ) {
        content()
    }
}

/**
 * Material 3 Expressive 8-lobe Scalloped Level Badge displaying the level number
 * with a gentle breathing scale animation (matching the Twilight Lavender mockup).
 */
@Composable
fun ScallopedLevelBadge(
    level: Int,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val motionEnabled = LocalMotionEnabled.current && ValueAnimator.areAnimatorsEnabled()
    val motionIntensity = LocalMotionIntensity.current
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(motionEnabled, motionIntensity) {
        if (motionEnabled && motionIntensity != com.example.domain.model.MotionIntensity.MINIMAL) {
            while (true) {
                val amplitude = 0.025f * motionIntensity.scale
                val duration = MindfulMotion.duration(2600, motionIntensity, motionEnabled)
                pulse.animateTo(1f + amplitude, tween(duration, easing = FastOutSlowInEasing))
                pulse.animateTo(1f - amplitude * 0.6f, tween(duration, easing = FastOutSlowInEasing))
            }
        } else {
            pulse.snapTo(1f)
        }
    }
    val startColor = MindfulTheme.colors.chartGradientStart
    val endColor = MindfulTheme.colors.chartGradientEnd

    Box(
        modifier = modifier
            .size(size)
            .scale(pulse.value)
            .clip(ScallopedCookieShape(lobes = 8, amplitudeFraction = 0.085f))
            .background(
                Brush.linearGradient(
                    colors = listOf(startColor, endColor)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = level.toString(),
            style = if (size >= 70.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

/**
 * Expressive Gradient Bar Chart for the primary Statistics screen:
 * Soft vertical lavender/sage gradient rounded bars with animated rise,
 * subtle horizontal gridlines, dashed daily goal line, and tap selection.
 */
@Composable
fun GradientScreenTimeBarChart(
    points: List<DailyUsagePoint>,
    goalMinutes: Int,
    selectedIndex: Int?,
    onBarSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gradTop = MindfulTheme.colors.chartGradientStart
    val gradBottom = MindfulTheme.colors.chartGradientEnd.copy(alpha = 0.62f)
    val goldAccent = MindfulTheme.colors.accentGold
    val mutedText = MindfulTheme.colors.mutedText
    val gridColor = MindfulTheme.colors.cardBorder

    val maxMinutes = remember(points, goalMinutes) {
        val highestData = points.maxOfOrNull { it.totalMinutes } ?: 0
        val rawMax = max(highestData, goalMinutes).coerceAtLeast(60)
        val maxHours = ceil(rawMax / 60.0).toInt().coerceAtLeast(2)
        maxHours * 60
    }
    val maxHours = maxMinutes / 60

    val reveal = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(560, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(32.dp)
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
                            color = gridColor.copy(alpha = 0.45f),
                            start = Offset(0f, y),
                            end = Offset(chartW, y),
                            strokeWidth = 1.5f
                        )
                    }
                    val goalFraction = (goalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    val goalY = chartH * (1f - goalFraction)
                    drawLine(
                        color = gradTop.copy(alpha = 0.55f),
                        start = Offset(0f, goalY),
                        end = Offset(chartW, goalY),
                        strokeWidth = 2f,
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
                            targetValue = fraction * reveal.value,
                            animationSpec = MindfulMotion.expressiveSpring(),
                            label = "grad_bar_$index"
                        )
                        val barCorner by animateDpAsState(
                            targetValue = if (isSelected) 12.dp else 9.dp,
                            animationSpec = MindfulMotion.snappySpring(),
                            label = "grad_corner_$index"
                        )
                        val visibleFrac = if (point.totalMinutes > 0) max(animatedFraction, 0.05f) else 0.02f
                        val barShape = RoundedCornerShape(
                            topStart = barCorner,
                            topEnd = barCorner,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp
                        )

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
                                    .padding(horizontal = if (points.size > 9) 2.dp else 4.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (points.size > 9) 0.85f else 0.68f)
                                        .fillMaxHeight(visibleFrac)
                                        .clip(barShape)
                                        .background(
                                            if (isSelected) {
                                                Brush.verticalGradient(listOf(goldAccent, gradTop))
                                            } else {
                                                Brush.verticalGradient(listOf(gradTop, gradBottom))
                                            }
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(1.5.dp, Color.White.copy(alpha = 0.65f), barShape)
                                            } else Modifier
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .padding(horizontal = if (points.size > 9) 3.dp else 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (points.size > 9) point.label.take(1) else point.label,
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
 * Smooth Cubic Bézier Curvy Area Spline Chart ("Usage Trend"):
 * Features animated left-to-right curve drawing, vertical gradient fill under the curve,
 * glowing circular data nodes, dashed vertical guide line, and floating interactive tooltip pill.
 */
@Composable
fun CurvyTrendAreaChart(
    points: List<DailyUsagePoint>,
    selectedIndex: Int?,
    onSelectPoint: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val deepPrimary = MindfulTheme.colors.chartGradientEnd
    val mutedText = MindfulTheme.colors.mutedText
    val gridColor = MindfulTheme.colors.cardBorder
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceElevated = MindfulTheme.colors.surfaceElevated
    val onSurface = MaterialTheme.colorScheme.onSurface

    val maxMinutes = remember(points) {
        val highest = points.maxOfOrNull { it.totalMinutes } ?: 0
        val maxHours = ceil(highest.coerceAtLeast(60) / 60.0).toInt().coerceAtLeast(3)
        maxHours * 60
    }
    val maxHours = maxMinutes / 60

    val drawProgress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
    }

    val activeIdx = selectedIndex?.takeIf { it in points.indices }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            val density = LocalDensity.current
            val yAxisWidth = 34.dp
            val bottomLabelHeight = 26.dp
            val topPadding = 34.dp
            val chartWidthPx = with(density) { (maxWidth - yAxisWidth).toPx().coerceAtLeast(1f) }
            val chartHeightPx = with(density) { (maxHeight - bottomLabelHeight - topPadding).toPx().coerceAtLeast(1f) }
            val leftPadPx = with(density) { 10.dp.toPx() }
            val rightPadPx = with(density) { 10.dp.toPx() }
            val usableW = (chartWidthPx - leftPadPx - rightPadPx).coerceAtLeast(1f)

            val coords = remember(points, maxMinutes, usableW, chartHeightPx) {
                if (points.isEmpty()) emptyList()
                else points.mapIndexed { idx, pt ->
                    val xFrac = if (points.size == 1) 0.5f else idx.toFloat() / (points.size - 1).toFloat()
                    val yFrac = (pt.totalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    Offset(
                        x = leftPadPx + xFrac * usableW,
                        y = chartHeightPx * (1f - yFrac)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                // Y-axis hour ticks
                Column(
                    modifier = Modifier
                        .width(yAxisWidth)
                        .fillMaxHeight()
                        .padding(top = topPadding, bottom = bottomLabelHeight),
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

                // Plot area + interactive tap detection
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topPadding, bottom = bottomLabelHeight)
                            .testTag("curvy_usage_trend_canvas")
                            .pointerInput(coords) {
                                detectTapGestures { tapOffset ->
                                    if (coords.isNotEmpty()) {
                                        val nearest = coords.indices.minByOrNull { idx ->
                                            kotlin.math.abs(coords[idx].x - tapOffset.x)
                                        }
                                        if (nearest != null) onSelectPoint(nearest)
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height

                        // Subtle horizontal gridlines
                        for (i in 0..3) {
                            val y = h * (i / 3f)
                            drawLine(
                                color = gridColor.copy(alpha = 0.42f),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.4f
                            )
                        }

                        if (coords.size >= 2) {
                            val smoothPath = buildCubicSplinePath(coords)
                            val partialLinePath = Path()
                            val pathMeasure = PathMeasure()
                            pathMeasure.setPath(smoothPath, false)
                            pathMeasure.getSegment(
                                startDistance = 0f,
                                stopDistance = pathMeasure.length * drawProgress.value,
                                destination = partialLinePath,
                                startWithMoveTo = true
                            )

                            // Gradient fill underneath full smooth curve (fades in with drawProgress)
                            val fillPath = Path().apply {
                                addPath(smoothPath)
                                lineTo(coords.last().x, h)
                                lineTo(coords.first().x, h)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        deepPrimary.copy(alpha = 0.34f * drawProgress.value),
                                        primary.copy(alpha = 0.04f * drawProgress.value)
                                    ),
                                    startY = 0f,
                                    endY = h
                                )
                            )

                            // Selected dashed vertical cursor line
                            if (activeIdx != null && activeIdx in coords.indices) {
                                val sel = coords[activeIdx]
                                drawLine(
                                    color = primary.copy(alpha = 0.55f),
                                    start = Offset(sel.x, 0f),
                                    end = Offset(sel.x, h),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                )
                            }

                            // Glowing soft halo under spline
                            drawPath(
                                path = partialLinePath,
                                color = primary.copy(alpha = 0.25f),
                                style = Stroke(
                                    width = 10f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Crisp curvy spline stroke
                            drawPath(
                                path = partialLinePath,
                                color = primary,
                                style = Stroke(
                                    width = 4.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Data nodes
                            coords.forEachIndexed { idx, pt ->
                                val ptThreshold = idx.toFloat() / (coords.size - 1).coerceAtLeast(1).toFloat()
                                if (drawProgress.value >= ptThreshold * 0.92f) {
                                    val isSel = activeIdx == idx
                                    if (isSel) {
                                        drawCircle(
                                            color = primary.copy(alpha = 0.28f),
                                            radius = 15f,
                                            center = pt
                                        )
                                    }
                                    drawCircle(
                                        color = surfaceColor,
                                        radius = if (isSel) 9.5f else 7f,
                                        center = pt
                                    )
                                    drawCircle(
                                        color = primary,
                                        radius = if (isSel) 6.5f else 4.5f,
                                        center = pt
                                    )
                                }
                            }
                        } else if (coords.size == 1) {
                            drawCircle(color = primary, radius = 8f, center = coords.first())
                        }
                    }

                    // Animated floating tooltip pill above selected point
                    if (activeIdx != null && activeIdx in coords.indices) {
                        val pt = points[activeIdx]
                        val nodeOffset = coords[activeIdx]
                        val tooltipW = 92.dp
                        val tooltipWPx = with(density) { tooltipW.toPx() }
                        val clampedX = (nodeOffset.x - tooltipWPx / 2f)
                            .coerceIn(0f, (chartWidthPx - tooltipWPx).coerceAtLeast(0f))
                        val targetY = (with(density) { topPadding.toPx() } + nodeOffset.y - with(density) { 54.dp.toPx() })
                            .coerceAtLeast(0f)

                        val animX by animateFloatAsState(
                            targetValue = clampedX,
                            animationSpec = MindfulMotion.snappySpring(),
                            label = "tooltip_x"
                        )
                        val animY by animateFloatAsState(
                            targetValue = targetY,
                            animationSpec = MindfulMotion.snappySpring(),
                            label = "tooltip_y"
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = drawProgress.value > 0.3f,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = surfaceElevated,
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                                    .width(tooltipW)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = formatDurationMinutes(pt.totalMinutes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = pt.subtitleDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // X-axis labels along the bottom
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomLabelHeight),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val step = if (points.size > 8) 2 else 1
                        points.forEachIndexed { idx, pt ->
                            if (idx % step == 0 || idx == points.lastIndex) {
                                Text(
                                    text = pt.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (activeIdx == idx) FontWeight.Bold else FontWeight.Normal,
                                    color = if (activeIdx == idx) primary else mutedText,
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
 * Multi-Series Smooth Curvy Category Trend Spline Chart ("Category Trend"):
 * Plots Entertainment, Social, and Productivity as animated cubic Bézier curves
 * with circular nodes and a color-coded legend row.
 */
@Composable
fun CurvyMultiLineCategoryChart(
    trendData: CategoryTrendData,
    modifier: Modifier = Modifier
) {
    val mutedText = MindfulTheme.colors.mutedText
    val gridColor = MindfulTheme.colors.cardBorder
    val surfaceColor = MaterialTheme.colorScheme.surface

    val maxMinutes = remember(trendData) {
        val peak = maxOf(
            trendData.entertainmentMinutes.maxOrNull() ?: 0,
            trendData.socialMinutes.maxOrNull() ?: 0,
            trendData.productivityMinutes.maxOrNull() ?: 0
        )
        val maxHours = ceil(peak.coerceAtLeast(60) / 60.0).toInt().coerceAtLeast(2)
        maxHours * 60
    }
    val maxHours = maxMinutes / 60

    val drawProgress = remember(trendData) { Animatable(0f) }
    LaunchedEffect(trendData) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, animationSpec = tween(880, easing = FastOutSlowInEasing))
    }

    val series = remember(trendData) {
        listOf(
            Triple("Entertainment", trendData.entertainmentMinutes, ChartEntertainment),
            Triple("Social", trendData.socialMinutes, ChartSocial),
            Triple("Productivity", trendData.productivityMinutes, ChartProductivity)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(maxHours, (maxHours * 2) / 3, maxHours / 3, 0).forEach { hr ->
                    Text(
                        text = "${hr}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    for (i in 0..3) {
                        val y = h * (i / 3f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.42f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.4f
                        )
                    }

                    series.forEach { (_, values, color) ->
                        if (values.size >= 2) {
                            val pts = values.mapIndexed { idx, mins ->
                                val x = (idx.toFloat() / (values.size - 1).toFloat()) * w
                                val yFrac = (mins.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                                Offset(x, h * (1f - yFrac))
                            }
                            val fullPath = buildCubicSplinePath(pts)
                            val partial = Path()
                            val pm = PathMeasure()
                            pm.setPath(fullPath, false)
                            pm.getSegment(0f, pm.length * drawProgress.value, partial, true)

                            drawPath(
                                path = partial,
                                color = color.copy(alpha = 0.22f),
                                style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = partial,
                                color = color,
                                style = Stroke(width = 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            pts.forEachIndexed { idx, p ->
                                val threshold = idx.toFloat() / (pts.size - 1).coerceAtLeast(1).toFloat()
                                if (drawProgress.value >= threshold * 0.9f) {
                                    drawCircle(color = surfaceColor, radius = 5.5f, center = p)
                                    drawCircle(color = color, radius = 3.8f, center = p)
                                }
                            }
                        }
                    }
                }

                // X-axis labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val labels = trendData.labels
                    val step = if (labels.size > 8) 2 else 1
                    labels.forEachIndexed { idx, lbl ->
                        if (idx % step == 0 || idx == labels.lastIndex) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            series.forEach { (name, _, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MindfulTheme.colors.mutedText
                    )
                }
            }
        }
    }
}

/**
 * Multi-App Expressive Donut Chart ("App Usage"):
 * Displays top 5 apps + "Others" with animated sweep reveal, total time centered in the ring,
 * and a right-side percentage legend.
 */
@Composable
fun MultiAppDonutChart(
    apps: List<AppUsageItem>,
    totalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        ChartEntertainment,
        ChartSocial,
        ChartWebSearch,
        ChartUtilities,
        ChartProductivity,
        ChartOthers
    )
    val trackColor = MindfulTheme.colors.trackBackground

    val slices = remember(apps, totalMinutes) {
        val totalAppsMillis = apps.sumOf { it.totalTimeMillis }
        if (apps.isEmpty() || totalAppsMillis <= 0L) {
            emptyList()
        } else {
            val topFive = apps.take(5).filter { it.totalTimeMillis > 0L }
            val remainingMillis = apps.drop(5).sumOf { it.totalTimeMillis }
            val result = mutableListOf<Triple<String, Pair<Long, Int>, Color>>()
            var pctUsed = 0
            topFive.forEachIndexed { idx, app ->
                val pct = ((app.totalTimeMillis.toDouble() / totalAppsMillis.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
                pctUsed += pct
                result.add(Triple(app.appName, app.totalTimeMillis to pct, palette[idx % palette.size]))
            }
            if (remainingMillis > 0L) {
                val othersPct = (100 - pctUsed).coerceAtLeast(0)
                result.add(Triple("Others", remainingMillis to othersPct, ChartOthers))
            }
            result
        }
    }

    val sweepReveal = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        sweepReveal.snapTo(0f)
        sweepReveal.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
    }

    val sliceSumMillis = slices.sumOf { it.second.first }.coerceAtLeast(1L)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 19.dp.toPx()
                val diameter = minOf(size.width, size.height) - strokePx
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                if (slices.isEmpty()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                } else {
                    var startAngle = -90f
                    slices.forEach { (_, weightPair, color) ->
                        val rawSweep = (weightPair.first.toFloat() / sliceSumMillis.toFloat()) * 360f * sweepReveal.value
                        if (rawSweep > 1f) {
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = (rawSweep - 2.5f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                        }
                        startAngle += rawSweep
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (totalMinutes > 0) formatDurationMinutes(totalMinutes) else "0m",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (slices.isEmpty()) {
                Text(
                    text = "Grant Usage Access or use apps to view your app breakdown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )
            } else {
                slices.forEach { (name, weightPair, color) ->
                    val pct = weightPair.second
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MindfulTheme.colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

/**
 * 7x9 Animated Daily Pattern Heatmap ("Daily Pattern"):
 * Rows: Mon..Sun, Columns: 6a, 8a, 10a, 12p, 2p, 4p, 6p, 8p, 10p.
 * Tap any cell to inspect exact usage minutes for that day & two-hour block.
 */
@Composable
fun DailyPatternHeatmap(
    rows: List<DailyPatternRow>,
    selectedCell: Pair<Int, Int>?,
    onCellClick: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeLabels = listOf("6a", "8a", "10a", "12p", "2p", "4p", "6p", "8p", "10p")
    val primary = MaterialTheme.colorScheme.primary
    val deepPrimary = MindfulTheme.colors.chartGradientEnd
    val track = MindfulTheme.colors.trackBackground
    val mutedText = MindfulTheme.colors.mutedText

    val maxCellMinutes = remember(rows) {
        rows.flatMap { it.twoHourSlotMinutes }.maxOrNull()?.coerceAtLeast(20) ?: 20
    }

    val reveal = remember(rows) { Animatable(0f) }
    LaunchedEffect(rows) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val levels = listOf(
        track.copy(alpha = 0.72f),
        deepPrimary.copy(alpha = 0.28f),
        deepPrimary.copy(alpha = 0.52f),
        primary.copy(alpha = 0.76f),
        primary
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Time column headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(34.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                timeLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = mutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 7 Day rows
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEachIndexed { dayIdx, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        modifier = Modifier.width(34.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.twoHourSlotMinutes.take(9).forEachIndexed { slotIdx, mins ->
                            val ratio = (mins.toFloat() / maxCellMinutes.toFloat()).coerceIn(0f, 1f)
                            val levelIdx = when {
                                mins <= 0 -> 0
                                ratio < 0.25f -> 1
                                ratio < 0.50f -> 2
                                ratio < 0.75f -> 3
                                else -> 4
                            }
                            val isSelected = selectedCell == (dayIdx to slotIdx)
                            val cellScale = (0.75f + 0.25f * reveal.value).coerceIn(0.75f, 1f)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.08f)
                                    .scale(if (isSelected) 1.08f else cellScale)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(levels[levelIdx])
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                1.5.dp,
                                                MindfulTheme.colors.accentGold,
                                                RoundedCornerShape(5.dp)
                                            )
                                        } else Modifier
                                    )
                                    .testTag("heatmap_cell_${dayIdx}_$slotIdx")
                                    .clickable { onCellClick(dayIdx, slotIdx) }
                            )
                        }
                    }
                }
            }
        }

        // Selected cell readout chip
        AnimatedVisibility(visible = selectedCell != null) {
            selectedCell?.let { (dIdx, sIdx) ->
                val row = rows.getOrNull(dIdx)
                val mins = row?.twoHourSlotMinutes?.getOrNull(sIdx) ?: 0
                val timeSlot = timeLabels.getOrNull(sIdx) ?: ""
                if (row != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        Text(
                            text = "${row.dayLabel} • $timeSlot window: ${formatDurationMinutes(mins)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Less",
                style = MaterialTheme.typography.labelSmall,
                color = mutedText
            )
            Spacer(modifier = Modifier.width(8.dp))
            levels.forEach { lvlColor ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(lvlColor)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "More",
                style = MaterialTheme.typography.labelSmall,
                color = mutedText
            )
        }
    }
}

/**
 * Builds a smooth Catmull-Rom / cubic Bézier spline path passing gracefully through all points.
 */
private fun buildCubicSplinePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val controlX1 = (p0.x + p1.x) / 2f
        val controlX2 = (p0.x + p1.x) / 2f
        path.cubicTo(controlX1, p0.y, controlX2, p1.y, p1.x, p1.y)
    }
    return path
}
