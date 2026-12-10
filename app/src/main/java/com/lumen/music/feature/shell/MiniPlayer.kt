package com.lumen.music.feature.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.playback.PlayerUiState

@Composable
fun MiniPlayerRow(
    state: PlayerUiState,
    actions: PlayerActions,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    artworkVisible: Boolean = true,
) {
    val track = state.current ?: return
    val colors = LumenTheme.colors
    val expandLabel = stringResource(R.string.cd_expand_player)
    val nextLabel = stringResource(R.string.cd_next)
    val previousLabel = stringResource(R.string.cd_previous)
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    Box(
        modifier
            .fillMaxSize()
            .bubblyClickable(onClick = onExpand, depth = BubbleDepth.Subtle, onClickLabel = expandLabel)
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(nextLabel) {
                            actions.onNext()
                            true
                        },
                        CustomAccessibilityAction(previousLabel) {
                            actions.onPrevious()
                            true
                        },
                    )
            }.testTag(LumenRootTags.MINI_PLAYER),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = MiniArtInset, end = END_INSET),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                model = track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(MiniArtSize).alpha(if (artworkVisible) 1f else 0f),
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

val MiniPlayerSideMargin = 16.dp
val MiniArtInset: Dp = 8.dp
val MiniArtSize: Dp = 48.dp
private val END_INSET = 4.dp
private val TEXT_GAP = 12.dp
private val CONTROL_GAP = 8.dp
private val PLAY_SIZE = 44.dp
private val TOUCH_SIZE = 44.dp
private val NEXT_ICON = 26.dp
private val PROGRESS_TOP = 5.dp
private val PROGRESS_HEIGHT = 3.dp
