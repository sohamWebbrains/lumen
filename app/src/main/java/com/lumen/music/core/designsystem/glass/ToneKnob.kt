package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics
import kotlin.math.atan2

@Composable
fun ToneKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
    size: Dp = KNOB_SIZE,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    var dragging by remember { mutableStateOf(false) }
    val sweep by animateFloatAsState(fractionIn(value, valueRange) * FULL_TURN, motion.bubble(), label = "knobSweep")
    val scale by animateFloatAsState(if (dragging) PRESSED_SCALE else 1f, motion.bubble(), label = "knobScale")

    fun change(raw: Float) {
        val next = snapToStep(raw, valueRange, steps)
        if (next == currentValue) return
        haptics.perform(LumenHaptic.SegmentTick)
        currentOnChange(next)
    }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.semantics {
                contentDescription = label
                stateDescription = valueText
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                setProgress { target ->
                    change(target)
                    true
                }
            }.pointerInput(valueRange, steps) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val perDegree = (valueRange.endInclusive - valueRange.start) / FULL_TURN
                var raw = 0f
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        raw = currentValue
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { pointer, _ ->
                    val turned = turnBetween(pointer.previousPosition - center, pointer.position - center)
                    raw = (raw + turned * perDegree).coerceIn(valueRange.start, valueRange.endInclusive)
                    change(raw)
                    pointer.consume()
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = RING_WIDTH.toPx()
            val arc = Size(this.size.width - width, this.size.height - width)
            val corner = Offset(width / 2f, width / 2f)
            val shown = sweep.coerceIn(0f, FULL_TURN)
            drawArc(colors.trackInactive, TOP, FULL_TURN, false, corner, arc, style = Stroke(width))
            if (shown > 0f) drawArc(colors.active, TOP, shown, false, corner, arc, style = Stroke(width, cap = StrokeCap.Round))
            rotate(shown) {
                drawLine(
                    colors.textPrimary,
                    Offset(center.x, center.y - NEEDLE_INNER.toPx()),
                    Offset(center.x, center.y - this.size.height * NEEDLE_OUTER),
                    NEEDLE_WIDTH.toPx(),
                    StrokeCap.Round,
                )
            }
        }
    }
}

internal fun turnBetween(
    from: Offset,
    to: Offset,
): Float {
    val start = Math.toDegrees(atan2(from.y, from.x).toDouble()).toFloat()
    val end = Math.toDegrees(atan2(to.y, to.x).toDouble()).toFloat()
    val turned = end - start
    return when {
        turned > HALF_TURN -> turned - FULL_TURN
        turned < -HALF_TURN -> turned + FULL_TURN
        else -> turned
    }
}

private const val TOP = -90f
private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val PRESSED_SCALE = 1.05f
private const val NEEDLE_OUTER = 0.34f
private val NEEDLE_INNER = 2.dp
private val NEEDLE_WIDTH = 1.5.dp
private val RING_WIDTH = 3.dp
private val KNOB_SIZE = 70.dp
