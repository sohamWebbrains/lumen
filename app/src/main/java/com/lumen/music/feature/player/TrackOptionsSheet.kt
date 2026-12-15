package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.detail.DetailHairline

@Composable
fun TrackOptionsSheet(
    track: Track,
    liked: Boolean,
    handlers: TrackOptionHandlers,
    modifier: Modifier = Modifier,
    downloaded: Boolean = false,
) {
    val colors = LumenTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_BOTTOM)
            .testTag(TrackOptionsTags.SHEET),
    ) {
        Row(Modifier.padding(top = HEADER_TOP), verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                track.artwork.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(ART),
                shape = LumenTheme.shapes.sm,
                placeholder = rememberArtworkPlaceholder(track.key.value, track.genre),
            )
            Spacer(Modifier.width(ART_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = LumenTheme.typography.sectionTitle.copy(fontSize = TITLE_SIZE.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(ARTIST_GAP))
                Text(
                    track.artist.name,
                    style = LumenTheme.typography.body.copy(fontSize = ARTIST_SIZE.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        DetailHairline(Modifier.padding(top = DIVIDER_TOP, bottom = DIVIDER_BOTTOM))
        OptionRow(
            if (liked) LumenIcons.FavoriteFilled else LumenIcons.Favorite,
            stringResource(if (liked) R.string.track_options_unlike else R.string.track_options_like),
            TrackOptionsTags.LIKE,
            handlers.onLike,
        )
        OptionRow(
            LumenIcons.Add,
            stringResource(R.string.track_options_add_to_playlist),
            TrackOptionsTags.ADD_TO_PLAYLIST,
            handlers.onAddToPlaylist,
        )
        OptionRow(LumenIcons.QueueMusic, stringResource(R.string.track_options_play_next), TrackOptionsTags.PLAY_NEXT, handlers.onPlayNext)
        OptionRow(
            LumenIcons.AutoAwesome,
            stringResource(R.string.track_options_start_radio),
            TrackOptionsTags.START_RADIO,
            handlers.onStartRadio,
        )
        OptionRow(
            LumenIcons.PlaylistAdd,
            stringResource(R.string.track_options_add_to_queue),
            TrackOptionsTags.ADD_TO_QUEUE,
            handlers.onAddToQueue,
        )
        handlers.onGoToAlbum?.let {
            OptionRow(LumenIcons.Album, stringResource(R.string.track_options_go_to_album), TrackOptionsTags.GO_TO_ALBUM, it)
        }
        handlers.onGoToArtist?.let {
            OptionRow(LumenIcons.Person, stringResource(R.string.track_options_go_to_artist), TrackOptionsTags.GO_TO_ARTIST, it)
        }
        OptionRow(LumenIcons.Share, stringResource(R.string.track_options_share), TrackOptionsTags.SHARE, handlers.onShare)
        OptionRow(
            if (downloaded) LumenIcons.DownloadDone else LumenIcons.Download,
            stringResource(if (downloaded) R.string.downloads_remove else R.string.track_options_download),
            TrackOptionsTags.DOWNLOAD,
            handlers.onDownload,
        )
        OptionRow(LumenIcons.Info, stringResource(R.string.track_options_credits), TrackOptionsTags.CREDITS, handlers.onCredits)
        OptionRow(LumenIcons.Timer, stringResource(R.string.track_options_sleep_timer), TrackOptionsTags.SLEEP_TIMER, handlers.onSleepTimer)
        handlers.onEqualizer?.let {
            OptionRow(LumenIcons.Equalizer, stringResource(R.string.track_options_equalizer), TrackOptionsTags.EQUALIZER, it)
        }
        handlers.onResetSource?.let {
            OptionRow(LumenIcons.Refresh, stringResource(R.string.track_options_reset_source), TrackOptionsTags.RESET_SOURCE, it)
        }
        OptionRow(LumenIcons.VisibilityOff, stringResource(R.string.track_options_hide), TrackOptionsTags.HIDE, handlers.onHide)
    }
}

@Composable
internal fun OptionRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT.withText())
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle)
            .padding(horizontal = ROW_INSET)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(ICON))
        Spacer(Modifier.width(ICON_GAP))
        Text(label, style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary)
    }
}

private const val TITLE_SIZE = 22
private const val ARTIST_SIZE = 15
private val SHEET_PADDING = 22.dp
private val SHEET_BOTTOM = 12.dp
private val HEADER_TOP = 6.dp
private val ART = 59.dp
private val ART_GAP = 14.dp
private val ARTIST_GAP = 4.dp
private val DIVIDER_TOP = 24.dp
private val DIVIDER_BOTTOM = 6.dp
private val ROW_HEIGHT = 52.dp
private val ROW_INSET = 6.dp
private val ICON = 22.dp
private val ICON_GAP = 18.dp
