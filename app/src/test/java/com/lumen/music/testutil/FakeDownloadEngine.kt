package com.lumen.music.testutil

import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.DownloadStatus
import com.lumen.music.playback.DownloadEngine
import com.lumen.music.playback.DownloadEngineState
import com.lumen.music.playback.DownloadJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.time.Clock

class FakeDownloadEngine : DownloadEngine {
    override val state = MutableStateFlow(DownloadEngineState(loaded = true))
    val jobs = mutableListOf<DownloadJob>()
    val removed = mutableListOf<String>()
    var wifiOnly: Boolean? = null
    var resumes = 0

    override suspend fun enqueue(jobs: List<DownloadJob>) {
        this.jobs += jobs
        jobs.forEach { set(it.key.value, DownloadState.Queued) }
    }

    override suspend fun remove(keys: Collection<String>) {
        removed += keys
        state.update { it.copy(statuses = it.statuses - keys.toSet()) }
    }

    override suspend fun setPaused(
        keys: Collection<String>,
        paused: Boolean,
    ) = keys.forEach { set(it, if (paused) DownloadState.Paused else DownloadState.Queued) }

    override suspend fun setWifiOnly(enabled: Boolean) {
        wifiOnly = enabled
    }

    override fun resumeUnfinished() {
        resumes++
    }

    fun set(
        key: String,
        newState: DownloadState,
        progress: Float = if (newState == DownloadState.Completed) 1f else 0f,
    ) = state.update { it.copy(statuses = it.statuses + (key to DownloadStatus(newState, progress))) }

    fun waitForNetwork(waiting: Boolean) = state.update { it.copy(waitingForNetwork = waiting) }
}

fun testDownloads(
    db: LumenDatabase,
    engine: DownloadEngine = FakeDownloadEngine(),
    clock: Clock = MutableClock(),
    preferences: UserPreferencesRepository = testPreferences(),
    artwork: (List<String>) -> Unit = {},
): DownloadRepository = DownloadRepository(db.downloadDao(), db.trackDao(), engine, preferences, artwork, clock)
