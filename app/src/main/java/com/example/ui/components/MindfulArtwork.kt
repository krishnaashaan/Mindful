package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ForestMountainFar
import com.example.ui.theme.ForestMountainMid
import com.example.ui.theme.ForestMountainNear
import com.example.ui.theme.ForestPineSilhouette
import com.example.ui.theme.ForestSkyHorizon
import com.example.ui.theme.ForestSkyTop
import com.example.ui.theme.ForestSunCore
import com.example.ui.theme.ForestSunGlow
import com.example.ui.theme.MindfulTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Atmospheric Scandinavian mountain, sunrise, lookout tower, and pine silhouette
 * landscape rendered via Compose Canvas. Adapts smoothly to any container size.
 */
@Composable
fun ScandinavianForestLandscape(
    modifier: Modifier = Modifier,
    showSun: Boolean = true,
    bottomFadeColor: Color = MaterialTheme.colorScheme.background,
    alpha: Float = 1f,
    variant: Int = 0
) {
    val scene = Math.floorMod(variant, 4)
    val isLavender = MindfulTheme.colors.isLavenderPalette
    val palette = when (scene) {
        1 -> listOf(
            Color(0xFF071923), Color(0xFF17434B), Color(0xFF77C4A5), Color(0xFFB7F0CA),
            Color(0xFF183D46), Color(0xFF17333C), Color(0xFF10252D), Color(0xFF091A22)
        )
        2 -> listOf(
            Color(0xFF10172D), Color(0xFF37385E), Color(0xFFB9A7F2), Color(0xFFE7DDFC),
            Color(0xFF292E50), Color(0xFF202641), Color(0xFF171E35), Color(0xFF0B1428)
        )
        3 -> listOf(
            ForestSkyTop, ForestSkyHorizon, ForestSunGlow, ForestSunCore,
            ForestMountainFar, ForestMountainMid, ForestMountainNear, ForestPineSilhouette
        )
        else -> if (isLavender) {
            listOf(
                com.example.ui.theme.TwilightSkyTop,
                com.example.ui.theme.TwilightSkyHorizon,
                com.example.ui.theme.TwilightSunGlow,
                com.example.ui.theme.TwilightSunCore,
                com.example.ui.theme.TwilightMountainFar,
                com.example.ui.theme.TwilightMountainMid,
                com.example.ui.theme.TwilightMountainNear,
                com.example.ui.theme.TwilightPineSilhouette
            )
        } else {
            listOf(
                ForestSkyTop, ForestSkyHorizon, ForestSunGlow, ForestSunCore,
                ForestMountainFar, ForestMountainMid, ForestMountainNear, ForestPineSilhouette
            )
        }
    }
    val skyTop = palette[0]
    val skyHorizon = palette[1]
    val sunGlow = palette[2]
    val sunCore = palette[3]
    val mountainFar = palette[4]
    val mountainMid = palette[5]
    val mountainNear = palette[6]
    val pineSil = palette[7]

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to skyTop.copy(alpha = alpha),
                    0.48f to mountainFar.copy(alpha = 0.85f * alpha),
                    0.74f to skyHorizon.copy(alpha = 0.78f * alpha),
                    1.0f to bottomFadeColor
                )
            ),
            size = size
        )

        if (showSun && scene == 1) {
            val auroraOne = Path().apply {
                moveTo(w * 0.08f, h * 0.32f)
                quadraticTo(w * 0.36f, h * 0.06f, w * 0.62f, h * 0.28f)
                quadraticTo(w * 0.82f, h * 0.42f, w, h * 0.16f)
            }
            val auroraTwo = Path().apply {
                moveTo(0f, h * 0.44f)
                quadraticTo(w * 0.36f, h * 0.18f, w * 0.68f, h * 0.38f)
                quadraticTo(w * 0.84f, h * 0.48f, w, h * 0.34f)
            }
            drawPath(
                auroraOne,
                color = sunCore.copy(alpha = 0.36f * alpha),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
            drawPath(
                auroraTwo,
                color = sunGlow.copy(alpha = 0.26f * alpha),
                style = Stroke(width = w * 0.035f, cap = StrokeCap.Round)
            )
        } else if (showSun) {
            val sunCenter = Offset(if (scene == 3) w * 0.28f else w * 0.78f, h * 0.42f)
            val celestialRadius = if (scene == 2) w * 0.045f else w * 0.068f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sunGlow.copy(alpha = 0.50f * alpha),
                        sunGlow.copy(alpha = 0.14f * alpha),
                        Color.Transparent
                    ),
                    center = sunCenter,
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = sunCenter
            )
            drawCircle(
                color = sunCore.copy(alpha = 0.94f * alpha),
                radius = celestialRadius,
                center = sunCenter
            )
            if (scene == 2) {
                listOf(
                    Offset(w * 0.18f, h * 0.24f),
                    Offset(w * 0.34f, h * 0.17f),
                    Offset(w * 0.56f, h * 0.31f),
                    Offset(w * 0.88f, h * 0.28f)
                ).forEach { star ->
                    drawCircle(sunCore.copy(alpha = 0.75f * alpha), w * 0.004f, star)
                }
            }
        }

        val farRidge = Path().apply {
            moveTo(0f, h * 0.67f)
            lineTo(w * 0.16f, h * 0.56f)
            lineTo(w * 0.34f, h * 0.64f)
            lineTo(w * 0.53f, h * 0.58f)
            lineTo(w * 0.74f, h * 0.65f)
            lineTo(w * 0.90f, h * 0.55f)
            lineTo(w, h * 0.60f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(farRidge, color = mountainFar.copy(alpha = 0.74f * alpha))

        val midRidge = Path().apply {
            moveTo(0f, h * 0.74f)
            lineTo(w * 0.22f, h * 0.63f)
            lineTo(w * 0.45f, h * 0.72f)
            lineTo(w * 0.68f, h * 0.64f)
            lineTo(w * 0.87f, h * 0.70f)
            lineTo(w, h * 0.66f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(midRidge, color = mountainMid.copy(alpha = 0.90f * alpha))

        val nearHill = Path().apply {
            moveTo(0f, h * 0.80f)
            quadraticTo(w * 0.24f, h * 0.74f, w * 0.50f, h * 0.83f)
            quadraticTo(w * 0.76f, h * 0.73f, w, h * 0.79f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(nearHill, color = mountainNear.copy(alpha = 0.96f * alpha))

        val towerX = if (scene == 3) w * 0.28f else w * 0.78f
        val towerBaseY = h * 0.78f
        val towerTopY = h * 0.69f
        val towerColor = pineSil.copy(alpha = 0.92f * alpha)
        drawLine(
            color = towerColor,
            start = Offset(towerX - w * 0.022f, towerBaseY),
            end = Offset(towerX - w * 0.014f, towerTopY + h * 0.025f),
            strokeWidth = 3f
        )
        drawLine(
            color = towerColor,
            start = Offset(towerX + w * 0.022f, towerBaseY),
            end = Offset(towerX + w * 0.014f, towerTopY + h * 0.025f),
            strokeWidth = 3f
        )
        drawLine(
            color = towerColor,
            start = Offset(towerX - w * 0.018f, (towerBaseY + towerTopY) * 0.52f),
            end = Offset(towerX + w * 0.018f, (towerBaseY + towerTopY) * 0.52f),
            strokeWidth = 2.2f
        )
        // Cabin roof & body
        drawRect(
            color = towerColor,
            topLeft = Offset(towerX - w * 0.024f, towerTopY + h * 0.010f),
            size = Size(w * 0.048f, h * 0.022f)
        )
        val roof = Path().apply {
            moveTo(towerX - w * 0.032f, towerTopY + h * 0.011f)
            lineTo(towerX, towerTopY - h * 0.008f)
            lineTo(towerX + w * 0.032f, towerTopY + h * 0.011f)
            close()
        }
        drawPath(roof, color = towerColor)

        // Pine trees framing left & right edges
        drawPineTree(w * 0.07f, h * 0.90f, w * 0.13f, h * 0.34f, pineSil.copy(alpha = alpha))
        drawPineTree(w * 0.17f, h * 0.92f, w * 0.11f, h * 0.27f, pineSil.copy(alpha = 0.92f * alpha))
        drawPineTree(w * 0.26f, h * 0.94f, w * 0.08f, h * 0.19f, pineSil.copy(alpha = 0.85f * alpha))
        drawPineTree(w * 0.93f, h * 0.90f, w * 0.13f, h * 0.32f, pineSil.copy(alpha = alpha))
        drawPineTree(w * 0.85f, h * 0.93f, w * 0.09f, h * 0.22f, pineSil.copy(alpha = 0.9f * alpha))

        // Gentle fade into screen background at the bottom edge
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.72f to Color.Transparent,
                    1.0f to bottomFadeColor
                )
            ),
            size = size
        )
    }
}

private fun DrawScope.drawPineTree(
    centerX: Float,
    baseY: Float,
    width: Float,
    height: Float,
    color: Color
) {
    val layers = 4
    for (i in 0 until layers) {
        val fraction = i / layers.toFloat()
        val layerWidth = width * (1f - fraction * 0.45f)
        val layerBottom = baseY - height * (fraction * 0.65f)
        val layerTop = layerBottom - height * 0.38f
        val path = Path().apply {
            moveTo(centerX, layerTop)
            lineTo(centerX - layerWidth / 2f, layerBottom)
            lineTo(centerX + layerWidth / 2f, layerBottom)
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * Minimalist mountain crest logo icon matching the Scandinavian brand identity.
 */
@Composable
fun MindfulCrestMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    sunColor: Color = MindfulTheme.colors.accentGold
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val backPeak = Path().apply {
            moveTo(w * 0.08f, h * 0.84f)
            lineTo(w * 0.34f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.68f, h * 0.34f)
            lineTo(w * 0.92f, h * 0.84f)
            close()
        }
        drawPath(backPeak, color = color.copy(alpha = 0.42f))

        val frontPeak = Path().apply {
            moveTo(w * 0.20f, h * 0.86f)
            lineTo(w * 0.50f, h * 0.30f)
            lineTo(w * 0.80f, h * 0.86f)
            close()
        }
        drawPath(frontPeak, color = color)

        drawCircle(
            color = sunColor,
            radius = w * 0.095f,
            center = Offset(w * 0.50f, h * 0.16f)
        )
    }
}

/**
 * Hexagonal emblem badge used for Level Crest and Achievements.
 */
@Composable
fun HexagonEmblemBadge(
    icon: ImageVector? = null,
    useMountainCrest: Boolean = false,
    size: Dp = 56.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MindfulTheme.colors.accentGold,
    locked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fillTop = if (locked) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        accentColor.copy(alpha = 0.24f)
    }
    val fillBottom = if (locked) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val effectiveBorder = if (locked) {
        MindfulTheme.colors.cardBorder
    } else {
        borderColor
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val hexPath = buildHexagonPath(this.size.width, this.size.height, inset = 4f)
            drawPath(
                path = hexPath,
                brush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
            )
            drawPath(
                path = hexPath,
                color = effectiveBorder,
                style = Stroke(
                    width = 4.5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        if (useMountainCrest) {
            MindfulCrestMark(
                modifier = Modifier.size(size * 0.52f),
                color = if (locked) MindfulTheme.colors.subtleText else accentColor,
                sunColor = if (locked) MindfulTheme.colors.subtleText else MindfulTheme.colors.accentGold
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (locked) MindfulTheme.colors.subtleText else accentColor,
                modifier = Modifier.size(size * 0.44f)
            )
        }
    }
}

private fun buildHexagonPath(width: Float, height: Float, inset: Float): Path {
    val cx = width / 2f
    val cy = height / 2f
    val r = (minOf(width, height) / 2f) - inset
    return Path().apply {
        for (i in 0 until 6) {
            val angleRad = PI / 180.0 * (60 * i - 90)
            val x = cx + (r * cos(angleRad)).toFloat()
            val y = cy + (r * sin(angleRad)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

/**
 * Custom Scandinavian smartphone + bar chart + settings badge illustration
 * for the Grant Usage Access onboarding screen.
 */
@Composable
fun UsagePermissionIllustration(
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val border = MindfulTheme.colors.cardBorder
    val gold = MindfulTheme.colors.accentGold

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft ambient sage halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.50f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.50f)
        )

        // Stylized phone body
        val phoneW = w * 0.52f
        val phoneH = h * 0.78f
        val phoneLeft = w * 0.20f
        val phoneTop = h * 0.11f
        drawRoundRect(
            color = surface,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(26f, 26f)
        )
        drawRoundRect(
            color = border,
            topLeft = Offset(phoneLeft, phoneTop),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(26f, 26f),
            style = Stroke(width = 4f)
        )

        // Top speaker pill
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(phoneLeft + phoneW * 0.34f, phoneTop + phoneH * 0.06f),
            size = Size(phoneW * 0.32f, phoneH * 0.03f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Four analytics bars inside phone screen
        val barHeights = listOf(0.24f, 0.44f, 0.34f, 0.56f)
        val barWidth = phoneW * 0.12f
        val barSpacing = phoneW * 0.065f
        val startX = phoneLeft + phoneW * 0.16f
        val baseY = phoneTop + phoneH * 0.72f
        barHeights.forEachIndexed { idx, frac ->
            val bh = phoneH * 0.52f * frac
            val bx = startX + idx * (barWidth + barSpacing)
            drawRoundRect(
                color = if (idx == 3) primary else primary.copy(alpha = 0.65f),
                topLeft = Offset(bx, baseY - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        // Subtle horizontal baseline
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(phoneLeft + phoneW * 0.14f, baseY + 12f),
            size = Size(phoneW * 0.72f, 6f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Floating settings/shield tile overlapping bottom-right of phone
        val tileSize = w * 0.30f
        val tileLeft = phoneLeft + phoneW * 0.68f
        val tileTop = phoneTop + phoneH * 0.55f
        drawRoundRect(
            color = surfaceVariant,
            topLeft = Offset(tileLeft, tileTop),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(22f, 22f)
        )
        drawRoundRect(
            color = primary.copy(alpha = 0.6f),
            topLeft = Offset(tileLeft, tileTop),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(22f, 22f),
            style = Stroke(width = 3.5f)
        )

        // Minimalist gear icon inside tile
        val gearCenter = Offset(tileLeft + tileSize / 2f, tileTop + tileSize / 2f)
        val gearRadius = tileSize * 0.24f
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val tx = gearCenter.x + (gearRadius * 1.25f * cos(angle)).toFloat()
            val ty = gearCenter.y + (gearRadius * 1.25f * sin(angle)).toFloat()
            drawCircle(
                color = gold,
                radius = tileSize * 0.065f,
                center = Offset(tx, ty)
            )
        }
        drawCircle(
            color = gold,
            radius = gearRadius,
            center = gearCenter,
            style = Stroke(width = tileSize * 0.11f)
        )
        drawCircle(
            color = surfaceVariant,
            radius = gearRadius * 0.46f,
            center = gearCenter
        )
    }
}
