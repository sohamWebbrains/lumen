package com.lumen.music.playback

import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadStatus
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.flow.StateFlow

data class DownloadJob(
    val key: TrackKey,
    val quality: AudioQuality,
)

data class DownloadEngineState(
    val loaded: Boolean = false,
    val statuses: Map<String, DownloadStatus> = emptyMap(),
    val waitingForNetwork: Boolean = false,
)

interface DownloadEngine {
    val state: StateFlow<DownloadEngineState>

    suspend fun enqueue(jobs: List<DownloadJob>)

    suspend fun remove(keys: Collection<String>)

    suspend fun setPaused(
        keys: Collection<String>,
        paused: Boolean,
    )

    suspend fun setWifiOnly(enabled: Boolean)

    fun resumeUnfinished()
}
