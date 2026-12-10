package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun ShimmerGlass(
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.md,
) {
    val sweep = rememberShimmer(!LumenTheme.reduceMotion)
    val highlight = if (LumenTheme.colors.isDark) DARK_BAND else LIGHT_BAND
    GlassSurface(
        modifier =
            modifier.drawWithContent {
                drawContent()
                val position = sweep.value
                val bandStart = size.width * position
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = highlight), Color.Transparent),
                        start = Offset(bandStart - size.width * BAND_WIDTH, 0f),
                        end = Offset(bandStart, size.height),
                    ),
                )
            },
        shape = shape,
        tone = GlassTone.Thin,
        shadow = false,
    )
}

@Composable
private fun rememberShimmer(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(STATIC_POSITION) }
    val transition = rememberInfiniteTransition(label = "shimmer")
    return transition.animateFloat(
        initialValue = -BAND_WIDTH,
        targetValue = 1f + BAND_WIDTH * 2f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing)),
        label = "shimmerPosition",
    )
}

private const val SHIMMER_MILLIS = 1400
private const val BAND_WIDTH = 0.6f
private const val STATIC_POSITION = 0.55f
private const val DARK_BAND = 0.10f
private const val LIGHT_BAND = 0.45f
