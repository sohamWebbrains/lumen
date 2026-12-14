package com.lumen.music.playback

import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import java.net.URLDecoder
import java.net.URLEncoder

object LumenUri {
    const val SCHEME = "lumen"
    private const val TRACK_SEGMENT = "track"
    private const val PREFIX = "$SCHEME://"
    private const val PART_COUNT = 3
    private const val QUALITY_PARAM = "q"
    private const val DOWNLOAD_PARAM = "dl"
    private const val QUALITY_SEPARATOR = "@"

    fun forTrack(key: TrackKey): String {
        val source = key.source?.keyPrefix ?: SourceId.LOCAL.keyPrefix
        return "$PREFIX$source/$TRACK_SEGMENT/${URLEncoder.encode(key.rawId, Charsets.UTF_8.name())}"
    }

    fun forDownload(
        key: TrackKey,
        quality: AudioQuality,
    ): String = "${forTrack(key)}?$QUALITY_PARAM=${quality.name}&$DOWNLOAD_PARAM=1"

    fun withQuality(
        uri: String,
        quality: AudioQuality,
    ): String = if (parse(uri) == null || '?' in uri) uri else "$uri?$QUALITY_PARAM=${quality.name}"

    fun request(uri: String?): StreamRequest? {
        val key = parse(uri) ?: return null
        val params =
            uri
                .orEmpty()
                .substringAfter('?', "")
                .split('&')
                .associate { it.substringBefore('=') to it.substringAfter('=', "") }
        val quality = AudioQuality.entries.firstOrNull { it.name == params[QUALITY_PARAM] }
        return StreamRequest(key, quality, download = params[DOWNLOAD_PARAM] == "1")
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
    ): String {
        val request = request(uri) ?: return fallbackKey ?: uri
        val quality = request.quality
        return if (quality == null || request.download) request.key.value else "${request.key.value}$QUALITY_SEPARATOR${quality.name}"
    }
}
