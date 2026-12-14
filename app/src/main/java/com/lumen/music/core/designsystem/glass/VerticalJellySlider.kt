package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.JellyThumb
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.jellyStretch
import com.lumen.music.core.motion.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun VerticalJellySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    var dragging by remember { mutableStateOf(false) }
    var heightPx by remember { mutableFloatStateOf(0f) }
    val gesture = remember { VerticalGesture() }
    val stretch = remember { Animatable(1f) }
    val thumbSize by animateDpAsState(if (dragging) THUMB_ACTIVE else THUMB_IDLE, motion.bubble(), label = "bandThumb")
    val shown by animateFloatAsState(fractionIn(value, valueRange), if (dragging) snap() else motion.bubble(), label = "bandValue")
    val padPx = with(density) { THUMB_ACTIVE.toPx() } / 2f

    fun change(next: Float) {
        if (next != currentValue) currentOnChange(next)
    }

    fun emitAt(y: Float) {
        val usable = (heightPx - padPx * 2f).coerceAtLeast(1f)
        val fraction = 1f - ((y - padPx) / usable).coerceIn(0f, 1f)
        val next = snapToStep(valueRange.start + (valueRange.endInclusive - valueRange.start) * fraction, valueRange, steps)
        if (gesture.ticker.advance(tickIndex(fractionIn(next, valueRange), steps))) haptics.perform(LumenHaptic.SegmentTick)
        change(next)
    }

    val dragState =
        rememberDraggableState { delta ->
            scope.launch { stretch.snapTo(jellyStretch(gesture.move(delta))) }
            emitAt(gesture.y)
        }
    Box(
        modifier =
            modifier
                .onSizeChanged { heightPx = it.height.toFloat() }
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                    setProgress { target ->
                        change(snapToStep(target, valueRange, steps))
                        true
                    }
                }.pointerInput(heightPx) {
                    detectTapGestures { position ->
                        gesture.ticker.reset()
                        emitAt(position.y)
                    }
                }.draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { start ->
                        dragging = true
                        gesture.start(start.y)
                        emitAt(start.y)
                    },
                    onDragStopped = {
                        dragging = false
                        scope.launch { stretch.animateTo(1f, motion.bubble()) }
                    },
                ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = TRACK.toPx()
            val left = (size.width - width) / 2f
            val usable = size.height - padPx * 2f
            val radius = CornerRadius(width / 2f)
            val filled = (usable * shown.coerceIn(0f, 1f)).coerceAtLeast(width)
            drawRoundRect(colors.trackInactive, Offset(left, padPx), Size(width, usable), radius)
            drawRoundRect(colors.progressStart, Offset(left, padPx + usable - filled), Size(width, filled), radius)
        }
        val box = THUMB_ACTIVE * 2
        val boxPx = with(density) { box.toPx() }
        JellyThumb(
            diameter = { thumbSize },
            stretch = { stretch.value },
            glow = colors.accentGlow,
            color = colors.thumb,
            modifier =
                Modifier
                    .size(box)
                    .offset {
                        val usable = heightPx - padPx * 2f
                        IntOffset(0, (padPx + usable * (1f - shown.coerceIn(0f, 1f)) - boxPx / 2f).roundToInt())
                    }.graphicsLayer { rotationZ = QUARTER_TURN },
        )
    }
}

private class VerticalGesture {
    val ticker = StepTicker()
    var y = 0f
        private set
    private var velocity = 0f
    private var lastNanos = 0L

    fun start(at: Float) {
        y = at
        velocity = 0f
        lastNanos = System.nanoTime()
        ticker.reset()
    }

    fun move(delta: Float): Float {
        val now = System.nanoTime()
        val elapsed = (now - lastNanos).coerceAtLeast(1L) / NANOS_PER_SECOND
        lastNanos = now
        y += delta
        velocity = velocity * SMOOTHING + (delta / elapsed) * (1f - SMOOTHING)
        return velocity
    }
}

private val TRACK = 6.dp
private val THUMB_IDLE = 11.dp
private val THUMB_ACTIVE = 16.dp
private const val QUARTER_TURN = 90f
private const val SMOOTHING = 0.6f
private const val NANOS_PER_SECOND = 1_000_000_000f
