package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable

@Composable
fun PlayBubble(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = LumenTheme.dimens.playBubbleSmall,
) {
    val colors = LumenTheme.colors
    val reduceMotion = LumenTheme.reduceMotion
    val morph by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = LumenTheme.motion.settle(),
        label = "playMorph",
    )
    val glow = rememberGlowPulse(isPlaying && !reduceMotion)
    val label = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play)
    Box(
        modifier =
            modifier
                .size(size)
                .bubblyClickable(onClick = onClick, depth = BubbleDepth.Deep, role = Role.Button)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    alpha = glow.value
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }.drawBehind {
                    val radius = this.size.minDimension / 2f * GLOW_SCALE
                    drawCircle(
                        Brush.radialGradient(listOf(colors.accent, Color.Transparent), center = center, radius = radius),
                        radius = radius,
                    )
                },
        )
        Canvas(Modifier.size(size)) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                Brush.radialGradient(
                    listOf(colors.accentFillStart, colors.accentFillEnd),
                    center = Offset(this.size.width * GLOSS_X, this.size.height * GLOSS_Y),
                    radius = radius * 2f,
                ),
            )
            drawCircle(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = GLOSS_ALPHA), Color.Transparent),
                    startY = 0f,
                    endY = this.size.height * GLOSS_STOP,
                ),
                radius = radius * GLOSS_RADIUS,
                center = Offset(center.x, center.y - radius * GLOSS_SHIFT),
            )
            drawCircle(Color.White.copy(alpha = RIM_ALPHA), radius = radius - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
            drawPlayPause(morph, colors.onAccent)
        }
    }
}

@Composable
private fun rememberGlowPulse(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(GLOW_REST) }
    val transition = rememberInfiniteTransition(label = "playGlow")
    return transition.animateFloat(
        initialValue = GLOW_LOW,
        targetValue = GLOW_HIGH,
        animationSpec = infiniteRepeatable(tween(PULSE_HALF_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "playGlowAlpha",
    )
}

private fun DrawScope.drawPlayPause(
    progress: Float,
    color: Color,
) {
    val glyph = size.minDimension * GLYPH_FRACTION
    val left = center.x - glyph / 2f + glyph * PLAY_NUDGE * (1f - progress)
    val top = center.y - glyph / 2f

    fun lerp(
        a: Float,
        b: Float,
    ) = a + (b - a) * progress

    fun point(
        playX: Float,
        playY: Float,
        pauseX: Float,
        pauseY: Float,
    ) = Offset(left + glyph * lerp(playX, pauseX), top + glyph * lerp(playY, pauseY))
    val leftShape =
        listOf(
            point(0f, 0f, 0f, 0f),
            point(HALF, QUARTER, BAR, 0f),
            point(HALF, THREE_QUARTERS, BAR, 1f),
            point(0f, 1f, 0f, 1f),
        )
    val rightShape =
        listOf(
            point(HALF, QUARTER, 1f - BAR, 0f),
            point(1f, HALF, 1f, 0f),
            point(1f, HALF, 1f, 1f),
            point(HALF, THREE_QUARTERS, 1f - BAR, 1f),
        )
    val effect = PathEffect.cornerPathEffect(glyph * CORNER)
    listOf(leftShape, rightShape).forEach { points ->
        val path =
            Path().apply {
                moveTo(points[0].x, points[0].y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
        drawPath(path, color, style = Fill)
        drawPath(path, color, style = Stroke(width = glyph * OUTLINE, pathEffect = effect))
    }
}

private const val GLOW_SCALE = 1.45f
private const val GLOW_REST = 0.22f
private const val GLOW_LOW = 0.25f
private const val GLOW_HIGH = 0.45f
private const val PULSE_HALF_MILLIS = 833
private const val GLOSS_X = 0.35f
private const val GLOSS_Y = 0.25f
private const val GLOSS_ALPHA = 0.35f
private const val GLOSS_STOP = 0.55f
private const val GLOSS_RADIUS = 0.82f
private const val GLOSS_SHIFT = 0.12f
private const val RIM_ALPHA = 0.35f
private const val GLYPH_FRACTION = 0.34f
private const val PLAY_NUDGE = 0.08f
private const val HALF = 0.5f
private const val QUARTER = 0.25f
private const val THREE_QUARTERS = 0.75f
private const val BAR = 0.34f
private const val CORNER = 0.08f
private const val OUTLINE = 0.06f
