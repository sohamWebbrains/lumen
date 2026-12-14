package com.lumen.music.feature.year

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.domain.model.ArtistPlayStat
import com.lumen.music.domain.model.ListeningStats
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.StatsPeriod
import com.lumen.music.domain.model.TrackPlayStat
import com.lumen.music.domain.usecase.ListeningStatsUseCase
import com.lumen.music.navigation.YearInMusicRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class YearPage {
    Minutes,
    Genre,
    Artists,
    Songs,
    Summary,
}

data class YearArtist(
    val stat: ArtistPlayStat,
    val avatarUrl: String?,
)

data class YearUiState(
    val year: Int,
    val loaded: Boolean = false,
    val summary: ListeningSummary = ListeningSummary(),
    val artists: List<YearArtist> = emptyList(),
    val tracks: List<TrackPlayStat> = emptyList(),
) {
    val isEmpty: Boolean get() = summary.minutes < 1

    val pages: List<YearPage> =
        YearPage.entries.filter { page ->
            when (page) {
                YearPage.Minutes, YearPage.Summary -> true
                YearPage.Genre -> summary.topGenre != null
                YearPage.Artists -> artists.isNotEmpty()
                YearPage.Songs -> tracks.isNotEmpty()
            }
        }
}

@HiltViewModel
class YearInMusicViewModel
    @Inject
    constructor(
        savedState: SavedStateHandle,
        private val stats: ListeningStatsUseCase,
        private val avatars: ArtistAvatars,
    ) : ViewModel() {
        private val year = savedState.toRoute<YearInMusicRoute>().year
        private val mutableState = MutableStateFlow(YearUiState(year))
        val state: StateFlow<YearUiState> = mutableState.asStateFlow()

        init {
            viewModelScope.launch {
                val loaded = stats.observe(StatsPeriod.Year(year)).first()
                mutableState.value = uiState(loaded)
                if (avatars.load(loaded.summary.topArtists.map { it.artistKey })) mutableState.value = uiState(loaded)
            }
        }

        private fun uiState(loaded: ListeningStats): YearUiState =
            YearUiState(
                year = year,
                loaded = true,
                summary = loaded.summary,
                artists = loaded.summary.topArtists.map { YearArtist(it, avatars.cached(it.artistKey)) },
                tracks = loaded.topTracks,
            )
    }
