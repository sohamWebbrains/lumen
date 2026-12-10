package com.lumen.music.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.ArtistRoute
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

@HiltViewModel
class ArtistViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val catalog: CatalogRepository,
        private val library: LibraryRepository,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
    ) : ViewModel() {
        val key: String = savedStateHandle.toRoute<ArtistRoute>().key
        private val mutableState = MutableStateFlow(ArtistUiState())
        val state: StateFlow<ArtistUiState> = mutableState.asStateFlow()
        private var loadJob: Job? = null

        init {
            load()
            viewModelScope.launch {
                library.isFollowing(key).collect { following ->
                    mutableState.update { it.copy(following = following) }
                }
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
                    val load =
                        catching { catalog.artist(key) }.fold(
                            onSuccess = { artist -> artist?.let { DetailLoad.Ready(details(it)) } ?: DetailLoad.NotFound },
                            onFailure = ::failureOf,
                        )
                    mutableState.update { it.copy(load = load) }
                    load.content?.let { catalog.remember(it.popular) }
                }
        }

        private suspend fun details(artist: Artist): ArtistDetail =
            coroutineScope {
                val popular = async { catalog.artistTracks(key).items }
                val albums = async { catalog.artistAlbums(key).items }
                val singles = async { catalog.artistSingles(key).items }
                val related = async { catalog.relatedArtists(key).items.filterNot { it.key == key } }
                ArtistDetail(
                    artist = artist,
                    popular = popular.await().sortedByDescending { it.playCount ?: 0L }.take(POPULAR),
                    albums = albums.await(),
                    singles = singles.await().take(SINGLES),
                    related = related.await().take(RELATED),
                )
            }

        fun selectDiscography(tab: DiscographyTab) {
            mutableState.update { it.copy(discography = tab) }
        }

        fun play() = playPopular(0)

        fun playPopular(index: Int) {
            val detail = mutableState.value.load.content ?: return
            if (detail.popular.isEmpty()) return
            player.play(detail.popular, index, PlaybackContext(PlaybackContext.TYPE_ARTIST, key, detail.artist.name), shuffle = false)
        }

        fun playSingle(track: Track) {
            val detail = mutableState.value.load.content ?: return
            player.play(
                detail.singles,
                detail.singles.indexOf(track).coerceAtLeast(0),
                PlaybackContext(PlaybackContext.TYPE_ARTIST, key, detail.artist.name),
            )
        }

        fun playNext(track: Track) {
            player.playNext(track)
        }

        fun addToQueue(track: Track) {
            player.addToQueue(track)
        }

        fun toggleFollow() {
            val artist =
                mutableState.value.load.content
                    ?.artist ?: return
            val following = mutableState.value.following
            mutableState.update { it.copy(following = !following) }
            viewModelScope.launch { if (following) library.unfollow(artist.key) else library.follow(artist) }
        }

        companion object {
            const val POPULAR = 5
            const val SINGLES = 10
            const val RELATED = 10
        }
    }
