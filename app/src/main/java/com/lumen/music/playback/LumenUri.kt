package com.lumen.music.playback

import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import java.net.URLDecoder
import java.net.URLEncoder

object LumenUri {
    const val SCHEME = "lumen"
    private const val TRACK_SEGMENT = "track"
    private const val PREFIX = "$SCHEME://"
    private const val PART_COUNT = 3

    fun forTrack(key: TrackKey): String {
        val source = key.source?.keyPrefix ?: SourceId.LOCAL.keyPrefix
        return "$PREFIX$source/$TRACK_SEGMENT/${URLEncoder.encode(key.rawId, Charsets.UTF_8.name())}"
    }

    fun parse(uri: String?): TrackKey? {
        if (uri == null || !uri.startsWith(PREFIX)) return null
        val parts = uri.removePrefix(PREFIX).substringBefore('?').split('/')
        val valid = parts.size == PART_COUNT && parts[1] == TRACK_SEGMENT && parts[2].isNotEmpty()
        val source = SourceId.fromKeyPrefix(parts[0])?.takeIf { valid }
        return source?.let { TrackKey.of(it, URLDecoder.decode(parts[2], Charsets.UTF_8.name())) }
    }

    fun cacheKey(
        uri: String,
        fallbackKey: String?,
    ): String = parse(uri)?.value ?: fallbackKey ?: uri
}
