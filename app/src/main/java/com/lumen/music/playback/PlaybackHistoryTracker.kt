package com.lumen.music.playback

import com.lumen.music.domain.model.Track
import java.time.Clock

data class PlayRecord(
    val track: Track,
    val context: PlaybackContext?,
    val startedAt: Long,
    val listenedMs: Long,
    val completed: Boolean,
)

class PlaybackHistoryTracker(
    private val clock: Clock,
    private val minListenMs: Long = DEFAULT_MIN_LISTEN_MS,
) {
    private var track: Track? = null
    private var context: PlaybackContext? = null
    private var startedAt = 0L
    private var listened = 0L
    private var playingSince: Long? = null
    private var reachedEnd = false

    val currentTrack: Track? get() = track

    fun onItemStarted(
        newTrack: Track?,
        newContext: PlaybackContext?,
        isPlaying: Boolean,
    ): PlayRecord? {
        val finished = finish()
        track = newTrack
        context = newContext
        startedAt = clock.millis()
        listened = 0
        reachedEnd = false
        playingSince = if (isPlaying && newTrack != null) clock.millis() else null
        return finished
    }

    fun onPlayingChanged(isPlaying: Boolean) {
        val now = clock.millis()
        val since = playingSince
        if (isPlaying && since == null && track != null) {
            playingSince = now
        } else if (!isPlaying && since != null) {
            listened += now - since
            playingSince = null
        }
    }

    fun onReachedEnd() {
        reachedEnd = true
    }

    fun finish(): PlayRecord? {
        val current = track ?: return null
        onPlayingChanged(false)
        track = null
        val total = listened
        if (total < minListenMs) return null
        val duration = current.durationMs
        val completed = reachedEnd || (duration > 0 && total >= duration * COMPLETE_RATIO_PERCENT / PERCENT)
        return PlayRecord(current, context, startedAt, total, completed)
    }

    companion object {
        const val DEFAULT_MIN_LISTEN_MS = 1_000L
        private const val COMPLETE_RATIO_PERCENT = 90L
        private const val PERCENT = 100L
    }
}
