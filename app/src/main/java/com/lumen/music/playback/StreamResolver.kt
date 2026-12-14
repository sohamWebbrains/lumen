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

data class StreamRequest(
    val key: TrackKey,
    val quality: AudioQuality? = null,
    val download: Boolean = false,
)

fun interface StreamResolver {
    suspend fun resolve(
        request: StreamRequest,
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

    private val entries = mutableMapOf<StreamRequest, Entry>()

    @Suppress("ThrowsCount")
    override suspend fun resolve(
        request: StreamRequest,
        forceRefresh: Boolean,
    ): String {
        val key = request.key
        val now = clock.millis()
        if (!forceRefresh) {
            synchronized(entries) { entries[request] }
                ?.takeIf { now - it.resolvedAtMs < ttl.toMillis() }
                ?.let { return it.url }
        }
        val quality = request.quality ?: preferences.current().streamQuality
        val alias = smartReplace?.aliasFor(key)
        val direct =
            try {
                uriOf(alias ?: key, quality, request.download)
            } catch (blocked: SourceDisabledException) {
                replaced(request, alias, quality) ?: throw blocked
            } catch (blocked: RegionBlockedException) {
                replaced(request, alias, quality) ?: throw blocked
            }
        val url = direct ?: replaced(request, alias, quality) ?: throw StreamUnavailableException(key)
        synchronized(entries) { entries[request] = Entry(url, now) }
        return url
    }

    private suspend fun replaced(
        request: StreamRequest,
        alias: TrackKey?,
        quality: AudioQuality,
    ): String? {
        if (alias != null) return null
        val replacement = smartReplace?.replace(request.key, announce = !request.download) ?: return null
        return uriOf(replacement.key, quality, request.download)
    }

    private suspend fun uriOf(
        key: TrackKey,
        quality: AudioQuality,
        download: Boolean,
    ): String? = if (download) catalog.downloadUri(key, quality) else catalog.streamUri(key, quality)

    fun invalidate(key: TrackKey) {
        synchronized(entries) { entries.keys.removeAll { it.key == key } }
    }

    companion object {
        val DEFAULT_TTL: Duration = Duration.ofMinutes(20)
    }
}
