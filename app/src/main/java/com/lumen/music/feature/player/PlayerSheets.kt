package com.lumen.music.feature.player

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.library.AddToPlaylistSheet
import com.lumen.music.feature.library.PickResult
import com.lumen.music.feature.library.PlaylistActions
import com.lumen.music.feature.library.PlaylistPicker
import com.lumen.music.feature.library.showCreatePlaylist
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.playback.OutputDevice
import com.lumen.music.playback.OutputState
import com.lumen.music.playback.SleepOption
import com.lumen.music.playback.SleepTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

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
    val aliased: Boolean = false,
    val downloaded: Boolean = false,
    val fromPlayer: Boolean = false,
)

private fun OptionContext.toggleDownload(
    actions: TrackActions,
    overlays: OverlayController,
    text: (Int) -> String,
) {
    if (downloaded) {
        actions.removeDownload(track)
        overlays.showToast(text(R.string.downloads_removed), icons.download)
        return
    }
    actions.download(track) { waiting ->
        val message = if (waiting) R.string.downloads_started_waiting else R.string.downloads_started
        overlays.showToast(text(message), icons.download)
    }
}

@Stable
class PlayerSheets(
    private val overlays: OverlayController,
    private val actions: TrackActions = TrackActions.Inert,
    private val sharing: ShareActions = ShareActions.Inert,
    private val sleep: SleepControls = SleepControls.inert(),
    private val outputs: OutputControls = OutputControls.inert(),
    private val text: (Int) -> String = { "" },
    private val onOpen: (ContentTarget) -> Unit = {},
    private val playlists: PlaylistActions = PlaylistActions.Inert,
    private val scope: CoroutineScope = MainScope(),
    private val lyrics: LyricsTools = LyricsTools.Inert,
    private val onEqualizer: () -> Unit = {},
) {
    fun lyricsOptions(
        track: Track,
        synced: Boolean,
    ) {
        overlays.showSheet { sheet ->
            LyricsOptionsSheet(
                track = track,
                tools = lyrics,
                synced = synced,
                onSearch = {
                    sheet.dismiss()
                    lyricsSearch(track)
                },
                onMore = {
                    sheet.dismiss()
                    trackOptions(track)
                },
            )
        }
    }

    fun lyricsSearch(track: Track) {
        overlays.showSheet { sheet ->
            LyricsSearchSheet(
                track = track,
                tools = lyrics,
                onChosen = { candidate ->
                    sheet.dismiss()
                    lyrics.choose(track, candidate.id)
                    overlays.showToast(text(R.string.lyrics_chosen))
                },
            )
        }
    }

    fun trackOptions(
        track: Track,
        showAlbum: Boolean = true,
        showArtist: Boolean = true,
        fromPlayer: Boolean = false,
    ) {
        overlays.showSheet(scrollable = false) { scope ->
            val icons = rememberToastIcons()
            val likedFlow = remember(track.key) { actions.isLiked(track) }
            val liked by likedFlow.collectAsState(initial = false)
            val aliasFlow = remember(track.key) { actions.hasAlias(track) }
            val aliased by aliasFlow.collectAsState(initial = false)
            val downloadFlow = remember(track.key) { actions.downloadOf(track) }
            val download by downloadFlow.collectAsState(initial = DownloadSummary.None)
            val option = OptionContext(track, liked, icons, showAlbum, showArtist, aliased, download.exists, fromPlayer)
            TrackOptionsSheet(
                track = track,
                liked = liked,
                downloaded = download.exists,
                handlers = optionHandlers(option, scope::dismiss),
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
            onAddToPlaylist = act { addToPlaylist(track) },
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
            onDownload = act { option.toggleDownload(actions, overlays, text) },
            onCredits = act { credits(track) },
            onSleepTimer = act { sleepTimer() },
            onEqualizer = if (option.fromPlayer) act(onEqualizer) else null,
            onStartRadio =
                act {
                    actions.startRadio(track) { started ->
                        overlays.showToast(text(if (started) R.string.track_options_radio_started else R.string.track_options_radio_failed))
                    }
                },
            onResetSource =
                if (option.aliased) {
                    act {
                        actions.resetSource(track)
                        overlays.showToast(text(R.string.track_options_source_reset))
                    }
                } else {
                    null
                },
            onHide =
                act {
                    actions.hide(track)
                    overlays.showToast(text(R.string.track_options_hidden), option.icons.hidden, text(R.string.action_undo)) {
                        actions.unhide(track)
                    }
                },
        )
    }

    fun addToPlaylist(track: Track) {
        overlays.showSheet(scrollable = false) { sheet ->
            val icons = rememberToastIcons()
            val resources = LocalResources.current
            val all by playlists.playlists.collectAsState(initial = null)
            val containingFlow = remember(track.key) { playlists.playlistsContaining(track) }
            val containing by containingFlow.collectAsState(initial = emptySet())
            val picker = remember { PlaylistPicker() }
            AddToPlaylistSheet(
                playlists = all,
                containing = containing,
                picker = picker,
                onToggle = { playlist ->
                    if (picker.toggle(playlist.id, containing) == PickResult.AlreadyIn) {
                        overlays.showToast(resources.getString(R.string.add_to_playlist_already, playlist.title), icons.playlist)
                    }
                },
                onNewPlaylist = {
                    overlays.showCreatePlaylist { name ->
                        scope.launch {
                            playlists.create(name, listOf(track))
                            overlays.showToast(resources.getString(R.string.add_to_playlist_added_one, name), icons.playlist)
                        }
                    }
                },
                onDone = {
                    val pending = picker.pending(containing)
                    val titles = all.orEmpty().associate { it.id to it.title }
                    sheet.dismiss()
                    if (pending.isNotEmpty()) {
                        scope.launch {
                            val added = playlists.addToPlaylists(track, pending)
                            val message =
                                if (pending.size == 1) {
                                    resources.getString(R.string.add_to_playlist_added_one, titles[pending.first()].orEmpty())
                                } else {
                                    resources.getQuantityString(R.plurals.add_to_playlist_added_many, added, added)
                                }
                            overlays.showToast(message, icons.playlist)
                        }
                    }
                },
            )
        }
    }

    fun share(track: Track) = shareCard(R.string.share_title, track.shareContent(text)) { modifier -> ShareCard(track, modifier) }

    fun shareCard(
        @StringRes title: Int,
        content: ShareContent,
        card: @Composable (Modifier) -> Unit,
    ) {
        overlays.showSheet {
            val icons = rememberToastIcons()
            val targets = remember(content.id) { sharing.available(content) }
            CardShareSheet(
                title = stringResource(title),
                targets = targets,
                onShare = { target, image -> overlays.showShareResult(sharing.share(target, content, image), icons, text) },
                card = card,
            )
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
}

private fun OverlayController.showShareResult(
    result: ShareResult,
    icons: ToastIcons,
    text: (Int) -> String,
) {
    when (result) {
        ShareResult.LinkCopied -> showToast(text(R.string.share_link_copied), icons.link)
        ShareResult.ImageSaved -> showToast(text(R.string.share_image_saved), icons.image)
        ShareResult.NoLink -> showToast(text(R.string.share_no_link), icons.error)
        ShareResult.Failed -> showToast(text(R.string.share_failed), icons.error)
        ShareResult.Done -> dismiss()
    }
}

val LocalPlayerSheets = staticCompositionLocalOf<PlayerSheets?> { null }
