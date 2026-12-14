package com.lumen.music.feature.search

import androidx.compose.runtime.Immutable
import androidx.paging.PagingData
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.navigation.ContentTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Immutable
data class SearchActions(
    val onQueryChange: (String) -> Unit = {},
    val onActiveChange: (Boolean) -> Unit = {},
    val onExit: () -> Unit = {},
    val onTab: (SearchTab) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPickRecent: (String) -> Unit = {},
    val onRemoveRecent: (String) -> Unit = {},
    val onClearRecent: () -> Unit = {},
    val onOpenGenre: (Genre) -> Unit = {},
    val onSuggestion: (SearchSuggestion) -> Unit = {},
    val onOpen: (ContentTarget) -> Unit = {},
    val onPlayTopResult: () -> Unit = {},
    val onPlayTopSong: (Int) -> Unit = {},
    val onPlaySongs: (List<Track>, Int) -> Unit = { _, _ -> },
    val onTrackMore: (Track) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onPickSuggestion: (String) -> Unit = {},
    val onDismissSuggestions: () -> Unit = {},
)

@Immutable
data class SearchPages(
    val songs: Flow<PagingData<Track>> = emptyFlow(),
    val artists: Flow<PagingData<Artist>> = emptyFlow(),
    val albums: Flow<PagingData<Album>> = emptyFlow(),
    val playlists: Flow<PagingData<Playlist>> = emptyFlow(),
)
