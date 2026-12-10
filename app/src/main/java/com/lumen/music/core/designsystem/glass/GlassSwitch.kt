package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.rememberHaptics

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val position by animateFloatAsState(if (checked) 1f else 0f, motion.bubble(), label = "switchPosition")
    val fill by animateFloatAsState(if (checked) 1f else 0f, motion.settle(), label = "switchFill")
    val thumbWidth by animateDpAsState(if (pressed) THUMB_PRESSED else THUMB, motion.bubble(), label = "switchThumb")
    val fillBrush = accentFill(colors)
    Box(
        modifier =
            modifier
                .size(TRACK_WIDTH, TRACK_HEIGHT)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { value ->
                        haptics.perform(if (value) LumenHaptic.Confirm else LumenHaptic.Tick)
                        onCheckedChange(value)
                    },
                ),
    ) {
        GlassSurface(Modifier.matchParentSize(), shape = LumenTheme.shapes.pill, tone = GlassTone.Thin, shadow = false) {
            Box(
                Modifier
                    .fillMaxSize()
                    .alpha(fill)
                    .background(fillBrush),
            )
        }
        Canvas(Modifier.matchParentSize()) {
            val inset = THUMB_INSET.toPx()
            val thumbHeight = size.height - inset * 2f
            val width = thumbWidth.toPx()
            val travel = size.width - inset * 2f - width
            val left = inset + travel * position
            drawRoundRect(
                color = Color.Black.copy(alpha = SHADOW_ALPHA),
                topLeft = Offset(left, inset + SHADOW_OFFSET.toPx()),
                size = Size(width, thumbHeight),
                cornerRadius = CornerRadius(thumbHeight / 2f),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(left, inset),
                size = Size(width, thumbHeight),
                cornerRadius = CornerRadius(thumbHeight / 2f),
            )
        }
    }
}

private val TRACK_WIDTH = 52.dp
private val TRACK_HEIGHT = 32.dp
private val THUMB = 26.dp
private val THUMB_PRESSED = 32.dp
private val THUMB_INSET = 3.dp
private val SHADOW_OFFSET = 1.dp
private const val SHADOW_ALPHA = 0.18f
private const val DISABLED_ALPHA = 0.5f
