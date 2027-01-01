package com.example.ui.components
import androidx.compose.ui.unit.dp
import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Calm ambient movement for key surfaces; intentionally slow to avoid visual noise. */
@Composable
fun Modifier.gentleFloat(): Modifier {
    val intensity = LocalMotionIntensity.current
    val enabled = LocalMotionEnabled.current && ValueAnimator.areAnimatorsEnabled() &&
        intensity != com.example.domain.model.MotionIntensity.MINIMAL
    val offset = remember { Animatable(0f) }
    LaunchedEffect(enabled, intensity) {
        if (enabled) {
            while (true) {
                val duration = com.example.ui.theme.MindfulMotion.duration(2800, intensity, true)
                offset.animateTo(-1.5f, tween(duration, easing = FastOutSlowInEasing))
                offset.animateTo(1.5f, tween(duration, easing = FastOutSlowInEasing))
            }
        } else {
            offset.snapTo(0f)
        }
    }
    return graphicsLayer { translationY = offset.value }
}

/** A small breathing light used as a living accent beside progress and goal content. */
@Composable
fun BreathingHalo(
    color: Color,
    modifier: Modifier = Modifier,
    isBreathing: Boolean = true
) {
    val intensity = LocalMotionIntensity.current
    val enabled = isBreathing && LocalMotionEnabled.current && ValueAnimator.areAnimatorsEnabled() &&
        intensity != com.example.domain.model.MotionIntensity.MINIMAL
    val scale = remember { Animatable(0.9f) }
    LaunchedEffect(enabled, intensity) {
        if (enabled) {
            while (true) {
                val duration = com.example.ui.theme.MindfulMotion.duration(2200, intensity, true)
                scale.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
                scale.animateTo(0.78f, tween(duration, easing = FastOutSlowInEasing))
            }
        } else {
            scale.animateTo(0.9f, tween(350))
        }
    }
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        drawCircle(color.copy(alpha = 0.10f), radius * scale.value, Offset(size.width / 2, size.height / 2))
        drawCircle(color.copy(alpha = 0.25f), radius * 0.47f * scale.value, Offset(size.width / 2, size.height / 2))
        drawCircle(color, radius * 0.19f, Offset(size.width / 2, size.height / 2))
    }
}

@Composable
fun OrganicFocusShape(
    progress: Float,
    isBreathing: Boolean,
    isCompleted: Boolean,
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    val motionEnabled = LocalMotionEnabled.current && ValueAnimator.areAnimatorsEnabled()
    val motionIntensity = LocalMotionIntensity.current
    val breathingDuration = com.example.ui.theme.MindfulMotion.duration(
        4200,
        motionIntensity,
        motionEnabled
    )
    val morph = remember { Animatable(0f) }
    val breath = remember { Animatable(0f) }
    LaunchedEffect(isBreathing && motionEnabled, motionIntensity) {
        if (isBreathing && motionEnabled &&
            motionIntensity != com.example.domain.model.MotionIntensity.MINIMAL
        ) {
            while (true) {
                morph.animateTo(1f, tween(breathingDuration, easing = FastOutSlowInEasing))
                morph.snapTo(0f)
                breath.animateTo(1f, tween(breathingDuration, easing = FastOutSlowInEasing))
                breath.snapTo(0f)
            }
        } else {
            morph.snapTo(0f)
            breath.snapTo(0f)
        }
    }
    val completionScale = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isCompleted) 1.045f else 1f,
        animationSpec = tween(
            com.example.ui.theme.MindfulMotion.duration(
                550,
                motionIntensity,
                motionEnabled
            ),
            easing = FastOutSlowInEasing
        ),
        label = "focus_completion_scale"
    )
    val completionColor = androidx.compose.animation.animateColorAsState(
        targetValue = if (isCompleted) secondary else primary,
        animationSpec = tween(
            com.example.ui.theme.MindfulMotion.duration(
                600,
                motionIntensity,
                motionEnabled
            )
        ),
        label = "focus_completion_color"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(size.width, size.height) * 0.47f * completionScale.value
        val morphAmount = morph.value * 0.018f
        val breathingAmount = breath.value * 0.012f
        val points = 144
        val shapePath = Path()
        val progressPath = Path()
        val limit = (points * progress.coerceIn(0f, 1f)).toInt()
        for (index in 0..points) {
            val angle = -PI / 2.0 + index.toDouble() / points * 2.0 * PI
            val contour = 1f +
                morphAmount * sin(3.0 * angle + morph.value * PI).toFloat() +
                breathingAmount * cos(2.0 * angle + breath.value * PI).toFloat()
            val radius = baseRadius * contour
            val point = Offset(
                cx + radius * cos(angle).toFloat(),
                cy + radius * sin(angle).toFloat()
            )
            if (index == 0) {
                shapePath.moveTo(point.x, point.y)
                progressPath.moveTo(point.x, point.y)
            } else {
                shapePath.lineTo(point.x, point.y)
                if (index <= limit) progressPath.lineTo(point.x, point.y)
            }
        }
        shapePath.close()
        drawPath(
            path = shapePath,
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.13f), secondary.copy(alpha = 0.035f), Color.Transparent),
                center = Offset(cx * 0.8f, cy * 0.7f),
                radius = baseRadius * 1.6f
            )
        )
        drawPath(
            path = shapePath,
            color = completionColor.value.copy(alpha = 0.35f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        if (limit > 1) {
            drawPath(
                path = progressPath,
                brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                    listOf(primary, secondary, primary),
                    center = Offset(cx, cy)
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
