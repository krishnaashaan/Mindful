package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.example.domain.model.MotionIntensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive physics-based spring tokens.
 */
object MindfulMotion {
    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> interactiveSpring(intensity: MotionIntensity) = when (intensity) {
        MotionIntensity.MINIMAL -> spring<T>(
            dampingRatio = 0.92f,
            stiffness = Spring.StiffnessMedium
        )
        MotionIntensity.EXPRESSIVE -> spring<T>(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionIntensity.FULL -> spring<T>(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    fun duration(baseMillis: Int, intensity: MotionIntensity, enabled: Boolean): Int =
        if (!enabled) 0 else (baseMillis * intensity.scale).toInt().coerceAtLeast(1)
}

/**
 * Material 3 Expressive scalloped "cookie" shape (soft undulating lobes around a circle).
 * Ideal for Mindful Score emblems, streak medallions, and expressive hero badges.
 */
class ScallopedCookieShape(
    private val lobes: Int = 8,
    private val amplitudeFraction: Float = 0.075f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(cx, cy) * (1f - amplitudeFraction)
        val amp = minOf(cx, cy) * amplitudeFraction
        val steps = 120
        val path = Path()

        for (i in 0..steps) {
            val theta = (i.toFloat() / steps.toFloat()) * (2.0 * PI)
            val r = baseRadius + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive 4-lobe organic pillow / clover shape for accent tiles and stat medallions.
 */
class SoftCloverShape(
    private val amplitudeFraction: Float = 0.06f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx * (1f - amplitudeFraction)
        val ry = cy * (1f - amplitudeFraction)
        val steps = 96
        val path = Path()

        for (i in 0..steps) {
            val theta = (i.toFloat() / steps.toFloat()) * (2.0 * PI)
            val wave = 1f + amplitudeFraction * cos(4.0 * (theta - PI / 4.0)).toFloat()
            val x = cx + rx * wave * cos(theta).toFloat()
            val y = cy + ry * wave * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Helper for M3 Expressive segmented grouped list containers where outer corners
 * are generously rounded (24dp) and adjacent inner corners stay tighter (8dp).
 */
fun expressiveGroupedCardShape(
    index: Int,
    totalCount: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 8.dp
): RoundedCornerShape {
    return when {
        totalCount <= 1 -> RoundedCornerShape(outerRadius)
        index == 0 -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius
        )
        index == totalCount - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius
        )
        else -> RoundedCornerShape(innerRadius)
    }
}
