package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.JellyThumb
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.jellyStretch
import com.lumen.music.core.motion.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun JellySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    val motion = LumenTheme.motion
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    var dragging by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val ticker = remember { StepTicker() }
    var lastDeltaNanos by remember { mutableLongStateOf(0L) }
    var velocity by remember { mutableFloatStateOf(0f) }
    val stretch = remember { Animatable(1f) }
    val trackHeight by animateDpAsState(if (dragging) dimens.progressActive else dimens.progressIdle, motion.bubble(), label = "track")
    val thumbSize by animateDpAsState(if (dragging) dimens.thumbActive else dimens.thumbIdle, motion.bubble(), label = "thumb")
    val padPx = with(density) { dimens.thumbActive.toPx() } / 2f
    val span = valueRange.endInclusive - valueRange.start

    fun snap(raw: Float): Float = snapToStep(raw, valueRange, steps)

    fun fractionOf(raw: Float): Float = fractionIn(raw, valueRange)

    fun emitAt(x: Float) {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val fraction = ((x - padPx) / usable).coerceIn(0f, 1f)
        val next = snap(valueRange.start + span * fraction)
        val tick = tickIndex(fractionOf(next), steps)
        if (ticker.advance(tick)) haptics.perform(LumenHaptic.SegmentTick)
        if (next != currentValue) currentOnChange(next)
    }

    val dragState =
        rememberDraggableState { delta ->
            dragX += delta
            val now = System.nanoTime()
            val elapsed = (now - lastDeltaNanos).coerceAtLeast(1L) / NANOS_PER_SECOND
            lastDeltaNanos = now
            velocity = velocity * SMOOTHING + (delta / elapsed) * (1f - SMOOTHING)
            scope.launch { stretch.snapTo(jellyStretch(velocity)) }
            emitAt(dragX)
        }
    val fraction = fractionOf(value)
    Box(
        modifier =
            Modifier
                .height(SLIDER_HEIGHT)
                .requiredHeight(TOUCH_HEIGHT)
                .then(modifier)
                .fillMaxWidth()
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .onSizeChanged { widthPx = it.width.toFloat() }
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                    if (enabled) {
                        setProgress { target ->
                            val next = snap(target)
                            if (next != currentValue) currentOnChange(next)
                            currentOnFinished?.invoke()
                            true
                        }
                    }
                }.pointerInput(enabled, widthPx) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { position ->
                        ticker.reset()
                        emitAt(position.x)
                        currentOnFinished?.invoke()
                    }
                }.draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    startDragImmediately = false,
                    onDragStarted = { start ->
                        dragging = true
                        dragX = start.x
                        lastDeltaNanos = System.nanoTime()
                        velocity = 0f
                        ticker.reset()
                        emitAt(dragX)
                    },
                    onDragStopped = {
                        dragging = false
                        velocity = 0f
                        scope.launch { stretch.animateTo(1f, motion.bubble()) }
                        currentOnFinished?.invoke()
                    },
                ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val height = trackHeight.toPx()
            val top = (size.height - height) / 2f
            val usable = size.width - padPx * 2f
            val radius = CornerRadius(height / 2f)
            drawRoundRect(colors.trackInactive, Offset(padPx, top), Size(usable, height), radius)
            val activeWidth = (usable * fraction).coerceAtLeast(height)
            drawRoundRect(colors.progressGradient, Offset(padPx, top), Size(activeWidth, height), radius)
        }
        val thumbBox = dimens.thumbActive * 2
        val thumbBoxPx = with(density) { thumbBox.toPx() }
        JellyThumb(
            diameter = { thumbSize },
            stretch = { stretch.value },
            glow = colors.accentGlow,
            color = colors.thumb,
            modifier =
                Modifier
                    .size(thumbBox)
                    .offset {
                        val usable = widthPx - padPx * 2f
                        IntOffset((padPx + usable * fraction - thumbBoxPx / 2f).roundToInt(), 0)
                    },
        )
    }
}

@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(1L)
    val shown = dragValue ?: (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val colors = LumenTheme.colors
    val label = stringResource(R.string.cd_seek_bar)
    val spoken = stringResource(R.string.cd_seek_position, formatDuration((shown * duration).toLong()), formatDuration(durationMs))
    Column(modifier.fillMaxWidth()) {
        JellySlider(
            modifier =
                Modifier.semantics {
                    contentDescription = label
                    stateDescription = spoken
                },
            value = shown,
            onValueChange = { dragValue = it },
            onValueChangeFinished = {
                dragValue?.let { onSeek((it * duration).toLong()) }
                dragValue = null
            },
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                formatDuration((shown * duration).toLong()),
                style = LumenTheme.typography.captionSmall,
                color = colors.textTertiary,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Spacer(Modifier.weight(1f))
            Text(
                formatDuration(durationMs),
                style = LumenTheme.typography.captionSmall,
                color = colors.textTertiary,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

fun snapToStep(
    raw: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
): Float {
    val clamped = raw.coerceIn(range.start, range.endInclusive)
    val span = range.endInclusive - range.start
    if (steps <= 0 || span == 0f) return clamped
    val index = ((clamped - range.start) / span * (steps + 1)).roundToInt()
    return range.start + span * index / (steps + 1)
}

fun fractionIn(
    raw: Float,
    range: ClosedFloatingPointRange<Float>,
): Float {
    val span = range.endInclusive - range.start
    return if (span == 0f) 0f else ((raw - range.start) / span).coerceIn(0f, 1f)
}

fun tickIndex(
    fraction: Float,
    steps: Int,
): Int = if (steps > 0) (fraction * (steps + 1)).roundToInt() else (fraction * CONTINUOUS_TICKS).toInt()

class StepTicker {
    private var last = NO_TICK

    fun advance(tick: Int): Boolean {
        val crossed = last != NO_TICK && tick != last
        last = tick
        return crossed
    }

    fun reset() {
        last = NO_TICK
    }

    private companion object {
        const val NO_TICK = -1
    }
}

fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / MILLIS_PER_SECOND).coerceAtLeast(0L)
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private val SLIDER_HEIGHT = 36.dp
private val TOUCH_HEIGHT = 48.dp
private const val DISABLED_ALPHA = 0.5f
private const val CONTINUOUS_TICKS = 10
private const val SMOOTHING = 0.6f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val MILLIS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
