package com.lumen.music.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.formatDuration
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.playback.SleepOption
import com.lumen.music.playback.SleepTimerState

@Composable
fun SleepTimerSheet(
    state: SleepTimerState,
    onSelect: (SleepOption) -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val haptics = rememberHaptics()
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(SleepTimerTags.SHEET),
    ) {
        Text(
            stringResource(R.string.sleep_title),
            style = LumenTheme.typography.bigTitle.copy(fontSize = TITLE_SIZE.sp),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
        Spacer(Modifier.height(DIAL_TOP))
        SleepDial(state, Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(DIAL_BOTTOM))
        SleepOption.entries.forEach { option ->
            SleepOptionRow(
                label = optionLabel(option),
                selected = state.option == option,
                tag = SleepTimerTags.option(option),
                onClick = {
                    haptics.perform(LumenHaptic.SegmentTick)
                    onSelect(option)
                },
            )
        }
        Spacer(Modifier.height(BUTTON_TOP))
        BubbleButton(
            text = stringResource(R.string.sleep_turn_off),
            onClick = onTurnOff,
            tone = GlassTone.Thin,
            enabled = state.active,
            modifier = Modifier.fillMaxWidth().testTag(SleepTimerTags.TURN_OFF),
        )
    }
}

@Composable
fun optionLabel(option: SleepOption): String =
    when (option) {
        SleepOption.Hour -> stringResource(R.string.sleep_hour)
        SleepOption.EndOfTrack -> stringResource(R.string.sleep_end_of_track)
        else -> stringResource(R.string.sleep_minutes, option.minutes ?: 0)
    }

@Composable
private fun SleepDial(
    state: SleepTimerState,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val ring = remember { Animatable(state.fraction) }
    LaunchedEffect(state.option) {
        if (state.option == null) {
            ring.animateTo(0f, motion.settle())
        } else {
            ring.snapTo(0f)
            ring.animateTo(state.fraction, motion.bubble())
        }
    }
    LaunchedEffect(state.remainingMs) {
        if (state.option != null && !ring.isRunning) ring.animateTo(state.fraction, tween(DRAIN_MILLIS, easing = LinearEasing))
    }
    val value =
        when {
            state.option == SleepOption.EndOfTrack -> stringResource(R.string.sleep_end_of_track_value)
            state.active -> formatDuration(state.remainingMs + ROUND_UP_MS)
            else -> stringResource(R.string.sleep_off_value)
        }
    val caption =
        when {
            state.fading -> stringResource(R.string.sleep_fading)
            state.option == SleepOption.EndOfTrack -> stringResource(R.string.sleep_end_of_track_caption)
            state.active -> stringResource(R.string.sleep_remaining)
            else -> stringResource(R.string.sleep_off_caption)
        }
    GlassSurface(
        modifier = modifier.size(DIAL_SIZE.withText()).testTag(SleepTimerTags.DIAL),
        shape = LumenTheme.shapes.circle,
        tone = GlassTone.Regular,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(RING_INSET)) {
            val stroke = RING_WIDTH.toPx()
            val inset = stroke / 2f
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(colors.trackInactive, 0f, FULL_TURN, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            val sweep = FULL_TURN * ring.value
            if (sweep > 0f) {
                drawArc(
                    colors.active,
                    START_ANGLE,
                    sweep,
                    false,
                    Offset(inset, inset),
                    arc,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value,
                style = LumenTheme.typography.bigTitle.copy(fontSize = DIAL_VALUE.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            Text(caption, style = LumenTheme.typography.body.copy(fontSize = CAPTION_SIZE.sp), color = colors.textSecondary)
        }
    }
}

@Composable
private fun SleepOptionRow(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT.withText())
            .semantics { this.selected = selected }
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle, role = Role.RadioButton)
            .testTag(tag),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (selected) {
            GlassSurface(Modifier.matchParentSize(), shape = LumenTheme.shapes.pill, tone = GlassTone.Accent) {}
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = ROW_PADDING), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = LumenTheme.typography.rowTitle.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                color = if (selected) colors.onAccent else colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (selected) Icon(LumenIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(CHECK))
        }
    }
}

private const val TITLE_SIZE = 28
private const val DIAL_VALUE = 34
private const val CAPTION_SIZE = 14
private const val FULL_TURN = 360f
private const val START_ANGLE = -90f
private const val DRAIN_MILLIS = 1_000
private const val ROUND_UP_MS = 999L
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val TITLE_TOP = 6.dp
private val DIAL_TOP = 26.dp
private val DIAL_BOTTOM = 22.dp
private val DIAL_SIZE = 136.dp
private val RING_INSET = 6.dp
private val RING_WIDTH = 5.dp
private val ROW_HEIGHT = 50.dp
private val ROW_PADDING = 18.dp
private val CHECK = 22.dp
private val BUTTON_TOP = 18.dp
