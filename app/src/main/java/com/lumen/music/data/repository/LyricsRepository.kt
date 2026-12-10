package com.lumen.music.data.repository

import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Track

class LyricsRepository(
    private val registry: MusicSourceRegistry,
    private val lrclib: LrclibLyricsProvider,
    private val connectivity: ConnectivityObserver,
    private val cacheSize: Int = DEFAULT_CACHE_SIZE,
) {
    private val cache =
        object : LinkedHashMap<String, Lyrics?>(cacheSize, LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Lyrics?>?): Boolean = size > cacheSize
        }

    suspend fun lyrics(track: Track): Lyrics? {
        val key = track.key.value
        synchronized(cache) { if (cache.containsKey(key)) return cache[key] }
        if (!connectivity.isOnline.value) return null
        val fromSource = registry.forKey(key)?.let { source -> catching { source.lyrics(track) }.getOrNull() }
        val fromLrclib =
            if (fromSource == null && !registry.fixtureActive) {
                catching { lrclib.lyrics(track) }.getOrNull()
            } else {
                null
            }
        val result = fromSource ?: fromLrclib
        synchronized(cache) { cache[key] = result }
        return result
    }

    private companion object {
        const val DEFAULT_CACHE_SIZE = 32
        const val LOAD_FACTOR = 0.75f
    }
}
