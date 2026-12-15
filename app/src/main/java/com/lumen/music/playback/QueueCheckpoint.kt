package com.lumen.music.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class QueueCheckpoint(
    private val scope: CoroutineScope,
    private val intervalMs: Long = DEFAULT_INTERVAL_MS,
    private val save: () -> Unit,
) {
    private var job: Job? = null

    fun onPlayingChanged(isPlaying: Boolean) {
        job?.cancel()
        if (!isPlaying) return
        job =
            scope.launch {
                while (isActive) {
                    delay(intervalMs)
                    save()
                }
            }
    }

    companion object {
        const val DEFAULT_INTERVAL_MS = 5_000L
    }
}
