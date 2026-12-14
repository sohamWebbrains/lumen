package com.lumen.music.feature.detail

import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data class DownloadableCollection(
    val collection: DownloadCollection,
    val tracks: List<Track>,
)

class CollectionDownloads(
    private val downloads: DownloadRepository,
    private val scope: CoroutineScope,
    private val key: String,
    private val current: () -> DownloadableCollection?,
) {
    fun summary(shown: Flow<List<Track>>): Flow<DownloadSummary> = downloads.summaryFor(key, shown.distinctUntilChanged())

    fun start(onStarted: (waiting: Boolean) -> Unit) {
        val content = current()?.takeIf { it.tracks.isNotEmpty() } ?: return
        scope.launch {
            downloads.downloadCollection(content.collection, content.tracks)
            onStarted(downloads.waitingForNetwork)
        }
    }

    fun pause() {
        scope.launch { downloads.pause(keys()) }
    }

    fun resume() {
        scope.launch { downloads.resume(keys()) }
    }

    fun remove() {
        scope.launch { downloads.removeCollection(key) }
    }

    private fun keys(): List<String> = current()?.tracks.orEmpty().map { it.key.value }
}
