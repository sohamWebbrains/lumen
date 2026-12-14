package com.lumen.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

data class LikedUiState(
    val loaded: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val downloading: Boolean = false,
    val download: DownloadSummary = DownloadSummary.None,
    val wifiOnly: Boolean = true,
)

@HiltViewModel
class LikedSongsViewModel
    @Inject
    constructor(
        library: LibraryRepository,
        private val player: PlayerController,
        private val downloads: DownloadRepository,
        preferences: UserPreferencesRepository,
    ) : ViewModel() {
        val state: StateFlow<LikedUiState> =
            combine(
                library.likedTracks,
                downloads.isSaved(DownloadRepository.LIKED_KEY),
                downloads.summaryFor(DownloadRepository.LIKED_KEY, library.likedTracks),
                preferences.preferences.map { it.downloadWifiOnly }.distinctUntilChanged(),
            ) { tracks, saved, summary, wifiOnly -> LikedUiState(true, tracks, saved, summary, wifiOnly) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), LikedUiState())

        fun play() = start(0, shuffle = false)

        fun shuffle() {
            val size = state.value.tracks.size
            if (size > 0) start(Random.nextInt(size), shuffle = true)
        }

        fun playFrom(index: Int) = start(index, shuffle = false)

        fun addAllToQueue() {
            state.value.tracks.forEach { player.addToQueue(it) }
        }

        fun download(
            title: String,
            onStarted: (Boolean) -> Unit,
        ) {
            val collection = DownloadCollection(DownloadRepository.LIKED_KEY, DownloadKind.Liked, title, null, null, SourceId.LOCAL)
            viewModelScope.launch {
                downloads.downloadCollection(collection, state.value.tracks)
                onStarted(downloads.waitingForNetwork)
            }
        }

        fun removeDownload() {
            viewModelScope.launch { downloads.removeCollection(DownloadRepository.LIKED_KEY) }
        }

        private fun start(
            index: Int,
            shuffle: Boolean,
        ) {
            val tracks = state.value.tracks.takeIf { it.isNotEmpty() } ?: return
            player.play(tracks, index, Context, shuffle)
        }

        companion object {
            const val CONTEXT_KEY = "liked"
            val Context = PlaybackContext(PlaybackContext.TYPE_LIKED, CONTEXT_KEY, "Liked Songs")
            private const val STOP_MS = 5_000L
        }
    }
