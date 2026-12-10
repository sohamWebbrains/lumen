package com.lumen.music.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.AlbumRoute
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class AlbumDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val catalog: CatalogRepository,
        private val collections: SavedCollectionRepository,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
    ) : ViewModel() {
        val key: String = savedStateHandle.toRoute<AlbumRoute>().key
        private val mutableState = MutableStateFlow(AlbumDetailUiState())
        val state: StateFlow<AlbumDetailUiState> = mutableState.asStateFlow()
        private var loadJob: Job? = null
        private val currentTracks: List<Track>
            get() =
                mutableState.value.load.content
                    ?.album
                    ?.tracks
                    .orEmpty()

        init {
            load()
            viewModelScope.launch { collections.isSaved(key).collect { saved -> mutableState.update { it.copy(saved = saved) } } }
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
                    val load =
                        catching { catalog.album(key) }.fold(
                            onSuccess = { album -> album?.let { DetailLoad.Ready(details(it)) } ?: DetailLoad.NotFound },
                            onFailure = ::failureOf,
                        )
                    mutableState.update { it.copy(load = load) }
                    load.content?.let { catalog.remember(it.album.tracks) }
                }
        }

        private suspend fun details(album: Album): AlbumDetail =
            coroutineScope {
                val artist = async { catching { catalog.artist(album.artist.key) }.getOrNull() }
                val more =
                    async {
                        catalog
                            .artistAlbums(album.artist.key)
                            .items
                            .filterNot { it.key == album.key }
                            .take(MORE_LIMIT)
                    }
                AlbumDetail(album, artist.await()?.avatar?.thumbnail, more.await())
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
            val album =
                mutableState.value.load.content
                    ?.album ?: return
            if (album.tracks.isEmpty()) return
            player.play(album.tracks, index, PlaybackContext(PlaybackContext.TYPE_ALBUM, album.key, album.title), shuffle)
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

        fun toggleSaved() {
            val album =
                mutableState.value.load.content
                    ?.album ?: return
            val target = !mutableState.value.saved
            viewModelScope.launch {
                collections.setSaved(
                    SavedCollection(album.key, CollectionKind.Album, album.title, album.artist.name, album.artwork.best, album.source),
                    target,
                )
            }
        }

        private companion object {
            const val MORE_LIMIT = 10
        }
    }
