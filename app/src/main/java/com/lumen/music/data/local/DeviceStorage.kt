package com.lumen.music.data.local

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.StatFs
import android.os.storage.StorageManager
import com.lumen.music.playback.DownloadCache
import com.lumen.music.playback.PlaybackCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class StorageUsage(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
) {
    val fraction: Float get() = if (totalBytes <= 0) 0f else (usedBytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f)
}

interface StorageReader {
    suspend fun downloads(): StorageUsage

    suspend fun cacheBytes(): Long

    suspend fun clearCache()

    suspend fun activeCacheLimitMb(): Int
}

class DeviceStorage(
    private val context: Context,
    private val playback: PlaybackCache,
    private val downloads: DownloadCache,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : StorageReader {
    override suspend fun downloads(): StorageUsage = withContext(io) { StorageUsage(downloads.usedBytes(), totalBytes()) }

    override suspend fun cacheBytes(): Long = withContext(io) { playback.usedBytes() }

    override suspend fun clearCache() = withContext(io) { playback.clear() }

    override suspend fun activeCacheLimitMb(): Int = withContext(io) { playback.activeLimitMb }

    private fun totalBytes(): Long {
        val manager = context.getSystemService(StorageStatsManager::class.java)
        val advertised =
            try {
                manager?.getTotalBytes(StorageManager.UUID_DEFAULT) ?: 0L
            } catch (_: IOException) {
                0L
            }
        return if (advertised > 0) advertised else StatFs(context.filesDir.path).totalBytes
    }
}
