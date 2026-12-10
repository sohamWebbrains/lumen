package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.SourceBadge
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.OverlayScope
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.Track

fun OverlayController.showTrackOptions(
    track: Track,
    playingNextLabel: String,
    addedLabel: String,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onGoToAlbum: ((Track) -> Unit)? = null,
    onGoToArtist: ((Track) -> Unit)? = null,
) {
    showSheet { scope ->
        TrackOptionsStub(
            track = track,
            scope = scope,
            onCredits = { showCredits(track) },
            onGoToAlbum = onGoToAlbum?.let { go -> { go(track) } }.takeIf { track.album != null },
            onGoToArtist = onGoToArtist?.let { go -> { go(track) } },
            onPlayNext = {
                onPlayNext(track)
                showToast(playingNextLabel, null)
            },
            onAddToQueue = {
                onAddToQueue(track)
                showToast(addedLabel, null)
            },
        )
    }
}

@Composable
fun TrackOptionsStub(
    track: Track,
    scope: OverlayScope,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onCredits: () -> Unit = {},
    onGoToAlbum: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
) {
    val colors = LumenTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = LumenTheme.dimens.screenPadding).testTag(TrackOptionsTags.SHEET),
        verticalArrangement = Arrangement.spacedBy(ROW_GAP),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(ART),
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ART_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = LumenTheme.typography.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(track.artist.name, style = LumenTheme.typography.caption, color = colors.textSecondary, maxLines = 1)
            }
            SourceBadge(track.source)
        }
        Spacer(Modifier.height(ROW_GAP))
        OptionRow(LumenIcons.QueueMusic, stringResource(R.string.track_options_play_next), TrackOptionsTags.PLAY_NEXT) {
            scope.dismiss()
            onPlayNext()
        }
        OptionRow(LumenIcons.PlaylistAdd, stringResource(R.string.track_options_add_to_queue), TrackOptionsTags.ADD_TO_QUEUE) {
            scope.dismiss()
            onAddToQueue()
        }
        if (onGoToAlbum != null) {
            OptionRow(LumenIcons.Album, stringResource(R.string.track_options_go_to_album), TrackOptionsTags.GO_TO_ALBUM) {
                scope.dismiss()
                onGoToAlbum()
            }
        }
        if (onGoToArtist != null) {
            OptionRow(LumenIcons.Person, stringResource(R.string.track_options_go_to_artist), TrackOptionsTags.GO_TO_ARTIST) {
                scope.dismiss()
                onGoToArtist()
            }
        }
        OptionRow(LumenIcons.Info, stringResource(R.string.track_options_credits), TrackOptionsTags.CREDITS) {
            scope.dismiss()
            onCredits()
        }
        Text(
            stringResource(R.string.track_options_more_later),
            style = LumenTheme.typography.caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(top = ROW_GAP, bottom = BOTTOM),
        )
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    GlassRow(
        title = label,
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        artwork = {
            Icon(icon, contentDescription = null, tint = LumenTheme.colors.textPrimary, modifier = Modifier.align(Alignment.Center))
        },
    )
}

private val ART = 52.dp
private val ART_GAP = 12.dp
private val ROW_GAP = 8.dp
private val BOTTOM = 8.dp
