package com.lumen.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.domain.text.TextNormalizer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val loaded: Boolean = false,
    val filter: LibraryFilter? = null,
    val sort: LibrarySort = LibrarySort.Recents,
    val grid: Boolean = false,
    val searching: Boolean = false,
    val query: String = "",
    val items: List<LibraryItem> = emptyList(),
    val likedCount: Int = 0,
    val avatarUri: String? = null,
) {
    val isEmpty: Boolean get() = loaded && filter == null && query.isBlank() && items.isEmpty() && likedCount == 0

    fun showLiked(label: String): Boolean =
        likedCount > 0 && (filter == null || filter == LibraryFilter.Playlists) && LibraryText.matches(label, null, query)
}

object LibraryText {
    fun matches(
        title: String,
        creator: String?,
        query: String,
    ): Boolean {
        val needle = TextNormalizer.normalize(query)
        if (needle.isEmpty()) return true
        return TextNormalizer.normalize(title).contains(needle) || creator?.let { TextNormalizer.normalize(it).contains(needle) } == true
    }
}

private data class LibraryControls(
    val filter: LibraryFilter?,
    val query: String,
    val searching: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel
    @Inject
    constructor(
        private val repository: LibraryItemsRepository,
        private val library: LibraryRepository,
        private val preferences: UserPreferencesRepository,
    ) : ViewModel() {
        private val filter = MutableStateFlow<LibraryFilter?>(null)
        private val query = MutableStateFlow("")
        private val searching = MutableStateFlow(false)
        private val controls = combine(filter, query, searching, ::LibraryControls)
        private val prefs = preferences.preferences
        private val items =
            combine(filter, prefs.map { it.librarySort }.distinctUntilChanged()) { kind, sort -> kind to sort }
                .flatMapLatest { (kind, sort) -> repository.items(kind, sort) }

        val state: StateFlow<LibraryUiState> =
            combine(controls, prefs, items, library.likedCount) { control, settings, rows, liked ->
                LibraryUiState(
                    loaded = true,
                    filter = control.filter,
                    sort = settings.librarySort,
                    grid = settings.libraryGrid,
                    searching = control.searching,
                    query = control.query,
                    items = rows.filter { LibraryText.matches(it.title, it.creator, control.query) },
                    likedCount = liked,
                    avatarUri = settings.profileAvatarUri,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), LibraryUiState())

        fun selectFilter(value: LibraryFilter) {
            filter.value = if (filter.value == value) null else value
        }

        fun setSort(sort: LibrarySort) {
            viewModelScope.launch { preferences.update { it.copy(librarySort = sort) } }
        }

        fun toggleGrid() {
            viewModelScope.launch { preferences.update { it.copy(libraryGrid = !it.libraryGrid) } }
        }

        fun setSearching(active: Boolean) {
            searching.value = active
            if (!active) query.value = ""
        }

        fun setQuery(value: String) {
            query.value = value
        }

        fun togglePin(item: LibraryItem) {
            viewModelScope.launch { repository.setPinned(item, !item.pinned) }
        }

        fun remove(item: LibraryItem) {
            viewModelScope.launch { repository.remove(item) }
        }

        fun createPlaylist(
            name: String,
            onCreated: (String) -> Unit,
        ) {
            viewModelScope.launch { onCreated(LibraryRepository.localKey(library.createPlaylist(name))) }
        }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
