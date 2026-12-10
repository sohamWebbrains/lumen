package com.lumen.music.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.random.Random

data class LikedUiState(
    val loaded: Boolean = false,
    val tracks: List<Track> = emptyList(),
)

@HiltViewModel
class LikedSongsViewModel
    @Inject
    constructor(
        library: LibraryRepository,
        private val player: PlayerController,
    ) : ViewModel() {
        val state: StateFlow<LikedUiState> =
            library.likedTracks
                .map { LikedUiState(loaded = true, tracks = it) }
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
