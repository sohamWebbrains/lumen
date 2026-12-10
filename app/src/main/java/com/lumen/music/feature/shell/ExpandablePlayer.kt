package com.lumen.music.feature.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.SeekBar
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.rubberBand
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.launch

@Composable
fun ExpandablePlayer(
    expanded: Boolean,
    state: PlayerUiState,
    actions: PlayerActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = expanded && state.current != null
    BackHandler(enabled = visible, onBack = onCollapse)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(LumenTheme.motion.morph()) { it } + fadeIn(),
        exit = slideOutVertically(LumenTheme.motion.settle()) { it } + fadeOut(),
    ) {
        ExpandedPlayerContent(state, actions, onCollapse)
    }
}

@Composable
private fun ExpandedPlayerContent(
    state: PlayerUiState,
    actions: PlayerActions,
    onCollapse: () -> Unit,
) {
    val track = state.current ?: return
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val collapse = rememberUpdatedState(onCollapse)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = drag.value.coerceAtLeast(0f) + rubberBand(drag.value.coerceAtMost(0f), size.height)
                val squash = (drag.value.coerceAtLeast(0f) / size.height).coerceIn(0f, 1f)
                scaleX = 1f - squash * SQUASH
                transformOrigin = TransformOrigin(CENTER_PIVOT, 0f)
            }.pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag.value > size.height * DISMISS_FRACTION) {
                            collapse.value()
                        } else {
                            scope.launch { drag.animateTo(0f, motion.bubble()) }
                        }
                    },
                    onDragCancel = { scope.launch { drag.animateTo(0f, motion.bubble()) } },
                ) { change, amount ->
                    change.consume()
                    scope.launch { drag.snapTo(drag.value + amount) }
                }
            }.testTag(LumenRootTags.EXPANDED_PLAYER),
    ) {
        GlassSurface(Modifier.matchParentSize(), shape = RoundedCornerShape(0.dp), tone = GlassTone.Thick, shadow = false, border = false)
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = LumenTheme.dimens.screenPadding, vertical = TOP_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(LumenIcons.ExpandMore, stringResource(R.string.cd_collapse_player), onCollapse)
                EyebrowText(
                    text = state.contextLabel ?: track.artist.name,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
            }
            Spacer(Modifier.height(ART_GAP))
            ArtworkImage(
                model = track.artwork.best,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = LumenTheme.shapes.xl,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.height(ART_GAP))
            Text(
                track.title,
                style = LumenTheme.typography.bigTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(track.artist.name, style = LumenTheme.typography.lead, color = colors.textSecondary, maxLines = 1)
            Spacer(Modifier.height(SEEK_GAP))
            SeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeek = actions.onSeek,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(SEEK_GAP))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(LumenIcons.SkipPrevious, stringResource(R.string.cd_previous), actions.onPrevious, size = CONTROL_SIZE)
                PlayBubble(isPlaying = state.isPlaying, onClick = actions.onTogglePlay, size = LumenTheme.dimens.playBubbleLarge)
                GlassIconButton(LumenIcons.SkipNext, stringResource(R.string.cd_next), actions.onNext, size = CONTROL_SIZE)
            }
        }
    }
}

private val TOP_GAP = 12.dp
private val ART_GAP = 28.dp
private val SEEK_GAP = 24.dp
private val CONTROL_SIZE = 56.dp
private const val DISMISS_FRACTION = 0.22f
private const val SQUASH = 0.03f
private const val CENTER_PIVOT = 0.5f
