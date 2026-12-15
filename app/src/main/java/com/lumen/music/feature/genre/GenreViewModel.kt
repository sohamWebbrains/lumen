package com.lumen.music.feature.genre

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.network.SingleFlight
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.home.toSection
import com.lumen.music.feature.search.SearchRequest
import com.lumen.music.feature.search.SearchRequests
import com.lumen.music.navigation.GenreRoute
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GenreArtist(
    val artist: Artist,
    val avatarUrl: String?,
) {
    val key: String get() = artist.key
    val name: String get() = artist.name
}

data class GenreUiState(
    val genre: Genre?,
    val playlists: SectionState<Playlist> = SectionState.Loading,
    val tracks: SectionState<Track> = SectionState.Loading,
    val artists: SectionState<GenreArtist> = SectionState.Loading,
    val following: Set<String> = emptySet(),
    val offline: Boolean = false,
) {
    val isEmpty: Boolean
        get() =
            listOf(playlists, tracks, artists).all { it is SectionState.Ready && it.items.isEmpty() } ||
                listOf(playlists, tracks, artists).all { it is SectionState.Failed }
}

enum class GenreSection {
    Playlists,
    Tracks,
    Artists,
}

@Suppress("TooManyFunctions", "LongParameterList")
@HiltViewModel
class GenreViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        genres: GenreCatalog,
        private val catalog: CatalogRepository,
        private val library: LibraryRepository,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
        private val requests: SearchRequests,
    ) : ViewModel() {
        private val genre: Genre? = genres.byId(savedStateHandle.toRoute<GenreRoute>().id)
        private val mutableState = MutableStateFlow(GenreUiState(genre = genre, offline = !connectivity.isOnline.value))
        val state: StateFlow<GenreUiState> = mutableState.asStateFlow()
        private val loads = SingleFlight<GenreSection>(viewModelScope)

        init {
            if (genre != null) {
                viewModelScope.launch {
                    library.followedArtists.collect { rows ->
                        mutableState.update { it.copy(following = rows.map { row -> row.key }.toSet()) }
                    }
                }
                viewModelScope.launch {
                    connectivity.isOnline.collect { online ->
                        val wasOffline = mutableState.value.offline
                        mutableState.update { it.copy(offline = !online) }
                        if (online && wasOffline) reloadMissing()
                    }
                }
                loads.launch(GenreSection.Tracks) { loadTracks(genre) }
                loads.launch(GenreSection.Playlists) { loadPlaylists(genre) }
            }
        }

        fun retry(section: GenreSection) {
            val current = genre ?: return
            viewModelScope.launch {
                when (section) {
                    GenreSection.Playlists -> {
                        mutableState.update { it.copy(playlists = SectionState.Loading) }
                        loadPlaylists(current)
                    }

                    GenreSection.Tracks, GenreSection.Artists -> {
                        mutableState.update { it.copy(tracks = SectionState.Loading, artists = SectionState.Loading) }
                        loadTracks(current)
                    }
                }
            }
        }

        fun playTrack(index: Int) {
            val current = genre ?: return
            player.play(mutableState.value.tracks.items, index, PlaybackContext(PlaybackContext.TYPE_GENRE, current.id, current.title))
        }

        fun playNext(track: Track) {
            player.playNext(track)
        }

        fun addToQueue(track: Track) {
            player.addToQueue(track)
        }

        fun toggleFollow(artist: GenreArtist) {
            viewModelScope.launch {
                if (artist.key in mutableState.value.following) {
                    library.unfollow(artist.key)
                } else {
                    library.follow(artist.artist.copy(avatar = Artwork.single(artist.avatarUrl)))
                }
            }
        }

        fun seeAll(tab: SearchTab) {
            val current = genre ?: return
            requests.submit(SearchRequest(current.title, tab))
        }

        private suspend fun loadTracks(genre: Genre) {
            val result = catalog.trendingByGenre(genre)
            val section = result.toSection(mutableState.value.tracks, TOP_TRACKS)
            mutableState.update { it.copy(tracks = section) }
            when (section) {
                SectionState.Failed -> mutableState.update { it.copy(artists = SectionState.Failed) }
                SectionState.Loading -> Unit
                is SectionState.Ready -> loadArtists(result.items)
            }
        }

        private suspend fun loadArtists(tracks: List<Track>) {
            val picks =
                tracks
                    .filter { it.artist.name.isNotBlank() }
                    .distinctBy { it.artist.key }
                    .take(ARTISTS)
            val resolved =
                coroutineScope {
                    picks
                        .map { track ->
                            async {
                                val fetched =
                                    if (connectivity.isOnline.value) {
                                        catching {
                                            catalog.artist(
                                                track.artist.key,
                                            )
                                        }.getOrNull()
                                    } else {
                                        null
                                    }
                                val artist = fetched ?: fallbackArtist(track)
                                GenreArtist(artist, artist.avatar.thumbnail ?: track.artwork.thumbnail)
                            }
                        }.awaitAll()
                }
            mutableState.update { it.copy(artists = SectionState.Ready(resolved)) }
        }

        private suspend fun loadPlaylists(genre: Genre) {
            val result = catalog.searchPlaylists(genre.title)
            val filtered = result.copy(items = result.items.filter { it.trackCount > 0 || it.source == SourceId.JAMENDO })
            mutableState.update { it.copy(playlists = filtered.toSection(it.playlists, PLAYLISTS)) }
        }

        private fun reloadMissing() {
            val current = genre ?: return
            loads.launchIfStillNeeded(GenreSection.Tracks, {
                mutableState.value.tracks.items
                    .isEmpty()
            }) { loadTracks(current) }
            loads.launchIfStillNeeded(GenreSection.Playlists, {
                mutableState.value.playlists.items
                    .isEmpty()
            }) { loadPlaylists(current) }
        }

        private fun fallbackArtist(track: Track): Artist =
            Artist(
                key = track.artist.key,
                source = ContentKey.sourceOf(track.artist.key) ?: track.source,
                name = track.artist.name,
                avatar = Artwork.None,
                cover = null,
                followers = null,
                bio = null,
            )

        companion object {
            const val TOP_TRACKS = 10
            const val PLAYLISTS = 10
            const val ARTISTS = 8
        }
    }
