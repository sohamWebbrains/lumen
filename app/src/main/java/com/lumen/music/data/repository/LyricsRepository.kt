package com.lumen.music.data.repository

import com.lumen.music.data.local.db.LyricsOverrideDao
import com.lumen.music.data.local.db.LyricsOverrideEntity
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.data.source.lrclib.LyricsCandidate
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class LyricsRepository(
    private val registry: MusicSourceRegistry,
    private val lrclib: LrclibLyricsProvider,
    private val connectivity: ConnectivityObserver,
    private val overrides: LyricsOverrideDao? = null,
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
        val result = if (registry.fixtureActive) fromSource(track) else resolve(track)
        synchronized(cache) { cache[key] = result }
        return result
    }

    suspend fun search(query: String): List<LyricsCandidate> {
        if (!connectivity.isOnline.value) return emptyList()
        return catching { lrclib.search(query) }.getOrDefault(emptyList())
    }

    suspend fun choose(
        track: TrackKey,
        lrclibId: Long,
    ) {
        val dao = overrides ?: return
        val current = dao.get(track.value)
        dao.upsert(LyricsOverrideEntity(track.value, lrclibId, current?.offsetMs ?: 0L))
        synchronized(cache) { cache.remove(track.value) }
    }

    fun offset(track: TrackKey): Flow<Long> = overrides?.observe(track.value)?.map { it?.offsetMs ?: 0L } ?: flowOf(0L)

    suspend fun adjustOffset(
        track: TrackKey,
        deltaMs: Long,
    ) {
        val dao = overrides ?: return
        val current = dao.get(track.value)
        val next = ((current?.offsetMs ?: 0L) + deltaMs).coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)
        dao.upsert(LyricsOverrideEntity(track.value, current?.lrclibId, next))
    }

    @Suppress("ReturnCount")
    private suspend fun resolve(track: Track): Lyrics? {
        val chosen = overrides?.get(track.key.value)?.lrclibId
        if (chosen != null) catching { lrclib.byId(chosen) }.getOrNull()?.let { return it }
        val exact = catching { lrclib.exact(track) }.getOrNull()
        val exactLyrics = exact?.let(LrclibLyricsProvider::toLyrics)
        if (exactLyrics?.synced == true) return exactLyrics
        catching { lrclib.searchSynced(track) }.getOrNull()?.let { return it }
        return fromSource(track) ?: exactLyrics
    }

    private suspend fun fromSource(track: Track): Lyrics? {
        val source = registry.forKey(track.key.value) ?: return null
        return catching { source.lyrics(track) }.getOrNull()
    }

    private companion object {
        const val DEFAULT_CACHE_SIZE = 32
        const val LOAD_FACTOR = 0.75f
        const val MAX_OFFSET_MS = 10_000L
    }
}
