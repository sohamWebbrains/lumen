package com.lumen.music.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun ProgressRing(
    progress: Float,
    stroke: Dp,
    modifier: Modifier = Modifier,
    color: Color = LumenTheme.colors.accentGlow,
    trackColor: Color = LumenTheme.colors.trackInactive,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), LumenTheme.motion.settle(), label = "ringProgress")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val width = stroke.toPx()
            val inset = Offset(width / 2f, width / 2f)
            val arc = Size(size.width - width, size.height - width)
            drawArc(trackColor, 0f, FULL_SWEEP, useCenter = false, topLeft = inset, size = arc, style = Stroke(width))
            if (shown > 0f) {
                drawArc(
                    color,
                    TOP_ANGLE,
                    FULL_SWEEP * shown.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = inset,
                    size = arc,
                    style = Stroke(width),
                )
            }
        }
        content()
    }
}

private const val FULL_SWEEP = 360f
private const val TOP_ANGLE = -90f
