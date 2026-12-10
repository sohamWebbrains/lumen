package com.lumen.music.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.LyricsRepository
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.library.PlaylistActionsHandler
import com.lumen.music.playback.AudioOutputs
import com.lumen.music.playback.OutputState
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.SleepTimer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NowPlayingViewModel
    @Inject
    constructor(
        private val player: PlayerController,
        private val lyricsRepository: LyricsRepository,
        private val connectivity: ConnectivityObserver,
        private val sleepTimer: SleepTimer,
        private val outputs: AudioOutputs,
        val trackActions: TrackActionsHandler,
        val playlistActions: PlaylistActionsHandler,
        val sharer: TrackSharer,
        preferences: UserPreferencesRepository,
    ) : ViewModel() {
        private val playerVisible = MutableStateFlow(false)
        private val currentTrack: Flow<Track?> = player.state.map { it.current }.distinctUntilChanged { old, new -> old?.key == new?.key }

        private val liked: Flow<Boolean> =
            currentTrack.flatMapLatest { track -> if (track == null) flowOf(false) else trackActions.isLiked(track) }

        private val lyrics: Flow<LyricsUiState> =
            combine(currentTrack, playerVisible) { track, visible -> track.takeIf { visible } }
                .distinctUntilChanged { old, new -> old?.key == new?.key }
                .flatMapLatest { track -> if (track == null) flowOf(LyricsUiState.Idle) else loadLyrics(track) }

        val outputState: StateFlow<OutputState> =
            outputs.observe().stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_MS),
                OutputState(),
            )

        val extras: StateFlow<NowPlayingExtras> =
            combine(
                liked,
                sleepTimer.state,
                outputState,
                preferences.preferences.map { it.showLyrics }.distinctUntilChanged(),
                lyrics,
            ) { isLiked, timer, output, showLyrics, lyricsState ->
                NowPlayingExtras(isLiked, timer, output, showLyrics, lyricsState)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), NowPlayingExtras())

        val sleepControls = SleepControls(sleepTimer.state, sleepTimer::start, sleepTimer::cancel)

        fun outputControls(showMore: () -> Unit) = OutputControls(outputs.observe(), outputs::select, outputs::setVolume, showMore)

        fun showSystemOutputs(context: android.content.Context): Boolean = outputs.showSystemSwitcher(context)

        fun setPlayerVisible(visible: Boolean) {
            playerVisible.value = visible
        }

        fun toggleLike() {
            player.state.value.current
                ?.let(trackActions::toggleLike)
        }

        private fun loadLyrics(track: Track): Flow<LyricsUiState> =
            flow {
                emit(LyricsUiState.Loading)
                val result = lyricsRepository.lyrics(track)
                emit(
                    when {
                        result != null -> LyricsUiState.Ready(result)
                        !connectivity.isOnline.value -> LyricsUiState.Offline
                        else -> LyricsUiState.Unavailable
                    },
                )
            }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
