package com.lumen.music.playback

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import androidx.media3.exoplayer.offline.DownloaderFactory
import androidx.media3.exoplayer.offline.ProgressiveDownloader
import androidx.media3.exoplayer.scheduler.Requirements
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.DownloadStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.Executor

object DownloadStatusMapper {
    private const val PERCENT = 100f

    @OptIn(UnstableApi::class)
    fun map(download: Download): DownloadStatus? {
        val state =
            when (download.state) {
                Download.STATE_QUEUED, Download.STATE_RESTARTING -> DownloadState.Queued
                Download.STATE_DOWNLOADING -> DownloadState.Downloading
                Download.STATE_STOPPED -> DownloadState.Paused
                Download.STATE_COMPLETED -> DownloadState.Completed
                Download.STATE_FAILED -> DownloadState.Failed
                else -> return null
            }
        val progress = if (state == DownloadState.Completed) 1f else (download.percentDownloaded / PERCENT).coerceIn(0f, 1f)
        return DownloadStatus(state, progress, download.bytesDownloaded)
    }
}

@OptIn(UnstableApi::class)
class Media3DownloadEngine(
    private val manager: DownloadManager,
    private val scope: CoroutineScope,
    private val startService: () -> Unit,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val tickMs: Long = DEFAULT_TICK_MS,
    private val onCompleted: (String) -> Unit = {},
) : DownloadEngine {
    private val mutableState = MutableStateFlow(DownloadEngineState())
    private val removed = mutableSetOf<String>()

    override val state: StateFlow<DownloadEngineState> = mutableState.asStateFlow()

    private val listener =
        object : DownloadManager.Listener {
            override fun onDownloadChanged(
                downloadManager: DownloadManager,
                download: Download,
                finalException: Exception?,
            ) {
                put(download)
                if (download.state == Download.STATE_COMPLETED) onCompleted(download.request.id)
            }

            override fun onDownloadRemoved(
                downloadManager: DownloadManager,
                download: Download,
            ) = drop(download.request.id)

            override fun onRequirementsStateChanged(
                downloadManager: DownloadManager,
                requirements: Requirements,
                notMetRequirements: Int,
            ) = mutableState.update { it.copy(waitingForNetwork = notMetRequirements != 0) }
        }

    init {
        scope.launch {
            manager.addListener(listener)
            mutableState.update { it.copy(waitingForNetwork = manager.notMetRequirements != 0) }
            val stored = withContext(io) { catching { readIndex() }.getOrDefault(emptyMap()) }
            mutableState.update { current ->
                current.copy(loaded = true, statuses = stored.filterKeys { it !in removed } + current.statuses)
            }
            trackProgress()
        }
    }

    private suspend fun trackProgress() {
        val running = mutableState.map { state -> state.statuses.values.any { it.state == DownloadState.Downloading } }
        combine(running, mutableState.subscriptionCount) { downloading, observers -> downloading && observers > OWN_SUBSCRIPTIONS }
            .distinctUntilChanged()
            .collectLatest { active ->
                while (active) {
                    manager.currentDownloads.filter { it.state == Download.STATE_DOWNLOADING }.forEach(::put)
                    delay(tickMs)
                }
            }
    }

    private fun readIndex(): Map<String, DownloadStatus> =
        manager.downloadIndex.getDownloads().use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    val download = cursor.download
                    DownloadStatusMapper.map(download)?.let { put(download.request.id, it) }
                }
            }
        }

    private fun put(download: Download) {
        val status = DownloadStatusMapper.map(download) ?: return drop(download.request.id)
        removed -= download.request.id
        mutableState.update { it.copy(statuses = it.statuses + (download.request.id to status)) }
    }

    private fun drop(id: String) {
        removed += id
        mutableState.update { it.copy(statuses = it.statuses - id) }
    }

    override suspend fun enqueue(jobs: List<DownloadJob>) {
        if (jobs.isEmpty()) return
        onManager {
            jobs.forEach { manager.addDownload(requestOf(it), Download.STOP_REASON_NONE) }
            manager.resumeDownloads()
            startService()
        }
    }

    override suspend fun remove(keys: Collection<String>) {
        if (keys.isEmpty()) return
        onManager {
            keys.forEach { key ->
                manager.removeDownload(key)
                drop(key)
            }
            manager.resumeDownloads()
            startService()
        }
    }

    override suspend fun setPaused(
        keys: Collection<String>,
        paused: Boolean,
    ) {
        if (keys.isEmpty()) return
        onManager {
            val reason = if (paused) STOP_REASON_USER else Download.STOP_REASON_NONE
            keys.forEach { manager.setStopReason(it, reason) }
            if (!paused) startService()
        }
    }

    override suspend fun setWifiOnly(enabled: Boolean) = onManager { manager.requirements = requirementsFor(enabled) }

    override fun resumeUnfinished() {
        scope.launch { startService() }
    }

    private suspend fun onManager(block: () -> Unit) = withContext(scope.coroutineContext) { block() }

    companion object {
        const val STOP_REASON_USER = 1
        const val MAX_PARALLEL = 2
        const val DEFAULT_TICK_MS = 700L
        private const val OWN_SUBSCRIPTIONS = 1

        fun requestOf(job: DownloadJob): DownloadRequest =
            DownloadRequest
                .Builder(job.key.value, LumenUri.forDownload(job.key, job.quality).toUri())
                .setCustomCacheKey(job.key.value)
                .build()

        fun requirementsFor(wifiOnly: Boolean): Requirements =
            Requirements(if (wifiOnly) Requirements.NETWORK_UNMETERED else Requirements.NETWORK)
    }
}

@OptIn(UnstableApi::class)
class TrackDownloaderFactory(
    private val dataSources: CacheDataSource.Factory,
    private val executor: Executor,
) : DownloaderFactory {
    override fun createDownloader(request: DownloadRequest): Downloader {
        val item =
            MediaItem
                .Builder()
                .setUri(request.uri)
                .setCustomCacheKey(request.customCacheKey)
                .build()
        return RestartingDownloader { ProgressiveDownloader(item, dataSources, executor) }
    }
}

@OptIn(UnstableApi::class)
class RestartingDownloader(
    private val create: () -> Downloader,
) : Downloader {
    @Volatile private var current: Downloader = create()

    @Volatile private var canceled = false

    override fun download(progressListener: Downloader.ProgressListener?) {
        try {
            current.download(progressListener)
        } catch (error: IOException) {
            if (generateSequence<Throwable>(error) { it.cause }.none { it is StreamChangedException }) throw error
            current.remove()
            if (canceled) return
            current = create()
            current.download(progressListener)
        }
    }

    override fun cancel() {
        canceled = true
        current.cancel()
    }

    override fun remove() = current.remove()
}
