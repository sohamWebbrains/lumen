package com.lumen.music.core.motion

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

fun jellyStretch(velocityPxPerSecond: Float): Float =
    1f + (kotlin.math.abs(velocityPxPerSecond) / VELOCITY_FOR_MAX).coerceIn(0f, MAX_STRETCH)

@Composable
fun JellyThumb(
    diameter: () -> Dp,
    stretch: () -> Float,
    glow: Color,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier) {
        val base = diameter().toPx()
        val scaleX = stretch()
        val width = base * scaleX
        val height = base / scaleX
        val topLeft = Offset((size.width - width) / 2f, (size.height - height) / 2f)
        val glowRadius = base * GLOW_SCALE
        drawCircle(
            Brush.radialGradient(listOf(glow.copy(alpha = GLOW_ALPHA), Color.Transparent), center = center, radius = glowRadius),
            radius = glowRadius,
        )
        drawRoundRect(
            color = color,
            topLeft = topLeft,
            size = Size(width, height),
            cornerRadius = CornerRadius(height / 2f, height / 2f),
        )
        drawCircle(
            Color.Black.copy(alpha = SHADE_ALPHA),
            radius = height * SHADE_SCALE,
            center = center + Offset(0f, height * SHADE_SHIFT),
        )
    }
}

private const val VELOCITY_FOR_MAX = 4000f
private const val MAX_STRETCH = 0.25f
private const val GLOW_SCALE = 1.2f
private const val GLOW_ALPHA = 0.45f
private const val SHADE_ALPHA = 0.06f
private const val SHADE_SCALE = 0.3f
private const val SHADE_SHIFT = 0.18f
