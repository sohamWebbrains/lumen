package com.lumen.music.feature.search

import androidx.annotation.StringRes
import com.lumen.music.R
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LiveSuggestions
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.domain.search.TopSearchResults

@get:StringRes
val SearchTab.label: Int
    get() =
        when (this) {
            SearchTab.Top -> R.string.search_tab_top
            SearchTab.Songs -> R.string.search_tab_songs
            SearchTab.Artists -> R.string.search_tab_artists
            SearchTab.Albums -> R.string.search_tab_albums
            SearchTab.Playlists -> R.string.search_tab_playlists
        }

sealed interface TopState {
    data object Idle : TopState

    data object Loading : TopState

    data class Ready(
        val results: TopSearchResults,
    ) : TopState

    data class Empty(
        val query: String,
        val suggestions: List<SearchSuggestion>,
    ) : TopState

    data object Offline : TopState

    data object Failed : TopState
}

data class SearchUiState(
    val query: String = "",
    val active: Boolean = false,
    val tab: SearchTab = SearchTab.Top,
    val submittedQuery: String = "",
    val recent: List<String> = emptyList(),
    val genres: List<Genre> = GenreCatalog.Genres,
    val top: TopState = TopState.Idle,
    val suggestions: LiveSuggestions = LiveSuggestions(),
    val suggestionsOpen: Boolean = false,
) {
    val showSuggestions: Boolean get() = active && suggestionsOpen && query.isNotBlank() && !suggestions.isEmpty

    val showResults: Boolean get() = submittedQuery.isNotEmpty() && query.isNotBlank()

    val showTabs: Boolean get() = showResults && top !is TopState.Empty && top !is TopState.Offline
}
