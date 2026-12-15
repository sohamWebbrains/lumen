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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    label: String? = null,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val position by animateFloatAsState(if (checked) 1f else 0f, motion.bubble(), label = "switchPosition")
    val fill by animateFloatAsState(if (checked) 1f else 0f, motion.settle(), label = "switchFill")
    val thumbWidth by animateDpAsState(if (pressed) THUMB_PRESSED else THUMB, motion.bubble(), label = "switchThumb")
    val fillBrush =
        if (colors.isDark) accentFill(colors) else Brush.linearGradient(listOf(colors.accentGradientStart, colors.accentGradientEnd))
    val thumbColor = if (colors.isDark) Color.White else lerp(colors.textTertiary, Color.White, fill.coerceIn(0f, 1f))
    val restingOutline = colors.outline
    Box(
        modifier =
            modifier
                .size(TRACK_WIDTH, TRACK_HEIGHT)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .semantics { if (label != null) contentDescription = label }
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
            val stroke = OUTLINE.toPx()
            drawRoundRect(
                color = restingOutline.copy(alpha = restingOutline.alpha * (1f - fill.coerceIn(0f, 1f))),
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius((size.height - stroke) / 2f),
                style = Stroke(stroke),
            )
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
                color = thumbColor,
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
private val OUTLINE = 1.dp
private val SHADOW_OFFSET = 1.dp
private const val SHADOW_ALPHA = 0.18f
private const val DISABLED_ALPHA = 0.5f
