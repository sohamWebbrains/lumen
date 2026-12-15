package com.lumen.music.core.designsystem.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LumenSprings
import com.lumen.music.core.motion.rubberBand
import com.lumen.music.core.motion.stretchScale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun GlassSheet(
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    dismissRequested: Boolean = false,
    isTopmost: Boolean = true,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.(OverlayScope) -> Unit,
) {
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    val motion = LumenTheme.motion
    val reduceMotion = LumenTheme.reduceMotion
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    val offset = remember { Animatable(0f) }
    var sheetHeight by remember { mutableFloatStateOf(0f) }
    var opened by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val maxHeight =
        with(density) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        } * MAX_HEIGHT_FRACTION

    fun dismiss(velocity: Float = 0f) {
        if (dismissing) return
        dismissing = true
        scope.launch {
            offset.animateTo(sheetHeight.coerceAtLeast(1f), spring(stiffness = DISMISS_STIFFNESS), initialVelocity = velocity)
            currentOnDismissed()
        }
    }
    val overlayScope =
        remember {
            object : OverlayScope {
                override fun dismiss() = dismiss(0f)
            }
        }

    LaunchedEffect(Unit) { focusManager.clearFocus() }
    LaunchedEffect(Unit) {
        val measured = snapshotFlow { sheetHeight }.first { it > 0f }
        offset.snapTo(measured)
        opened = true
        offset.animateTo(0f, if (reduceMotion) LumenSprings.snappy() else spring(OPEN_DAMPING, OPEN_STIFFNESS))
    }
    LaunchedEffect(dismissRequested) { if (dismissRequested) dismiss() }
    BackHandler(enabled = isTopmost && !dismissing) { dismiss() }

    val progress = {
        if (sheetHeight <= 0f || !opened) 0f else (1f - offset.value.coerceAtLeast(0f) / sheetHeight).coerceIn(0f, 1f)
    }
    val dragState =
        rememberDraggableState { delta ->
            if (dismissing) return@rememberDraggableState
            scope.launch { offset.snapTo(offset.value + delta) }
        }
    Box(modifier.fillMaxSize()) {
        GlassScrim(progress = progress, onDismiss = { dismiss() })
        GlassSurface(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .onSizeChanged { sheetHeight = it.height.toFloat() }
                    .graphicsLayer {
                        val value = offset.value
                        translationY = if (opened) value.coerceAtLeast(0f) else size.height * OFFSCREEN
                        val stretch =
                            if (value < 0f) {
                                stretchScale(rubberBand(-value, size.height), size.height * STRETCH_RANGE, MAX_STRETCH)
                            } else {
                                1f
                            }
                        scaleY = stretch
                        transformOrigin = BottomCenterOrigin
                    }.draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        enabled = !dismissing,
                        onDragStopped = { velocity ->
                            val shouldDismiss = offset.value > sheetHeight * DISMISS_FRACTION || velocity > DISMISS_VELOCITY
                            if (shouldDismiss) {
                                dismiss(velocity)
                            } else {
                                offset.animateTo(0f, motion.bubble(), initialVelocity = velocity)
                            }
                        },
                    ).testTag(SHEET_TAG),
            shape = LumenTheme.shapes.sheet,
            tone = GlassTone.Thick,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = SHEET_BOTTOM_PADDING),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = HANDLE_TOP, bottom = HANDLE_BOTTOM), contentAlignment = Alignment.Center) {
                    Spacer(
                        Modifier
                            .size(dimens.sheetHandleWidth, dimens.sheetHandleHeight)
                            .background(colors.textTertiary, LumenTheme.shapes.pill),
                    )
                }
                SheetBody(scrollable) { content(overlayScope) }
            }
        }
    }
}

@Composable
private fun ColumnScope.SheetBody(
    scrollable: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (scrollable) {
        Column(Modifier.weight(1f, fill = false).scrollWhenTooTall(), content = content)
    } else {
        content()
    }
}

const val SHEET_TAG = "glass_sheet"
private val BottomCenterOrigin = TransformOrigin(0.5f, 1f)
private const val MAX_HEIGHT_FRACTION = 0.9f
private const val OPEN_DAMPING = 0.72f
private const val OPEN_STIFFNESS = 320f
private const val DISMISS_STIFFNESS = 500f
private const val DISMISS_FRACTION = 0.25f
private const val DISMISS_VELOCITY = 1500f
private const val STRETCH_RANGE = 0.25f
private const val MAX_STRETCH = 0.04f
private const val OFFSCREEN = 2f
private val SHEET_BOTTOM_PADDING = 16.dp
private val HANDLE_TOP = 10.dp
private val HANDLE_BOTTOM = 12.dp
