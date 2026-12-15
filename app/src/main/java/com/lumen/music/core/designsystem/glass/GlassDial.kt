package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun GlassDial(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = DEFAULT_STEPS,
    size: Dp = DIAL_SIZE,
    label: String? = null,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val currentOnChange by rememberUpdatedState(onValueChange)
    val angle = remember { Animatable(angleFor(value)) }
    var dragging by remember { mutableStateOf(false) }
    var lastStep by remember { mutableIntStateOf((value * steps).roundToInt()) }
    LaunchedEffect(value) {
        if (!dragging) angle.animateTo(angleFor(value), motion.bubble())
    }

    fun snapped(raw: Float): Float = (raw * steps).roundToInt().toFloat() / steps
    Box(
        modifier =
            modifier
                .size(size)
                .semantics {
                    if (label != null) contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f, steps - 1)
                    setProgress { target ->
                        currentOnChange(snapped(target.coerceIn(0f, 1f)))
                        true
                    }
                }.pointerInput(steps) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            val target = snapped(valueFor(angle.value))
                            currentOnChange(target)
                            scope.launch { angle.animateTo(angleFor(target), motion.bubble()) }
                        },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val vector = change.position - center
                        val degrees = Math.toDegrees(atan2(vector.y, vector.x).toDouble()).toFloat() + QUARTER_TURN
                        val normalized = if (degrees > HALF_TURN) degrees - FULL_TURN else degrees
                        val clamped = normalized.coerceIn(-MAX_ANGLE, MAX_ANGLE)
                        val next = valueFor(clamped)
                        val step = (next * steps).roundToInt()
                        if (step != lastStep) {
                            haptics.perform(LumenHaptic.SegmentTick)
                            lastStep = step
                        }
                        scope.launch { angle.snapTo(clamped) }
                        currentOnChange(next)
                        change.consume()
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = TRACK_WIDTH.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                colors.trackInactive,
                ARC_START,
                ARC_SWEEP,
                false,
                Offset(inset, inset),
                arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                colors.progressGradient,
                ARC_START,
                (angle.value + MAX_ANGLE),
                false,
                Offset(inset, inset),
                arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        GlassSurface(
            modifier = Modifier.size(size * KNOB_FRACTION),
            shape = LumenTheme.shapes.circle,
            tone = GlassTone.Regular,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                rotate(angle.value) {
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White, colors.accentGlow)),
                        radius = DOT_RADIUS.toPx(),
                        center = Offset(center.x, DOT_INSET.toPx()),
                    )
                }
            }
        }
    }
}

private fun angleFor(value: Float): Float = -MAX_ANGLE + value.coerceIn(0f, 1f) * MAX_ANGLE * 2f

private fun valueFor(angle: Float): Float = ((angle + MAX_ANGLE) / (MAX_ANGLE * 2f)).coerceIn(0f, 1f)

private const val DEFAULT_STEPS = 24
private const val MAX_ANGLE = 135f
private const val ARC_START = 135f
private const val ARC_SWEEP = 270f
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val KNOB_FRACTION = 0.7f
private val DIAL_SIZE = 120.dp
private val TRACK_WIDTH = 4.dp
private val DOT_RADIUS = 4.dp
private val DOT_INSET = 12.dp
