package com.lumen.music.core.motion

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlin.math.abs

@Composable
fun SwipeToRemove(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    springsBack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val motion = LumenTheme.motion
    val haptics = rememberHaptics()
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(0) }
    val remove by rememberUpdatedState(onRemove)
    val flingPx = with(LocalDensity.current) { FLING_VELOCITY.toPx() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    val drag =
        rememberDraggableState { delta ->
            offset = ((offset + delta) * direction).coerceAtLeast(0f) * direction
        }
    Box(
        modifier
            .onSizeChanged { width = it.width }
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(label) {
                            remove()
                            true
                        },
                    )
            }.draggable(
                state = drag,
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val travelled = abs(offset)
                    val away = velocity * direction
                    val passed = travelled > width * THRESHOLD || (travelled > width * FLING_MIN && away > flingPx)
                    if (passed) haptics.perform(LumenHaptic.Confirm)
                    if (passed && springsBack) remove()
                    if (passed && !springsBack) {
                        animate(offset, width * direction, animationSpec = motion.settle()) { value, _ -> offset = value }
                        remove()
                    } else {
                        animate(offset, 0f, animationSpec = motion.bubble()) { value, _ -> offset = value }
                    }
                },
            ),
    ) {
        Icon(
            LumenIcons.Delete,
            contentDescription = null,
            tint = LumenTheme.colors.danger,
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = ICON_END)
                    .size(ICON)
                    .graphicsLayer { alpha = if (width == 0) 0f else (abs(offset) / (width * THRESHOLD)).coerceIn(0f, 1f) },
        )
        Box(Modifier.graphicsLayer { translationX = offset }) { content() }
    }
}

private const val THRESHOLD = 0.4f
private const val FLING_MIN = 0.12f
private val FLING_VELOCITY = 900.dp
private val ICON = 24.dp
private val ICON_END = 36.dp
