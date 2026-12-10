package com.lumen.music.core.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun animateDragLift(isDragging: Boolean): State<Float> =
    animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = LumenTheme.motion.stretch(),
        label = "dragLift",
    )

fun Modifier.dragLift(
    lift: () -> Float,
    shape: Shape,
    shadowColor: Color,
): Modifier =
    graphicsLayer {
        val value = lift()
        val scale = 1f + LIFT_SCALE * value
        scaleX = scale
        scaleY = scale
        shadowElevation = LIFT_ELEVATION.toPx() * value.coerceAtLeast(0f)
        this.shape = shape
        ambientShadowColor = shadowColor
        spotShadowColor = shadowColor
        clip = false
    }

private const val LIFT_SCALE = 0.04f
private val LIFT_ELEVATION = 18.dp
