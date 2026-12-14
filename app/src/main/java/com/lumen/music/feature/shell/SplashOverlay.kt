package com.lumen.music.feature.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.DarkLumenColors
import com.lumen.music.core.designsystem.theme.LumenColors
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.SplashColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashOverlay(
    onBloomFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DarkLumenColors
    val motion = LumenTheme.motion
    val reduceMotion = LumenTheme.reduceMotion
    val finished = rememberUpdatedState(onBloomFinished)
    val orbScale = remember { Animatable(if (reduceMotion) 1f else ORB_START_SCALE) }
    val bloom = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        launch { orbScale.animateTo(1f, motion.bubble()) }
        launch { bloom.animateTo(1f, tween(BLOOM_MILLIS, easing = FastOutSlowInEasing)) }
        delay(BLOOM_MILLIS.toLong())
        finished.value()
    }
    val breathe = rememberBreathe(!reduceMotion)
    val drift = rememberDrift(!reduceMotion)
    val appName = stringResource(R.string.app_name)
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SplashTop, colors.bgDeep, SplashBottom)))
            .drawBehind { drawSplashBackdrop(colors, bloom.value, drift.value) }
            .semantics { contentDescription = appName }
            .testTag(LumenRootTags.SPLASH),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.offset(y = -COLUMN_LIFT),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(ORB_SIZE), contentAlignment = Alignment.Center) {
                Canvas(Modifier.requiredSize(ORB_SIZE * GLOW_SCALE)) {
                    val radius = size.minDimension / 2f
                    drawCircle(
                        Brush.radialGradient(
                            listOf(colors.accent.copy(alpha = breathe.value * bloom.value), Color.Transparent),
                            radius = radius,
                        ),
                        radius = radius,
                    )
                    drawCircle(
                        Brush.radialGradient(
                            listOf(colors.accentGlow.copy(alpha = FLARE_ALPHA * bloom.value), Color.Transparent),
                            center = Offset(center.x, center.y + radius * FLARE_DROP),
                            radius = radius * FLARE_RADIUS,
                        ),
                        radius = radius * FLARE_RADIUS,
                        center = Offset(center.x, center.y + radius * FLARE_DROP),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.lumen_orb),
                    contentDescription = null,
                    modifier =
                        Modifier
                            .size(ORB_SIZE)
                            .graphicsLayer {
                                scaleX = orbScale.value
                                scaleY = orbScale.value
                            },
                )
            }
            Spacer(Modifier.height(WORDMARK_GAP))
            Image(
                painter = painterResource(R.drawable.lumen_wordmark_white),
                contentDescription = null,
                modifier =
                    Modifier
                        .width(WORDMARK_WIDTH)
                        .aspectRatio(WORDMARK_ASPECT)
                        .graphicsLayer { alpha = (bloom.value * WORDMARK_FADE).coerceIn(0f, 1f) }
                        .testTag(LumenRootTags.TITLE),
            )
        }
    }
}

private fun DrawScope.drawSplashBackdrop(
    colors: LumenColors,
    bloom: Float,
    drift: Float,
) {
    val meshRadius = size.width * MESH_RADIUS * (MESH_START + (1f - MESH_START) * bloom)
    val meshCenter = Offset(size.width / 2f, size.height * MESH_Y)
    drawCircle(
        Brush.radialGradient(
            listOf(MeshViolet.copy(alpha = MESH_ALPHA * bloom), Color.Transparent),
            center = meshCenter,
            radius = meshRadius,
        ),
        radius = meshRadius,
        center = meshCenter,
    )
    SplashBubbles.forEach { bubble ->
        val angle = 2f * PI.toFloat() * (drift + bubble.phase)
        val center =
            Offset(
                size.width * bubble.x + size.width * BUBBLE_DRIFT * sin(angle),
                size.height * bubble.y + size.width * BUBBLE_DRIFT * cos(angle),
            )
        drawGlassBubble(colors, center, size.width * bubble.radius, bloom)
    }
}

private fun DrawScope.drawGlassBubble(
    colors: LumenColors,
    center: Offset,
    radius: Float,
    alpha: Float,
) {
    drawCircle(
        Brush.radialGradient(
            0f to Color.Transparent,
            BUBBLE_BODY_STOP to MeshViolet.copy(alpha = BUBBLE_BODY_ALPHA * alpha),
            1f to colors.accentGradientStart.copy(alpha = BUBBLE_EDGE_ALPHA * alpha),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        Brush.sweepGradient(
            listOf(
                colors.accentGradientStart.copy(alpha = BUBBLE_RIM_ALPHA * alpha),
                Peach.copy(alpha = BUBBLE_RIM_ALPHA * alpha),
                colors.accentGlow.copy(alpha = BUBBLE_RIM_ALPHA * alpha),
                colors.accentGradientStart.copy(alpha = BUBBLE_RIM_ALPHA * alpha),
            ),
            center = center,
        ),
        radius = radius,
        center = center,
        style = Stroke(radius * BUBBLE_RIM),
    )
}

@Composable
private fun rememberBreathe(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(GLOW_HIGH) }
    val transition = rememberInfiniteTransition(label = "splashBreathe")
    return transition.animateFloat(
        initialValue = GLOW_LOW,
        targetValue = GLOW_HIGH,
        animationSpec = infiniteRepeatable(tween(BREATHE_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splashBreatheAlpha",
    )
}

@Composable
private fun rememberDrift(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "splashDrift")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DRIFT_MILLIS, easing = LinearEasing)),
        label = "splashDriftTime",
    )
}

private class SplashBubble(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
)

private val SplashBubbles =
    listOf(
        SplashBubble(0.02f, 0.18f, 0.16f, 0.0f),
        SplashBubble(0.97f, 0.28f, 0.065f, 0.4f),
        SplashBubble(0.98f, 0.90f, 0.28f, 0.7f),
    )

const val BLOOM_MILLIS = 900
private val SplashTop = SplashColors.Top
private val SplashBottom = SplashColors.Bottom
private val MeshViolet = SplashColors.Mesh
private val Peach = SplashColors.Peach
private val ORB_SIZE = 320.dp
private val WORDMARK_GAP = 30.dp
private val WORDMARK_WIDTH = 184.dp
private const val WORDMARK_ASPECT = 302f / 87f
private val COLUMN_LIFT = 30.dp
private const val ORB_START_SCALE = 0.8f
private const val GLOW_SCALE = 1.6f
private const val GLOW_LOW = 0.22f
private const val GLOW_HIGH = 0.40f
private const val BREATHE_MILLIS = 1_600
private const val DRIFT_MILLIS = 30_000
private const val FLARE_ALPHA = 0.22f
private const val FLARE_DROP = 0.38f
private const val FLARE_RADIUS = 0.45f
private const val WORDMARK_FADE = 1.6f
private const val MESH_RADIUS = 1.1f
private const val MESH_START = 0.55f
private const val MESH_Y = 0.48f
private const val MESH_ALPHA = 0.55f
private const val BUBBLE_DRIFT = 0.025f
private const val BUBBLE_BODY_STOP = 0.72f
private const val BUBBLE_BODY_ALPHA = 0.10f
private const val BUBBLE_EDGE_ALPHA = 0.30f
private const val BUBBLE_RIM_ALPHA = 0.45f
private const val BUBBLE_RIM = 0.035f
