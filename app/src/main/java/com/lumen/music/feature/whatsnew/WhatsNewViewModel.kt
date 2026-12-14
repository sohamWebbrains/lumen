package com.lumen.music.feature.whatsnew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.releases.NewReleasesChecker
import com.lumen.music.data.releases.UpdateNotifier
import com.lumen.music.data.repository.UpdatesRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.releases.UpdateSections
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

data class WhatsNewUiState(
    val loaded: Boolean = false,
    val refreshing: Boolean = false,
    val sections: UpdateSections = UpdateSections(),
)

enum class WhatsNewEvent {
    NothingNew,
    Offline,
    Failed,
}

@HiltViewModel
class WhatsNewViewModel
    @Inject
    constructor(
        private val updates: UpdatesRepository,
        private val checker: NewReleasesChecker,
        private val notifier: UpdateNotifier,
        private val clock: Clock,
    ) : ViewModel() {
        private val refreshing = MutableStateFlow(false)
        private val eventChannel = Channel<WhatsNewEvent>(Channel.BUFFERED)
        val events: Flow<WhatsNewEvent> = eventChannel.receiveAsFlow()

        val state: StateFlow<WhatsNewUiState> =
            combine(updates.updates, refreshing) { items, busy ->
                WhatsNewUiState(loaded = true, refreshing = busy, sections = UpdateSections.of(items, Instant.now(clock), clock.zone))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), WhatsNewUiState())

        init {
            notifier.clear()
        }

        fun refresh() {
            if (refreshing.value) return
            refreshing.value = true
            viewModelScope.launch {
                val result = catching { checker.check() }.getOrNull()
                refreshing.value = false
                when {
                    result == null -> eventChannel.send(WhatsNewEvent.Failed)
                    result.offline -> eventChannel.send(WhatsNewEvent.Offline)
                    result.nothingReached -> eventChannel.send(WhatsNewEvent.Failed)
                    result.added.isEmpty() -> eventChannel.send(WhatsNewEvent.NothingNew)
                }
            }
        }

        fun markRead(update: MusicUpdate) {
            if (update.read) return
            viewModelScope.launch { updates.markRead(update.id) }
        }

        fun markAllRead() {
            viewModelScope.launch { updates.markAllRead() }
        }

        private companion object {
            const val STOP_MS = 5_000L
        }
    }
