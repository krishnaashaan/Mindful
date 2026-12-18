package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/** Calm ambient movement for key surfaces; intentionally slow to avoid visual noise. */
@Composable
fun Modifier.gentleFloat(): Modifier {
    val transition = rememberInfiniteTransition(label = "mindful_float")
    val offset = transition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset"
    )
    return graphicsLayer { translationY = offset.value }
}

/** A small breathing light used as a living accent beside progress and goal content. */
@Composable
fun BreathingHalo(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "breathing_halo")
    val scale = transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        drawCircle(color.copy(alpha = 0.10f * scale.value), radius * scale.value, Offset(size.width / 2, size.height / 2))
        drawCircle(color.copy(alpha = 0.25f), radius * 0.47f * scale.value, Offset(size.width / 2, size.height / 2))
        drawCircle(color, radius * 0.19f, Offset(size.width / 2, size.height / 2))
    }
}
