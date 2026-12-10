package com.lumen.music.feature.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.LumenHaptic
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberHaptics
import com.lumen.music.core.motion.rubberBand
import com.lumen.music.core.motion.stretchScale
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun MiniPlayer(
    state: PlayerUiState,
    actions: PlayerActions,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    val motion = LumenTheme.motion
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val currentActions = rememberUpdatedState(actions)
    val currentExpand = rememberUpdatedState(onExpand)
    val flingVelocity = with(density) { MiniPlayerSwipeRules.FLING_VELOCITY_DP.dp.toPx() }
    val expandLabel = stringResource(R.string.cd_expand_player)
    val nextLabel = stringResource(R.string.cd_next)
    val previousLabel = stringResource(R.string.cd_previous)
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = SIDE_MARGIN)
            .height(dimens.miniPlayerHeight)
            .graphicsLayer {
                val widthPx = size.width
                val heightPx = size.height
                translationX = rubberBand(offsetX.value, widthPx)
                translationY = rubberBand(offsetY.value.coerceAtMost(0f), heightPx * 2f)
                val stretchX = stretchScale(offsetX.value, widthPx, HORIZONTAL_STRETCH)
                val stretchY = stretchScale(offsetY.value.coerceAtMost(0f), heightPx * 2f, VERTICAL_STRETCH)
                scaleX = stretchX
                scaleY = stretchY * (1f - (stretchX - 1f) / 2f)
                transformOrigin =
                    TransformOrigin(
                        pivotFractionX = if (offsetX.value < 0f) 1f else 0f,
                        pivotFractionY = 1f,
                    )
            }.pointerInput(Unit) {
                val tracker = VelocityTracker()
                var axis = DragAxis.Unknown
                detectDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        axis = DragAxis.Unknown
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f, motion.bubble()) }
                        scope.launch { offsetY.animateTo(0f, motion.bubble()) }
                    },
                    onDragEnd = {
                        val velocity = tracker.calculateVelocity()
                        val swipe =
                            MiniPlayerSwipeRules.resolve(
                                dx = offsetX.value,
                                dy = offsetY.value,
                                velocityX = velocity.x,
                                velocityY = velocity.y,
                                widthPx = size.width.toFloat(),
                                heightPx = size.height.toFloat(),
                                flingVelocityPx = flingVelocity,
                            )
                        when (swipe) {
                            MiniPlayerSwipe.Next -> currentActions.value.onNext()
                            MiniPlayerSwipe.Previous -> currentActions.value.onPrevious()
                            MiniPlayerSwipe.Expand -> currentExpand.value()
                            MiniPlayerSwipe.None -> Unit
                        }
                        if (swipe != MiniPlayerSwipe.None) haptics.perform(LumenHaptic.Confirm)
                        scope.launch { offsetX.animateTo(0f, motion.bubble()) }
                        scope.launch { offsetY.animateTo(0f, motion.bubble()) }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (axis == DragAxis.Unknown) {
                        axis = if (abs(dragAmount.x) >= abs(dragAmount.y)) DragAxis.Horizontal else DragAxis.Vertical
                    }
                    val lockedAxis = axis
                    scope.launch {
                        if (lockedAxis == DragAxis.Horizontal) {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                        } else {
                            offsetY.snapTo(offsetY.value + dragAmount.y)
                        }
                    }
                }
            }.semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(nextLabel) {
                            currentActions.value.onNext()
                            true
                        },
                        CustomAccessibilityAction(previousLabel) {
                            currentActions.value.onPrevious()
                            true
                        },
                    )
            }.testTag(LumenRootTags.MINI_PLAYER),
    ) {
        GlassSurface(
            modifier =
                Modifier
                    .matchParentSize()
                    .bubblyClickable(onClick = onExpand, depth = BubbleDepth.Subtle, onClickLabel = expandLabel),
            shape = LumenTheme.shapes.lg,
            tone = GlassTone.Regular,
        ) {
            Row(
                modifier = Modifier.fillMaxHeight().padding(start = ART_INSET, end = END_INSET),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    model = track.artwork.thumbnail,
                    contentDescription = null,
                    modifier = Modifier.size(ART_SIZE),
                    shape = LumenTheme.shapes.xs,
                    placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
                )
                Spacer(Modifier.width(TEXT_GAP))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = LumenTheme.typography.rowTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist.name,
                        style = LumenTheme.typography.body,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(PROGRESS_TOP))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(PROGRESS_HEIGHT)
                            .clip(RoundedCornerShape(PROGRESS_HEIGHT))
                            .background(colors.trackInactive),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .height(PROGRESS_HEIGHT)
                                .background(colors.progressGradient),
                        )
                    }
                }
                Spacer(Modifier.width(CONTROL_GAP))
                PlayBubble(isPlaying = state.isPlaying, onClick = actions.onTogglePlay, size = PLAY_SIZE)
                Box(
                    Modifier
                        .size(TOUCH_SIZE)
                        .bubblyClickable(onClick = actions.onNext, onClickLabel = nextLabel)
                        .testTag(LumenRootTags.MINI_PLAYER_NEXT),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        LumenIcons.SkipNext,
                        contentDescription = nextLabel,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(NEXT_ICON),
                    )
                }
            }
        }
    }
}

private enum class DragAxis {
    Unknown,
    Horizontal,
    Vertical,
}

val MiniPlayerSideMargin = 16.dp
private val SIDE_MARGIN = MiniPlayerSideMargin
private val ART_INSET = 8.dp
private val END_INSET = 4.dp
private val ART_SIZE = 48.dp
private val TEXT_GAP = 12.dp
private val CONTROL_GAP = 8.dp
private val PLAY_SIZE = 44.dp
private val TOUCH_SIZE = 44.dp
private val NEXT_ICON = 26.dp
private val PROGRESS_TOP = 5.dp
private val PROGRESS_HEIGHT = 3.dp
private const val HORIZONTAL_STRETCH = 0.05f
private const val VERTICAL_STRETCH = 0.06f
