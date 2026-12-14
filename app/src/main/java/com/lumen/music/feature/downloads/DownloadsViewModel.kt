package com.lumen.music.feature.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.StorageReader
import com.lumen.music.data.local.StorageUsage
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.DownloadedCollection
import com.lumen.music.domain.model.DownloadedSong
import com.lumen.music.domain.model.DownloadsSnapshot
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadsUiState(
    val loaded: Boolean = false,
    val storage: StorageUsage = StorageUsage(),
    val downloads: DownloadsSnapshot = DownloadsSnapshot(),
    val wifiOnly: Boolean = true,
    val refreshing: Boolean = false,
)

@HiltViewModel
class DownloadsViewModel
    @Inject
    constructor(
        private val downloads: DownloadRepository,
        private val storage: StorageReader,
        preferences: UserPreferencesRepository,
        private val player: PlayerController,
    ) : ViewModel() {
        private val refreshing = MutableStateFlow(false)
        private val refreshTicks = MutableStateFlow(0)

        private val usage: Flow<StorageUsage> =
            combine(downloads.snapshot.map(::storageMarker).distinctUntilChanged(), refreshTicks) { marker, tick -> marker to tick }
                .conflate()
                .transform {
                    emit(storage.downloads())
                    delay(MEASURE_GAP_MS)
                }.onStart { emit(StorageUsage()) }

        val state: StateFlow<DownloadsUiState> =
            combine(downloads.snapshot, usage, preferences.preferences, refreshing) { snapshot, usage, prefs, refreshing ->
                DownloadsUiState(true, usage, snapshot, prefs.downloadWifiOnly, refreshing)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), DownloadsUiState())

        private fun storageMarker(snapshot: DownloadsSnapshot): List<Any> =
            snapshot.collections.map { it.trackKeys to it.summary.percent } + snapshot.songs.map { it.track.key to it.summary.percent }

        fun refresh() {
            if (refreshing.value) return
            refreshing.value = true
            viewModelScope.launch {
                catching {
                    downloads.reconcile()
                    downloads.retryFailed()
                }
                refreshTicks.update { it + 1 }
                delay(REFRESH_MIN_MS)
                refreshing.value = false
            }
        }

        fun play(song: DownloadedSong) {
            val songs = state.value.downloads.songs
            val ready = song.summary.phase == DownloadPhase.Complete
            val queue = if (ready) songs.filter { it.summary.phase == DownloadPhase.Complete } else songs
            val index = queue.indexOfFirst { it.track.key == song.track.key }
            if (index >= 0) player.play(queue.map { it.track }, index, Context, false)
        }

        fun toggle(song: DownloadedSong) = toggle(song.summary, listOf(song.track.key.value))

        fun toggle(collection: DownloadedCollection) = toggle(collection.summary, collection.trackKeys)

        private fun toggle(
            summary: DownloadSummary,
            keys: List<String>,
        ) {
            viewModelScope.launch { if (summary.active) downloads.pause(keys) else downloads.resume(keys) }
        }

        fun remove(song: DownloadedSong) {
            viewModelScope.launch { downloads.removeTrack(song.track.key) }
        }

        fun remove(collection: DownloadedCollection) {
            viewModelScope.launch { downloads.removeCollection(collection.collection.key) }
        }

        companion object {
            val Context = PlaybackContext(PlaybackContext.TYPE_DOWNLOADS, "downloads", "Downloads")
            private const val STOP_MS = 5_000L
            private const val MEASURE_GAP_MS = 1_000L
            private const val REFRESH_MIN_MS = 500L
        }
    }
