package com.lumen.music.feature.shell

import androidx.lifecycle.ViewModel
import com.lumen.music.playback.PlaybackEvent
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.PlayerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class MiniPlayerViewModel
    @Inject
    constructor(
        private val controller: PlayerController,
    ) : ViewModel() {
        val state: StateFlow<PlayerUiState> = controller.state

        val events: SharedFlow<PlaybackEvent> = controller.events

        val actions =
            PlayerActions(
                onTogglePlay = { controller.togglePlayPause() },
                onNext = { controller.skipNext() },
                onPrevious = { controller.skipPrevious() },
                onSeek = { controller.seekTo(it) },
                onToggleShuffle = { controller.toggleShuffle() },
                onCycleRepeat = { controller.cycleRepeat() },
                onSkipTo = { controller.skipToIndex(it) },
                onMove = { from, to -> controller.move(from, to) },
                onRemove = { controller.remove(it) },
            )
    }
