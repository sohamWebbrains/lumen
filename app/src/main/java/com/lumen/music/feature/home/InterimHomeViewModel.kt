package com.lumen.music.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

enum class Greeting {
    Morning,
    Afternoon,
    Evening,
    Night,
    ;

    companion object {
        fun at(time: LocalTime): Greeting =
            when (time.hour) {
                in MORNING_START until AFTERNOON_START -> Morning
                in AFTERNOON_START until EVENING_START -> Afternoon
                in EVENING_START until NIGHT_START -> Evening
                else -> Night
            }

        private const val MORNING_START = 5
        private const val AFTERNOON_START = 12
        private const val EVENING_START = 17
        private const val NIGHT_START = 22
    }
}

data class InterimHomeUiState(
    val greeting: Greeting = Greeting.Evening,
    val genres: List<Genre> = emptyList(),
    val trending: List<Track> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
)

private data class TrendingLoad(
    val tracks: List<Track> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
)

@HiltViewModel
class InterimHomeViewModel
    @Inject
    constructor(
        private val catalog: CatalogRepository,
        private val player: PlayerController,
        preferences: UserPreferencesRepository,
        genreCatalog: GenreCatalog,
        clock: Clock,
    ) : ViewModel() {
        private val trending = MutableStateFlow(TrendingLoad())
        private val greeting = Greeting.at(LocalTime.now(clock))

        val state: StateFlow<InterimHomeUiState> =
            combine(preferences.preferences, trending) { prefs, load ->
                InterimHomeUiState(
                    greeting = greeting,
                    genres = genreCatalog.byIds(prefs.selectedGenres),
                    trending = load.tracks,
                    loading = load.loading,
                    failed = load.failed,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), InterimHomeUiState(greeting = greeting))

        init {
            refresh()
        }

        fun refresh() {
            trending.value = trending.value.copy(loading = true, failed = false)
            viewModelScope.launch {
                val result = catching { catalog.trending() }.getOrNull()
                val tracks = result?.items.orEmpty().take(TRENDING_LIMIT)
                trending.value =
                    TrendingLoad(tracks = tracks, loading = false, failed = tracks.isEmpty() && (result == null || result.allFailed))
            }
        }

        fun play(index: Int) {
            val tracks = state.value.trending
            if (index !in tracks.indices) return
            player.play(tracks, index, PlaybackContext(PlaybackContext.TYPE_TRENDING, TRENDING_KEY, null))
        }

        private companion object {
            const val TRENDING_LIMIT = 20
            const val TRENDING_KEY = "trending"
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
