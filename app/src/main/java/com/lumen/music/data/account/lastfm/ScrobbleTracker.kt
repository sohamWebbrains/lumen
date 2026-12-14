package com.lumen.music.data.account.lastfm

import com.lumen.music.data.local.db.ScrobbleDao
import com.lumen.music.data.local.db.ScrobbleQueueEntity
import com.lumen.music.domain.model.Track

object ScrobbleRules {
    const val MIN_TRACK_MS = 30_000L
    const val MAX_THRESHOLD_MS = 240_000L

    fun threshold(durationMs: Long): Long = minOf(durationMs / 2, MAX_THRESHOLD_MS)

    fun eligible(
        durationMs: Long,
        playedMs: Long,
    ): Boolean = durationMs > MIN_TRACK_MS && playedMs >= threshold(durationMs)
}

class ScrobbleTracker(
    private val dao: ScrobbleDao,
    private val active: () -> Boolean,
    private val wallClock: () -> Long,
    private val elapsed: () -> Long,
    private val onNowPlaying: suspend (Track) -> Unit,
    private val onQueued: () -> Unit,
) {
    private var current: Track? = null
    private var startedAtMs = 0L
    private var playedMs = 0L
    private var playingSince: Long? = null
    private var queued = false

    suspend fun onTrackChanged(
        track: Track?,
        playing: Boolean,
    ) {
        finish()
        current = track
        startedAtMs = wallClock()
        playedMs = 0L
        queued = false
        playingSince = if (playing && track != null) elapsed() else null
        if (track != null && playing && active()) runCatching { onNowPlaying(track) }
    }

    fun onPlayingChanged(playing: Boolean) {
        val since = playingSince
        if (playing && since == null && current != null) {
            playingSince = elapsed()
        } else if (!playing && since != null) {
            playedMs += elapsed() - since
            playingSince = null
        }
    }

    suspend fun checkpoint() {
        val track = current ?: return
        if (queued) return
        if (ScrobbleRules.eligible(track.durationMs, totalPlayed())) enqueue(track)
    }

    suspend fun finish() {
        checkpoint()
        current = null
        playingSince = null
    }

    fun totalPlayed(): Long = playedMs + (playingSince?.let { elapsed() - it } ?: 0L)

    private suspend fun enqueue(track: Track) {
        queued = true
        if (!active() || track.title.isBlank() || track.artist.name.isBlank()) return
        dao.insert(
            ScrobbleQueueEntity(
                trackKey = track.key.value,
                artist = track.artist.name,
                title = track.title,
                album = track.album?.title,
                durationMs = track.durationMs,
                startedAt = startedAtMs,
                nowPlayingSent = true,
            ),
        )
        onQueued()
    }
}
