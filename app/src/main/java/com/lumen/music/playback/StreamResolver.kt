package com.lumen.music.playback

import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.RegionBlockedException
import com.lumen.music.data.network.SourceDisabledException
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.domain.model.AudioQuality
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
    private val smartReplace: SmartReplaceResolver? = null,
) : StreamResolver {
    private data class Entry(
        val url: String,
        val resolvedAtMs: Long,
    )

    private val entries = mutableMapOf<String, Entry>()

    @Suppress("ThrowsCount")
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
        val alias = smartReplace?.aliasFor(key)
        val direct =
            try {
                catalog.streamUri(alias ?: key, quality)
            } catch (blocked: SourceDisabledException) {
                replaced(key, alias, quality) ?: throw blocked
            } catch (blocked: RegionBlockedException) {
                replaced(key, alias, quality) ?: throw blocked
            }
        val url = direct ?: replaced(key, alias, quality) ?: throw StreamUnavailableException(key)
        synchronized(entries) { entries[key.value] = Entry(url, now) }
        return url
    }

    private suspend fun replaced(
        key: TrackKey,
        alias: TrackKey?,
        quality: AudioQuality,
    ): String? {
        if (alias != null) return null
        val replacement = smartReplace?.replace(key) ?: return null
        return catalog.streamUri(replacement.key, quality)
    }

    fun invalidate(key: TrackKey) {
        synchronized(entries) { entries.remove(key.value) }
    }

    companion object {
        val DEFAULT_TTL: Duration = Duration.ofMinutes(20)
    }
}
