package com.lumen.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.domain.history.HistoryGrouping
import com.lumen.music.domain.history.HistorySection
import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject

data class HistoryUiState(
    val loaded: Boolean = false,
    val sections: List<HistorySection> = emptyList(),
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    val entries: List<HistoryEntry> get() = sections.flatMap { it.entries }

    val isEmpty: Boolean get() = loaded && sections.isEmpty()
}

@HiltViewModel
class RecentlyPlayedViewModel
    @Inject
    constructor(
        items: LibraryItemsRepository,
        private val history: HistoryRepository,
        private val player: PlayerController,
        private val clock: Clock,
    ) : ViewModel() {
        val state: StateFlow<HistoryUiState> =
            items
                .history()
                .map { entries -> HistoryUiState(true, HistoryGrouping.group(entries, clock.instant(), clock.zone), clock.zone) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), HistoryUiState(zone = clock.zone))

        fun play(entry: HistoryEntry) {
            val entries = state.value.entries
            val index = entries.indexOf(entry).coerceAtLeast(0)
            if (entries.isNotEmpty()) player.play(entries.map { it.track }, index)
        }

        fun clear() {
            viewModelScope.launch { history.clear() }
        }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
