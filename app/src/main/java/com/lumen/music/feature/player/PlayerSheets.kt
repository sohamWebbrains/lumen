package com.lumen.music.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.playback.OutputDevice
import com.lumen.music.playback.OutputState
import com.lumen.music.playback.SleepOption
import com.lumen.music.playback.SleepTimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

class SleepControls(
    val state: StateFlow<SleepTimerState>,
    val start: (SleepOption) -> Unit,
    val cancel: () -> Unit,
) {
    companion object {
        fun inert(state: SleepTimerState = SleepTimerState()) = SleepControls(MutableStateFlow(state), {}, {})
    }
}

class OutputControls(
    val state: Flow<OutputState>,
    val select: (OutputDevice) -> Unit,
    val setVolume: (Float) -> Unit,
    val showMore: () -> Unit,
) {
    companion object {
        fun inert(state: OutputState = OutputState()) = OutputControls(flowOf(state), {}, {}, {})
    }
}

private class ToastIcons(
    val playlist: ImageVector,
    val download: ImageVector,
    val hidden: ImageVector,
    val timer: ImageVector,
    val link: ImageVector,
    val image: ImageVector,
    val error: ImageVector,
)

@Composable
private fun rememberToastIcons(): ToastIcons =
    ToastIcons(
        playlist = LumenIcons.PlaylistAdd,
        download = LumenIcons.Download,
        hidden = LumenIcons.VisibilityOff,
        timer = LumenIcons.Timer,
        link = LumenIcons.Link,
        image = LumenIcons.Image,
        error = LumenIcons.Error,
    )

private class OptionContext(
    val track: Track,
    val liked: Boolean,
    val icons: ToastIcons,
    val showAlbum: Boolean,
    val showArtist: Boolean,
)

@Stable
class PlayerSheets(
    private val overlays: OverlayController,
    private val actions: TrackActions = TrackActions.Inert,
    private val sharing: ShareActions = ShareActions.Inert,
    private val sleep: SleepControls = SleepControls.inert(),
    private val outputs: OutputControls = OutputControls.inert(),
    private val text: (Int) -> String = { "" },
    private val onOpen: (ContentTarget) -> Unit = {},
) {
    fun trackOptions(
        track: Track,
        showAlbum: Boolean = true,
        showArtist: Boolean = true,
    ) {
        overlays.showSheet { scope ->
            val icons = rememberToastIcons()
            val likedFlow = remember(track.key) { actions.isLiked(track) }
            val liked by likedFlow.collectAsState(initial = false)
            TrackOptionsSheet(
                track = track,
                liked = liked,
                handlers = optionHandlers(OptionContext(track, liked, icons, showAlbum, showArtist), scope::dismiss),
            )
        }
    }

    private fun optionHandlers(
        option: OptionContext,
        close: () -> Unit,
    ): TrackOptionHandlers {
        val track = option.track

        fun act(block: () -> Unit): () -> Unit =
            {
                close()
                block()
            }
        return TrackOptionHandlers(
            onLike =
                act {
                    actions.toggleLike(track)
                    overlays.showToast(text(if (option.liked) R.string.track_options_unliked else R.string.track_options_liked))
                },
            onAddToPlaylist = act { overlays.showToast(text(R.string.track_options_playlists_later), option.icons.playlist) },
            onPlayNext =
                act {
                    actions.playNext(track)
                    overlays.showToast(text(R.string.track_options_playing_next))
                },
            onAddToQueue =
                act {
                    actions.addToQueue(track)
                    overlays.showToast(text(R.string.track_options_added))
                },
            onGoToAlbum = track.album?.takeIf { option.showAlbum }?.let { album -> act { onOpen(ContentTarget.Album(album.key)) } },
            onGoToArtist =
                track.artist.key
                    .takeIf { option.showArtist && it.isNotBlank() }
                    ?.let { artistKey -> act { onOpen(ContentTarget.Artist(artistKey)) } },
            onShare = act { share(track) },
            onDownload = act { overlays.showToast(text(R.string.detail_download_later), option.icons.download) },
            onCredits = act { credits(track) },
            onSleepTimer = act { sleepTimer() },
            onHide =
                act {
                    actions.hide(track)
                    overlays.showToast(text(R.string.track_options_hidden), option.icons.hidden, text(R.string.action_undo)) {
                        actions.unhide(track)
                    }
                },
        )
    }

    fun share(track: Track) {
        overlays.showSheet {
            val icons = rememberToastIcons()
            val targets = remember(track.key) { sharing.available(track) }
            ShareSheet(track = track, targets = targets, onShare = { target, card -> handleShare(target, track, card, icons) })
        }
    }

    fun sleepTimer() {
        overlays.showSheet { scope ->
            val icons = rememberToastIcons()
            val state by sleep.state.collectAsState()
            SleepTimerSheet(
                state = state,
                onSelect = { option ->
                    sleep.start(option)
                    scope.dismiss()
                    overlays.showToast(text(R.string.sleep_set), icons.timer)
                },
                onTurnOff = {
                    sleep.cancel()
                    scope.dismiss()
                    overlays.showToast(text(R.string.sleep_cancelled), icons.timer)
                },
            )
        }
    }

    fun outputDevices() {
        overlays.showSheet {
            val state by outputs.state.collectAsState(initial = OutputState())
            OutputDevicesSheet(
                state = state,
                onSelect = outputs.select,
                onVolumeChange = outputs.setVolume,
                onMoreDevices = outputs.showMore,
            )
        }
    }

    fun credits(track: Track) = overlays.showCredits(track)

    fun open(target: ContentTarget) = onOpen(target)

    private fun handleShare(
        target: ShareTarget,
        track: Track,
        card: ImageBitmap?,
        icons: ToastIcons,
    ) {
        when (sharing.share(target, track, card)) {
            ShareResult.LinkCopied -> overlays.showToast(text(R.string.share_link_copied), icons.link)
            ShareResult.ImageSaved -> overlays.showToast(text(R.string.share_image_saved), icons.image)
            ShareResult.NoLink -> overlays.showToast(text(R.string.share_no_link), icons.error)
            ShareResult.Failed -> overlays.showToast(text(R.string.share_failed), icons.error)
            ShareResult.Done -> overlays.dismiss()
        }
    }
}

val LocalPlayerSheets = staticCompositionLocalOf<PlayerSheets?> { null }
