package com.lumen.music.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.CatalogResult
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.SourceId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ArtistsError {
    Offline,
    Failed,
}

data class OnboardingArtistsUiState(
    val query: String = "",
    val artists: List<Artist> = emptyList(),
    val loading: Boolean = true,
    val error: ArtistsError? = null,
    val selected: Map<String, Artist> = emptyMap(),
    val saving: Boolean = false,
) {
    val selectedCount: Int get() = selected.size

    val isEmpty: Boolean get() = !loading && error == null && artists.isEmpty()

    fun isSelected(artist: Artist): Boolean = artist.key in selected
}

@OptIn(FlowPreview::class)
@HiltViewModel
class OnboardingArtistsViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesRepository,
        private val catalog: CatalogRepository,
        private val library: LibraryRepository,
        private val genreCatalog: GenreCatalog,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(OnboardingArtistsUiState())
        private val query = MutableStateFlow("")
        private val retries = MutableStateFlow(0)
        private val eventChannel = Channel<OnboardingEvent>(Channel.BUFFERED)
        private var popular: List<Artist>? = null

        val state: StateFlow<OnboardingArtistsUiState> = mutableState.asStateFlow()
        val events: Flow<OnboardingEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                val genres = genreCatalog.byIds(preferences.current().selectedGenres)
                combine(query.debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }, retries) { text, _ -> text.trim() }
                    .collectLatest { text -> load(text, genres) }
            }
        }

        fun onQueryChange(text: String) {
            mutableState.update { it.copy(query = text) }
            query.value = text
        }

        fun retry() {
            popular = null
            retries.update { it + 1 }
        }

        fun toggle(artist: Artist) {
            mutableState.update { current ->
                val next = if (artist.key in current.selected) current.selected - artist.key else current.selected + (artist.key to artist)
                current.copy(selected = next)
            }
        }

        fun onDone() {
            val current = mutableState.value
            if (current.saving) return
            mutableState.update { it.copy(saving = true) }
            viewModelScope.launch {
                val artists = current.selected.values.toList()
                if (artists.isNotEmpty()) catching { library.followAll(artists) }
                preferences.update { it.copy(onboardingDone = true, selectedArtistKeys = current.selected.keys) }
                eventChannel.send(OnboardingEvent.Finished)
            }
        }

        private suspend fun load(
            text: String,
            genres: List<Genre>,
        ) {
            val cached = popular
            if (text.isEmpty() && cached != null) {
                mutableState.update { it.copy(artists = cached, loading = false, error = null) }
                return
            }
            mutableState.update { it.copy(loading = true, error = null) }
            val result =
                catching { if (text.isEmpty()) catalog.popularArtists(genres) else catalog.searchArtists(text) }
                    .getOrElse { CatalogResult(emptyList(), failedSources = setOf(SourceId.LOCAL)) }
            val error =
                when {
                    result.items.isNotEmpty() -> null
                    result.offline -> ArtistsError.Offline
                    result.failedSources.isNotEmpty() -> ArtistsError.Failed
                    else -> null
                }
            if (text.isEmpty() && error == null) popular = result.items
            mutableState.update { it.copy(artists = result.items, loading = false, error = error) }
        }

        companion object {
            const val SEARCH_DEBOUNCE_MS = 300L
        }
    }
