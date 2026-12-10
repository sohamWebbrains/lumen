package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

@Composable
fun GlassScrim(
    progress: () -> Float,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val glass = LumenTheme.glass
    val hazeState = LocalHazeState.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dismissLabel = stringResource(R.string.cd_dismiss)
    val style =
        remember(colors, glass) {
            HazeBlurStyle {
                blurEnabled(glass.blurEnabled)
                blurRadius(SCRIM_BLUR)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(colors.scrim)))
                fallbackColorEffect(HazeColorEffect.tint(colors.scrim))
            }
        }
    val backdrop =
        if (hazeState != null) {
            Modifier.hazeBlur(HazeInput.Sources(hazeState), style)
        } else {
            Modifier.background(colors.scrim)
        }
    Box(
        modifier
            .fillMaxSize()
            .testTag(SCRIM_TAG)
            .graphicsLayer { alpha = progress() }
            .then(backdrop)
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .semantics(mergeDescendants = false) {
                onClick(label = dismissLabel) {
                    currentOnDismiss()
                    true
                }
            },
    )
}

const val SCRIM_TAG = "glass_scrim"
private val SCRIM_BLUR = 14.dp
