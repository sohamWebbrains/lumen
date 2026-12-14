package com.lumen.music.feature.shell

import androidx.lifecycle.ViewModel
import com.lumen.music.data.account.AccountEvent
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.data.source.SourceGuard
import com.lumen.music.data.source.SourceNotice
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
        private val sourceGuard: SourceGuard,
        private val accountLinker: AccountLinker,
    ) : ViewModel() {
        val accountEvents: SharedFlow<AccountEvent> = accountLinker.events

        fun accountEventShown() {
            accountLinker.consumed()
        }

        val sourceNotices: SharedFlow<SourceNotice> = sourceGuard.notices

        fun noticeShown() {
            sourceGuard.consumed()
        }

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
