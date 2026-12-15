package com.lumen.music.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.network.reloadAfterReconnect
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.domain.search.SearchSuggestions
import com.lumen.music.domain.search.TopResult
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions", "LongParameterList")
@HiltViewModel
class SearchViewModel
    @Inject
    constructor(
        private val search: SearchRepository,
        private val genres: GenreCatalog,
        private val library: LibraryRepository,
        private val preferences: UserPreferencesRepository,
        private val connectivity: ConnectivityObserver,
        private val player: PlayerController,
        private val requests: SearchRequests,
        private val savedState: SavedStateHandle = SavedStateHandle(),
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(SearchUiState(genres = genres.browseOrder))
        val state: StateFlow<SearchUiState> = mutableState.asStateFlow()

        private val queryInput = MutableStateFlow("")
        private val retryTick = MutableStateFlow(0)
        private val submitted = MutableStateFlow("")

        val songs: Flow<PagingData<Track>> = submitted.flatMapLatest { search.songs(it) }.cachedIn(viewModelScope)
        val artists: Flow<PagingData<Artist>> = submitted.flatMapLatest { search.artists(it) }.cachedIn(viewModelScope)
        val albums: Flow<PagingData<Album>> = submitted.flatMapLatest { search.albums(it) }.cachedIn(viewModelScope)
        val playlists: Flow<PagingData<Playlist>> = submitted.flatMapLatest { search.playlists(it) }.cachedIn(viewModelScope)

        init {
            restoreSearch()
            viewModelScope.launch {
                search.recentQueries().collect { recent -> mutableState.update { it.copy(recent = recent) } }
            }
            viewModelScope.launch {
                combine(debouncedQuery(), retryTick) { query, _ -> query }.collectLatest(::runSearch)
            }
            viewModelScope.launch {
                queryInput
                    .map { it.trim() }
                    .debounce(SUGGEST_DEBOUNCE_MS)
                    .distinctUntilChanged()
                    .collectLatest { query ->
                        val found = search.suggestions(query, mutableState.value.recent)
                        mutableState.update { it.copy(suggestions = found) }
                    }
            }
            viewModelScope.launch {
                connectivity.reloadAfterReconnect(state.map { it.top == TopState.Offline || it.top == TopState.Failed }, ::retry)
            }
            viewModelScope.launch {
                requests.requests.filterNotNull().collect { request ->
                    requests.consume(request)
                    mutableState.update { it.copy(active = true, tab = request.tab) }
                    onQueryChange(request.query)
                }
            }
        }

        private fun restoreSearch() {
            val query = savedState.get<String>(SAVED_QUERY).orEmpty()
            if (query.isNotBlank()) {
                val tab = savedState.get<String>(SAVED_TAB)
                queryInput.value = query
                mutableState.update { state ->
                    state.copy(query = query, active = true, tab = SearchTab.entries.firstOrNull { it.name == tab } ?: SearchTab.Top)
                }
            }
            viewModelScope.launch {
                state.map { it.query to it.tab }.distinctUntilChanged().collect { (text, tab) ->
                    savedState[SAVED_QUERY] = text
                    savedState[SAVED_TAB] = tab.name
                }
            }
        }

        private fun debouncedQuery(): Flow<String> =
            queryInput
                .map { it.trim() }
                .debounce { if (it.length < SearchRepository.MIN_QUERY) 0L else DEBOUNCE_MS }
                .distinctUntilChanged()

        fun onQueryChange(query: String) {
            queryInput.value = query
            mutableState.update { state ->
                val cleared = query.isBlank()
                state.copy(
                    query = query,
                    active = state.active || !cleared,
                    submittedQuery = if (cleared) "" else state.submittedQuery,
                    top = if (cleared) TopState.Idle else state.top,
                    tab = if (cleared) SearchTab.Top else state.tab,
                    suggestionsOpen = !cleared && query.trim() != state.query.trim(),
                )
            }
            if (query.isBlank()) submitted.value = ""
        }

        fun setActive(active: Boolean) {
            mutableState.update { it.copy(active = active || it.query.isNotBlank()) }
        }

        fun exitResults() {
            onQueryChange("")
            mutableState.update { it.copy(active = false, tab = SearchTab.Top) }
        }

        fun selectTab(tab: SearchTab) {
            mutableState.update { it.copy(tab = tab) }
        }

        fun retry() {
            retryTick.update { it + 1 }
        }

        fun pickRecent(query: String) {
            mutableState.update { it.copy(active = true, tab = SearchTab.Top) }
            onQueryChange(query)
            closeSuggestions()
        }

        fun pickSuggestion(query: String) {
            pickRecent(query)
            saveQuery()
        }

        fun closeSuggestions() {
            mutableState.update { it.copy(suggestionsOpen = false) }
        }

        fun removeRecent(query: String) {
            viewModelScope.launch { search.removeQuery(query) }
        }

        fun clearRecent() {
            viewModelScope.launch { search.clearHistory() }
        }

        fun saveQuery() {
            closeSuggestions()
            val query = mutableState.value.query.trim()
            if (query.length < SearchRepository.MIN_QUERY) return
            viewModelScope.launch { search.saveQuery(query) }
        }

        fun playTopResult() {
            val results = (mutableState.value.top as? TopState.Ready)?.results ?: return
            val song = results.top as? TopResult.Song ?: return
            val index = results.songs.indexOfFirst { it.key == song.track.key }
            if (index >= 0) playSongs(results.songs, index) else playSongs(listOf(song.track), 0)
        }

        fun playTopSong(index: Int) {
            val results = (mutableState.value.top as? TopState.Ready)?.results ?: return
            playSongs(results.songs, index)
        }

        fun playSongs(
            tracks: List<Track>,
            index: Int,
        ) {
            if (tracks.isEmpty()) return
            saveQuery()
            val query = mutableState.value.query.trim()
            player.play(tracks, index, PlaybackContext(PlaybackContext.TYPE_SEARCH, query, query))
        }

        fun playNext(track: Track) {
            player.playNext(track)
        }

        fun addToQueue(track: Track) {
            player.addToQueue(track)
        }

        private suspend fun runSearch(query: String) {
            if (query.length < SearchRepository.MIN_QUERY) {
                submitted.value = ""
                mutableState.update { it.copy(submittedQuery = "", top = TopState.Idle) }
                return
            }
            submitted.value = query
            mutableState.update { it.copy(submittedQuery = query, top = TopState.Loading) }
            search.topAsItArrives(query).collect { results ->
                val top =
                    when {
                        results.offline -> TopState.Offline
                        results.allFailed -> TopState.Failed
                        results.isEmpty -> TopState.Empty(query, suggestionsFor(query))
                        else -> TopState.Ready(results)
                    }
                mutableState.update { it.copy(top = top) }
            }
        }

        private suspend fun suggestionsFor(query: String): List<SearchSuggestion> {
            val followed = library.followedArtists.first().map { it.name }
            val recent = mutableState.value.recent
            val chosen = genres.byIds(preferences.current().selectedGenres)
            val ordered = (chosen + genres.browseOrder).distinctBy { it.id }
            return SearchSuggestions.build(
                query = query,
                vocabulary = recent,
                people = (followed + recent).distinct(),
                genres = ordered,
            )
        }

        companion object {
            const val DEBOUNCE_MS = 300L
            const val SUGGEST_DEBOUNCE_MS = 250L
            private const val SAVED_QUERY = "searchQuery"
            private const val SAVED_TAB = "searchTab"
        }
    }
