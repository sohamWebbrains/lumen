package com.lumen.music.core.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlinx.coroutines.launch

@Stable
class ChipPopState internal constructor(
    selected: Boolean,
) {
    internal val revealAnimatable = Animatable(if (selected) 1f else 0f)
    internal val scaleAnimatable = Animatable(1f)
    var origin: Offset? by mutableStateOf(null)
        internal set

    val reveal: Float get() = revealAnimatable.value
    val scale: Float get() = scaleAnimatable.value
}

@Composable
fun rememberChipPop(
    selected: Boolean,
    interactionSource: InteractionSource,
): ChipPopState {
    val motion = LumenTheme.motion
    val state = remember { ChipPopState(selected) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) state.origin = interaction.pressPosition
        }
    }
    LaunchedEffect(selected) {
        val target = if (selected) 1f else 0f
        if (state.revealAnimatable.value == target) return@LaunchedEffect
        launch { state.revealAnimatable.animateTo(target, motion.settle()) }
        if (!motion.reduceMotion) {
            launch {
                state.scaleAnimatable.animateTo(POP_SCALE, LumenSprings.snappy())
                state.scaleAnimatable.animateTo(1f, motion.bubble())
            }
        }
    }
    return state
}

private const val POP_SCALE = 1.10f
