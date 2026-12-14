package com.lumen.music.data.repository

import com.lumen.music.domain.model.ContentKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class DownloadSync(
    private val downloads: DownloadRepository,
    private val library: LibraryRepository,
    private val scope: CoroutineScope,
) {
    private data class Contents(
        val title: String?,
        val artworkUrl: String?,
        val trackKeys: List<String>,
    )

    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            downloads.syncedKeys.collectLatest { keys ->
                coroutineScope { keys.forEach { key -> launch { follow(key) } } }
            }
        }
    }

    private suspend fun follow(key: String) {
        contents(key).distinctUntilChanged().collect { contents ->
            withContext(NonCancellable) {
                if (contents == null) {
                    downloads.removeCollection(key)
                } else {
                    downloads.syncCollection(key, contents.title, contents.artworkUrl, contents.trackKeys)
                }
            }
        }
    }

    private fun contents(key: String) =
        if (key == DownloadRepository.LIKED_KEY) {
            library.likedTracks.map { tracks -> Contents(null, null, tracks.map { it.key.value }) }
        } else {
            library.playlist(ContentKey.rawIdOf(key)).map { playlist ->
                playlist?.let { found -> Contents(found.title, found.artwork.best, found.tracks.map { it.key.value }) }
            }
        }
}
