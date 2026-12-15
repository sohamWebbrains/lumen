package com.lumen.music.playback

import com.lumen.music.data.repository.PlayContext
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackContext(
    val type: String,
    val key: String,
    val title: String?,
) {
    val label: String
        get() {
            val kind = type.lowercase(Locale.ROOT)
            return if (title.isNullOrBlank()) "Playing from $kind" else "Playing from $kind · $title"
        }

    fun toPlayContext(): PlayContext = PlayContext(type, key)

    companion object {
        const val TYPE_PLAYLIST = "playlist"
        const val TYPE_ALBUM = "album"
        const val TYPE_ARTIST = "artist"
        const val TYPE_MIX = "mix"
        const val TYPE_SEARCH = "search"
        const val TYPE_GENRE = "genre"
        const val TYPE_TRENDING = "trending"
        const val TYPE_NEW_RELEASES = "new releases"
        const val TYPE_LIKED = "liked"
        const val TYPE_DEBUG = "debug"
        const val TYPE_RADIO = "radio"
        const val TYPE_DOWNLOADS = "downloads"
    }
}

enum class RepeatMode {
    Off,
    All,
    One,
    ;

    fun next(): RepeatMode =
        when (this) {
            Off -> All
            All -> One
            One -> Off
        }
}

data class QueueEntry(
    val index: Int,
    val track: Track,
    val queued: Boolean,
)

data class PlayerUiState(
    val connected: Boolean = false,
    val current: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedPositionMs: Long = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Off,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val context: PlaybackContext? = null,
    val upcoming: List<QueueEntry> = emptyList(),
    val currentQueued: Boolean = false,
) {
    val hasNext: Boolean get() = currentIndex in 0 until queue.lastIndex || repeat != RepeatMode.Off
    val contextLabel: String? get() = context?.label

    fun progressAt(position: Long): Float = if (durationMs > 0) (position.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    fun withoutPosition(): PlayerUiState = copy(positionMs = 0, bufferedPositionMs = 0)
}

sealed interface PlaybackEvent {
    data class TrackFailed(
        val title: String,
        val skipped: Boolean,
    ) : PlaybackEvent {
        val message: String get() = "Couldn't play this track"
    }

    data class PlayedInstead(
        val title: String,
        val sourceName: String,
    ) : PlaybackEvent {
        val message: String get() = "Played from $sourceName instead"
    }
}

@Singleton
class PlaybackEvents
    @Inject
    constructor() {
        private val flow = MutableSharedFlow<PlaybackEvent>(extraBufferCapacity = BUFFER, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        val events: SharedFlow<PlaybackEvent> = flow.asSharedFlow()

        fun emit(event: PlaybackEvent) {
            flow.tryEmit(event)
        }

        private companion object {
            const val BUFFER = 8
        }
    }
