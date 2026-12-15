package com.lumen.music.core.designsystem.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlinx.coroutines.launch

@Composable
fun GlassDialog(
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    dismissRequested: Boolean = false,
    isTopmost: Boolean = true,
    content: @Composable ColumnScope.(OverlayScope) -> Unit,
) {
    val motion = LumenTheme.motion
    val scope = rememberCoroutineScope()
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    val progress = remember { Animatable(0f) }
    val scale = remember { Animatable(START_SCALE) }
    var dismissing by remember { mutableStateOf(false) }

    fun dismiss() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            launch { scale.animateTo(START_SCALE, tween(EXIT_MILLIS)) }
            progress.animateTo(0f, tween(EXIT_MILLIS))
            currentOnDismissed()
        }
    }
    val overlayScope =
        remember {
            object : OverlayScope {
                override fun dismiss() = dismiss()
            }
        }
    LaunchedEffect(Unit) {
        launch { progress.animateTo(1f, tween(ENTER_MILLIS)) }
        scale.animateTo(1f, motion.bubble())
    }
    LaunchedEffect(dismissRequested) { if (dismissRequested) dismiss() }
    BackHandler(enabled = isTopmost && !dismissing) { dismiss() }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassScrim(progress = { progress.value }, onDismiss = { dismiss() })
        GlassSurface(
            modifier =
                Modifier
                    .fillMaxWidth(WIDTH_FRACTION)
                    .widthIn(max = MAX_WIDTH)
                    .graphicsLayer {
                        alpha = progress.value
                        scaleX = scale.value
                        scaleY = scale.value
                    }.testTag(DIALOG_TAG),
            shape = LumenTheme.shapes.xl,
            tone = GlassTone.Thick,
        ) {
            Column(Modifier.scrollWhenTooTall().padding(DIALOG_PADDING)) { content(overlayScope) }
        }
    }
}

const val DIALOG_TAG = "glass_dialog"
private const val START_SCALE = 0.9f
private const val ENTER_MILLIS = 180
private const val EXIT_MILLIS = 150
private const val WIDTH_FRACTION = 0.86f
private val MAX_WIDTH = 360.dp
private val DIALOG_PADDING = 20.dp
