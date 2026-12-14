package com.lumen.music.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
class PlaybackCache(
    private val directory: File,
    private val database: DatabaseProvider,
    private val limitMb: () -> Int,
) {
    val activeLimitMb: Int by lazy { limitMb() }

    val cache: Cache by lazy { SimpleCache(directory, LeastRecentlyUsedCacheEvictor(activeLimitMb * BYTES_PER_MB), database) }

    fun usedBytes(): Long = directory.sizeOnDisk()

    fun clear() {
        cache.keys.toList().forEach(cache::removeResource)
    }

    companion object {
        const val DIRECTORY = "media"
        const val BYTES_PER_MB = 1024L * 1024L
    }
}

@OptIn(UnstableApi::class)
class DownloadCache(
    private val directory: File,
    private val database: DatabaseProvider,
) {
    val cache: Cache by lazy { SimpleCache(directory, NoOpCacheEvictor(), database) }

    fun usedBytes(): Long = directory.sizeOnDisk()

    fun contentLength(key: String): Long? =
        ContentMetadata.getContentLength(cache.getContentMetadata(key)).takeIf { it != C.LENGTH_UNSET.toLong() }

    fun isComplete(key: String): Boolean {
        val length = contentLength(key) ?: return false
        return length > 0 && cache.isCached(key, 0, length)
    }

    companion object {
        const val DIRECTORY = "downloads"
    }
}

private fun File.sizeOnDisk(): Long = walkBottomUp().filter { it.isFile }.sumOf { it.length() }
