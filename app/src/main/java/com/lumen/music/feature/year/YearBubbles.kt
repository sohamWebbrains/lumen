package com.lumen.music.feature.year

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.YearColors
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

private class BubblePose(
    val x: Float,
    val y: Float,
    val size: Float,
    val rotation: Float,
)

private class Dot(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val depth: Float,
)

private fun poses(page: YearPage): List<BubblePose> =
    when (page) {
        YearPage.Minutes -> MinutesPoses
        YearPage.Genre -> GenrePoses
        YearPage.Artists, YearPage.Songs -> ListPoses
        YearPage.Summary -> SummaryPoses
    }

@Composable
fun YearBubbles(
    pages: List<YearPage>,
    position: () -> Float,
    tilt: State<Offset>,
    modifier: Modifier = Modifier,
) {
    val drift = rememberDrift(LumenTheme.reduceMotion)
    val orb = painterResource(R.drawable.lumen_orb)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val fit = (maxHeight / FULL_HEIGHT).coerceIn(MIN_FIT, 1f)
        Canvas(Modifier.fillMaxSize()) {
            val clear = textPart(pages, position())
            Dots.forEach { dot ->
                val alpha = if (dot.y < LIST_END) 1f - clear else 1f
                val sway = sin(drift.value * FULL_TURN + dot.x * FULL_TURN) * DOT_DRIFT.toPx()
                drawCircle(
                    dot.color,
                    radius = dot.radius.dp.toPx(),
                    center =
                        Offset(
                            dot.x * size.width + tilt.value.x * dot.depth.dp.toPx(),
                            dot.y * size.height + sway - tilt.value.y * dot.depth.dp.toPx(),
                        ),
                    alpha = alpha,
                )
            }
        }
        repeat(BUBBLES) { index ->
            Box(
                Modifier.size(BUBBLE).graphicsLayer {
                    val at = position().coerceIn(0f, (pages.size - 1).toFloat())
                    val from = floor(at).toInt()
                    val to = (from + 1).coerceAtMost(pages.size - 1)
                    val start = poses(pages[from])[index]
                    val end = poses(pages[to])[index]
                    val part = at - from
                    val depth = DEPTH[index] * density
                    val bob = sin(drift.value * FULL_TURN + index * BOB_PHASE) * BOB.toPx()
                    val scale = lerp(start.size, end.size, part) / BUBBLE.value * fit
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(start.x, end.x, part) * width - size.width / 2 + tilt.value.x * depth
                    translationY = lerp(start.y, end.y, part) * height - size.height / 2 + bob - tilt.value.y * depth
                    rotationZ = lerp(start.rotation, end.rotation, part) + tilt.value.x * ROLL_DEGREES
                    rotationY = tilt.value.x * TURN_DEGREES
                    rotationX = tilt.value.y * TURN_DEGREES
                },
            ) {
                Image(orb, contentDescription = null, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

private fun textPart(
    pages: List<YearPage>,
    position: Float,
): Float {
    val at = position.coerceIn(0f, (pages.size - 1).toFloat())
    val from = floor(at).toInt()
    val to = (from + 1).coerceAtMost(pages.size - 1)
    return lerp(listWeight(pages[from]), listWeight(pages[to]), at - from)
}

private fun listWeight(page: YearPage): Float = if (page == YearPage.Minutes || page == YearPage.Genre) 0f else 1f

@Composable
private fun rememberDrift(reduceMotion: Boolean): State<Float> {
    if (reduceMotion) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "yearBubbles").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DRIFT_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "yearDrift",
    )
}

private val MinutesPoses =
    listOf(BubblePose(0.8f, 0.222f, 103f, 0f), BubblePose(0.153f, 0.682f, 81f, 90f), BubblePose(0.668f, 0.69f, 174f, 14f))
private val GenrePoses =
    listOf(BubblePose(0.15f, 0.55f, 72f, -40f), BubblePose(0.86f, 0.33f, 92f, 30f), BubblePose(0.5f, 0.71f, 220f, -12f))
private val ListPoses =
    listOf(BubblePose(0.93f, 0.2f, 96f, 60f), BubblePose(0.06f, 0.83f, 70f, 140f), BubblePose(0.95f, 0.86f, 120f, -30f))
private val SummaryPoses =
    listOf(BubblePose(0.06f, 0.19f, 84f, 110f), BubblePose(0.95f, 0.5f, 70f, 200f), BubblePose(0.08f, 0.86f, 130f, 20f))

private val Lilac = YearColors.Lilac
private val Peach = YearColors.Peach
private val Blush = YearColors.Blush
private val Aqua = YearColors.Aqua
private val Iris = YearColors.Iris
private val Dots =
    listOf(
        Dot(0.083f, 0.205f, 4.6f, Lilac, 10f),
        Dot(0.856f, 0.352f, 2.7f, Peach, 6f),
        Dot(0.136f, 0.590f, 4.8f, Aqua, 12f),
        Dot(0.884f, 0.590f, 5.7f, Blush, 14f),
        Dot(0.310f, 0.708f, 3.8f, Lilac, 9f),
        Dot(0.880f, 0.761f, 3.0f, Iris, 7f),
    )
private val DEPTH = listOf(18f, 12f, 28f)
private val BUBBLE = 174.dp
private val BOB = 6.dp
private val FULL_HEIGHT = 840.dp
private val DOT_DRIFT = 4.dp
private const val BUBBLES = 3
private const val MIN_FIT = 0.5f
private const val LIST_END = 0.65f
private const val BOB_PHASE = 2.1f
private const val ROLL_DEGREES = 5f
private const val TURN_DEGREES = 10f
private const val DRIFT_MILLIS = 9_000
private const val FULL_TURN = 2f * PI.toFloat()
