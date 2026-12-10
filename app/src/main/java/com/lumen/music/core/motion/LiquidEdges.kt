package com.lumen.music.core.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlinx.coroutines.launch

@Stable
class LiquidEdges internal constructor(
    internal val start: Animatable<Float, *>,
    internal val end: Animatable<Float, *>,
) {
    val startPx: Float get() = start.value
    val endPx: Float get() = end.value
    val widthPx: Float get() = (end.value - start.value).coerceAtLeast(0f)
}

@Composable
fun rememberLiquidEdges(
    targetStart: Float,
    targetEnd: Float,
): LiquidEdges {
    val motion = LumenTheme.motion
    val edges = remember { LiquidEdges(Animatable(targetStart), Animatable(targetEnd)) }
    LaunchedEffect(targetStart, targetEnd) {
        val uninitialized = edges.start.value == 0f && edges.end.value == 0f
        if (uninitialized || targetEnd <= targetStart) {
            edges.start.snapTo(targetStart)
            edges.end.snapTo(targetEnd)
            return@LaunchedEffect
        }
        val movingForward = targetStart > edges.start.value
        launch {
            edges.start.animateTo(targetStart, if (movingForward) motion.trailingEdge() else motion.leadingEdge())
        }
        launch {
            edges.end.animateTo(targetEnd, if (movingForward) motion.leadingEdge() else motion.trailingEdge())
        }
    }
    return edges
}
