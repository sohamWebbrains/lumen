package com.lumen.music.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.PlaylistRoute
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class PlaylistDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val loader: PlaylistDetailLoader,
        private val collections: SavedCollectionRepository,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
        private val libraryItems: LibraryItemsRepository,
        downloadRepository: DownloadRepository,
    ) : ViewModel() {
        private val route = savedStateHandle.toRoute<PlaylistRoute>()
        val key: String = route.key
        private val mutableState = MutableStateFlow(PlaylistDetailUiState())
        val state: StateFlow<PlaylistDetailUiState> = mutableState.asStateFlow()
        private var loadJob: Job? = null
        val downloads =
            CollectionDownloads(downloadRepository, viewModelScope, key) {
                mutableState.value.load.content
                    ?.let { DownloadableCollection(it.toDownload(), it.tracks) }
            }
        private val currentTracks: List<Track>
            get() =
                mutableState.value.load.content
                    ?.tracks
                    .orEmpty()

        init {
            load()
            viewModelScope.launch { collections.isSaved(key).collect { saved -> mutableState.update { it.copy(saved = saved) } } }
            viewModelScope.launch {
                downloads
                    .summary(state.map { currentTracks })
                    .collect { summary -> mutableState.update { it.copy(download = summary) } }
            }
            viewModelScope.launch {
                connectivity.isOnline
                    .drop(1)
                    .filter { it && mutableState.value.load is DetailLoad.Failed }
                    .collect { load() }
            }
        }

        fun retry() = load()

        private fun load() {
            loadJob?.cancel()
            mutableState.update { it.copy(load = DetailLoad.Loading) }
            loadJob =
                viewModelScope.launch {
                    loader.load(key, route.downloaded).collect { load -> mutableState.update { it.copy(load = load) } }
                }
        }

        fun play() = start(0, shuffle = false)

        fun shuffle() {
            val size = currentTracks.size
            if (size > 0) start(Random.nextInt(size), shuffle = true)
        }

        fun playFrom(index: Int) = start(index, shuffle = false)

        private fun start(
            index: Int,
            shuffle: Boolean,
        ) {
            val detail =
                mutableState.value.load.content
                    ?.takeIf { it.tracks.isNotEmpty() } ?: return
            player.play(detail.tracks, index, detail.playbackContext(), shuffle)
        }

        fun addAllToQueue() {
            currentTracks.forEach { player.addToQueue(it) }
        }

        fun playNext(track: Track) {
            player.playNext(track)
        }

        fun addToQueue(track: Track) {
            player.addToQueue(track)
        }

        fun deletePlaylist(onDeleted: () -> Unit) {
            if (PlaylistDetailLoader.originOf(key) != PlaylistOrigin.Local) return
            viewModelScope.launch {
                libraryItems.deletePlaylist(ContentKey.rawIdOf(key))
                onDeleted()
            }
        }

        fun toggleSaved() {
            val detail =
                mutableState.value.load.content
                    ?.takeIf { it.canSave } ?: return
            val target = !mutableState.value.saved
            viewModelScope.launch {
                collections.setSaved(
                    SavedCollection(detail.key, CollectionKind.Playlist, detail.title, detail.owner, detail.artwork, detail.source),
                    target,
                )
            }
        }
    }

private fun PlaylistDetail.toDownload(): DownloadCollection =
    DownloadCollection(
        key = key,
        kind = if (origin == PlaylistOrigin.Mix) DownloadKind.Mix else DownloadKind.Playlist,
        title = title,
        subtitle = owner,
        artworkUrl = artwork,
        source = source,
    )

fun PlaylistDetail.playbackContext(): PlaybackContext =
    PlaybackContext(
        type = if (origin == PlaylistOrigin.Mix) PlaybackContext.TYPE_MIX else PlaybackContext.TYPE_PLAYLIST,
        key = key,
        title = title,
    )
