package com.lumen.music.core.motion

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LikeBurst(
    progress: () -> Float,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    particleCount: Int = DEFAULT_PARTICLES,
) {
    Canvas(modifier) {
        val value = progress()
        if (value <= 0f || value >= 1f) return@Canvas
        val eased = 1f - (1f - value) * (1f - value)
        val center = Offset(size.width / 2f, size.height / 2f)
        val startDistance = size.minDimension * START_FRACTION
        val endDistance = size.minDimension * END_FRACTION
        val startRadius = START_RADIUS.toPx()
        val endRadius = END_RADIUS.toPx()
        repeat(particleCount) { index ->
            val angle = 2f * PI.toFloat() * index / particleCount + ANGLE_OFFSET
            val distance = startDistance + (endDistance - startDistance) * eased
            val particleCenter = center + Offset(cos(angle) * distance, sin(angle) * distance)
            val color = colors[index % colors.size]
            drawCircle(
                color = color.copy(alpha = (1f - value) * color.alpha),
                radius = startRadius + (endRadius - startRadius) * value,
                center = particleCenter,
            )
            drawCircle(
                color = Color.White.copy(alpha = (1f - value) * HIGHLIGHT_ALPHA),
                radius = (startRadius + (endRadius - startRadius) * value) * HIGHLIGHT_SCALE,
                center = particleCenter - Offset(startRadius * HIGHLIGHT_SHIFT, startRadius * HIGHLIGHT_SHIFT),
            )
        }
    }
}

const val LIKE_BURST_MILLIS = 300
private const val DEFAULT_PARTICLES = 7
private const val START_FRACTION = 0.22f
private const val END_FRACTION = 0.62f
private const val ANGLE_OFFSET = -0.35f
private const val HIGHLIGHT_ALPHA = 0.7f
private const val HIGHLIGHT_SCALE = 0.4f
private const val HIGHLIGHT_SHIFT = 0.3f
private val START_RADIUS = 4.dp
private val END_RADIUS = 1.5.dp
