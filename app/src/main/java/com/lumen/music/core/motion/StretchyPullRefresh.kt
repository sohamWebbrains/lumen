package com.lumen.music.core.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun StretchyPullRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { TRIGGER_DISTANCE.toPx() }
    val maxPull = threshold * MAX_PULL_FACTOR
    val hold = threshold * HOLD_FACTOR
    val haptics = rememberHaptics()
    val motion = LumenTheme.motion
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val refreshing by rememberUpdatedState(isRefreshing)
    var raw by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableFloatStateOf(0f) }
    val visual = { rubberBand(raw, maxPull) }
    val connection =
        remember(maxPull, threshold, motion) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput || available.y >= 0f || raw <= 0f) return Offset.Zero
                    val consumed = maxOf(available.y, -raw)
                    raw += consumed
                    return Offset(0f, consumed)
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                    raw += available.y
                    val crossed = visual() >= threshold
                    if (crossed && armed == 0f) {
                        armed = 1f
                        haptics.perform(LumenHaptic.Threshold)
                    } else if (!crossed) {
                        armed = 0f
                    }
                    return Offset(0f, available.y)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (raw <= 0f) return Velocity.Zero
                    val trigger = visual() >= threshold && !refreshing
                    if (trigger) currentOnRefresh()
                    armed = 0f
                    val target = if (trigger || refreshing) inverseRubberBand(hold, maxPull) else 0f
                    animate(raw, target, animationSpec = motion.stretch()) { value, _ -> raw = value }
                    return available
                }
            }
        }
    LaunchedEffect(isRefreshing) {
        val target = if (isRefreshing) inverseRubberBand(hold, maxPull) else 0f
        if (raw != target) animate(raw, target, animationSpec = motion.stretch()) { value, _ -> raw = value }
    }
    val colors = LumenTheme.colors
    val spin = rememberSpin(isRefreshing && !LumenTheme.reduceMotion)
    val refreshingLabel = stringResource(R.string.cd_refreshing)
    Box(modifier.nestedScroll(connection)) {
        Box(Modifier.graphicsLayer { translationY = visual() }) { content() }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(INDICATOR_AREA)
                .testTag(PULL_REFRESH_TAG)
                .semantics { if (isRefreshing) contentDescription = refreshingLabel },
        ) {
            val distance = visual()
            if (distance < ORB_RADIUS.toPx() * MIN_VISIBLE_FRACTION && !isRefreshing) return@Canvas
            drawTeardrop(
                distance = distance,
                progress = (distance / threshold).coerceIn(0f, 1f),
                refreshing = isRefreshing,
                rotation = spin.value,
                accent = colors.accent,
                accentEnd = colors.accentGradientEnd,
            )
        }
    }
}

@Composable
private fun rememberSpin(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "pullSpin")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = LinearEasing)),
        label = "pullSpinValue",
    )
}

private fun DrawScope.drawTeardrop(
    distance: Float,
    progress: Float,
    refreshing: Boolean,
    rotation: Float,
    accent: Color,
    accentEnd: Color,
) {
    val radius = ORB_RADIUS.toPx()
    val cx = size.width / 2f
    val cy = (distance - radius - ORB_GAP.toPx()).coerceAtLeast(radius + ORB_GAP.toPx())
    val neckLength = cy - radius
    if (!refreshing && neckLength > radius * NECK_START) {
        val neckWidth = radius * NECK_WIDTH * (1f - progress * NECK_THIN)
        val path =
            Path().apply {
                moveTo(cx - neckWidth, 0f)
                cubicTo(cx - neckWidth, neckLength * NECK_CURVE, cx - radius, cy - radius * NECK_CURVE, cx - radius, cy)
                arcTo(Rect(Offset(cx - radius, cy - radius), Size(radius * 2f, radius * 2f)), 180f, -180f, false)
                cubicTo(cx + radius, cy - radius * NECK_CURVE, cx + neckWidth, neckLength * NECK_CURVE, cx + neckWidth, 0f)
                close()
            }
        drawPath(path, Brush.verticalGradient(listOf(accent.copy(alpha = NECK_ALPHA), accentEnd.copy(alpha = ORB_ALPHA))))
    }
    val center = Offset(cx, cy)
    drawCircle(
        Brush.radialGradient(
            listOf(accent.copy(alpha = ORB_ALPHA), accentEnd.copy(alpha = ORB_ALPHA)),
            center = center - Offset(radius * HIGHLIGHT_SHIFT, radius * HIGHLIGHT_SHIFT),
            radius = radius * 2f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(Color.White.copy(alpha = BORDER_ALPHA), radius = radius, center = center, style = Stroke(1.dp.toPx()))
    drawCircle(
        Color.White.copy(alpha = SHINE_ALPHA),
        radius = radius * SHINE_SCALE,
        center = center - Offset(radius * HIGHLIGHT_SHIFT, radius * HIGHLIGHT_SHIFT),
    )
    val arcRadius = radius * ARC_SCALE
    val sweep = if (refreshing) SPINNER_SWEEP else MAX_SWEEP * progress
    rotate(if (refreshing) rotation else START_ANGLE, center) {
        drawArc(
            color = Color.White,
            startAngle = 0f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = center - Offset(arcRadius, arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(ARC_WIDTH.toPx(), cap = StrokeCap.Round),
        )
    }
}

const val PULL_REFRESH_TAG = "stretchy_pull_refresh"
private val TRIGGER_DISTANCE = 88.dp
private val INDICATOR_AREA = 160.dp
private val ORB_RADIUS = 16.dp
private val ORB_GAP = 8.dp
private val ARC_WIDTH = 2.5.dp
private const val MAX_PULL_FACTOR = 1.8f
private const val HOLD_FACTOR = 0.8f
private const val NECK_START = 0.4f
private const val NECK_WIDTH = 0.45f
private const val NECK_THIN = 0.6f
private const val NECK_CURVE = 0.55f
private const val NECK_ALPHA = 0.55f
private const val ORB_ALPHA = 0.9f
private const val BORDER_ALPHA = 0.35f
private const val SHINE_ALPHA = 0.45f
private const val SHINE_SCALE = 0.28f
private const val HIGHLIGHT_SHIFT = 0.35f
private const val ARC_SCALE = 0.5f
private const val SPINNER_SWEEP = 270f
private const val MAX_SWEEP = 300f
private const val START_ANGLE = -90f
private const val FULL_TURN = 360f
private const val SPIN_MILLIS = 900
private const val MIN_VISIBLE_FRACTION = 0.5f
