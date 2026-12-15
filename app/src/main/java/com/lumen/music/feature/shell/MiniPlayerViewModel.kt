package com.lumen.music.feature.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.account.AccountEvent
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.source.SourceGuard
import com.lumen.music.data.source.SourceNotice
import com.lumen.music.playback.PlaybackEvent
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.PlayerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MiniPlayerViewModel
    @Inject
    constructor(
        private val controller: PlayerController,
        private val sourceGuard: SourceGuard,
        private val accountLinker: AccountLinker,
        connectivity: ConnectivityObserver,
    ) : ViewModel() {
        @OptIn(ExperimentalCoroutinesApi::class)
        val offline: StateFlow<Boolean> =
            connectivity.isOnline
                .mapLatest { online ->
                    if (!online) delay(OFFLINE_GRACE_MS)
                    !online
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), false)

        val accountEvents: SharedFlow<AccountEvent> = accountLinker.events

        fun accountEventShown() {
            accountLinker.consumed()
        }

        val sourceNotices: SharedFlow<SourceNotice> = sourceGuard.notices

        fun noticeShown() {
            sourceGuard.consumed()
        }

        val state: StateFlow<PlayerUiState> =
            controller.state
                .map { it.withoutPosition() }
                .distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), controller.state.value.withoutPosition())

        val position: StateFlow<Long> =
            controller.state
                .map { it.positionMs }
                .distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), controller.state.value.positionMs)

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

        private companion object {
            const val OFFLINE_GRACE_MS = 700L
            const val STOP_MS = 5_000L
        }
    }
