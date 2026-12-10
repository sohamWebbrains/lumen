package com.lumen.music.playback

import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.domain.model.TrackKey
import java.io.IOException
import java.time.Clock
import java.time.Duration

fun interface StreamResolver {
    suspend fun resolve(
        key: TrackKey,
        forceRefresh: Boolean,
    ): String
}

class StreamUnavailableException(
    key: TrackKey,
) : IOException("No stream available for $key")

class CatalogStreamResolver(
    private val catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
    private val clock: Clock,
    private val ttl: Duration = DEFAULT_TTL,
) : StreamResolver {
    private data class Entry(
        val url: String,
        val resolvedAtMs: Long,
    )

    private val entries = mutableMapOf<String, Entry>()

    override suspend fun resolve(
        key: TrackKey,
        forceRefresh: Boolean,
    ): String {
        val now = clock.millis()
        if (!forceRefresh) {
            synchronized(entries) { entries[key.value] }
                ?.takeIf { now - it.resolvedAtMs < ttl.toMillis() }
                ?.let { return it.url }
        }
        val quality = preferences.current().streamQuality
        val url = catalog.streamUri(key, quality) ?: throw StreamUnavailableException(key)
        synchronized(entries) { entries[key.value] = Entry(url, now) }
        return url
    }

    fun invalidate(key: TrackKey) {
        synchronized(entries) { entries.remove(key.value) }
    }

    companion object {
        val DEFAULT_TTL: Duration = Duration.ofMinutes(20)
    }
}
