package com.lumen.music.feature.player

import androidx.compose.runtime.Immutable
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.playback.OutputState
import com.lumen.music.playback.SleepTimerState

sealed interface LyricsUiState {
    data object Idle : LyricsUiState

    data object Loading : LyricsUiState

    data object Unavailable : LyricsUiState

    data object Offline : LyricsUiState

    data class Ready(
        val lyrics: Lyrics,
        val offsetMs: Long = 0L,
    ) : LyricsUiState
}

@Immutable
data class NowPlayingExtras(
    val liked: Boolean = false,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val output: OutputState = OutputState(),
    val showLyrics: Boolean = true,
    val lyrics: LyricsUiState = LyricsUiState.Idle,
)

enum class PlayerPage {
    NowPlaying,
    Lyrics,
    Queue,
}
