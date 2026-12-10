package com.lumen.music.data.source.lrclib

import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.LrcParser
import okhttp3.Interceptor
import okhttp3.Response

class LrclibLyricsProvider(
    private val api: LrclibApi,
) {
    suspend fun lyrics(track: Track): Lyrics? {
        if (track.title.isBlank() || track.artist.name.isBlank()) return null
        val response =
            api.get(
                trackName = track.title,
                artistName = track.artist.name,
                albumName = track.album?.title?.takeIf { it.isNotBlank() },
                durationSeconds = (track.durationMs / MS_PER_SECOND).takeIf { it > 0 },
            )
        val body = response.body()
        if (!response.isSuccessful || body == null || body.instrumental) return null
        return body.syncedLyrics?.let { LrcParser.parseSynced(it, PROVIDER) }
            ?: body.plainLyrics?.let { LrcParser.parsePlain(it, PROVIDER) }
    }

    companion object {
        const val PROVIDER = "LRCLIB"
        private const val MS_PER_SECOND = 1000L
    }
}

class UserAgentInterceptor(
    private val userAgent: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain
                .request()
                .newBuilder()
                .header("User-Agent", userAgent)
                .build(),
        )
}
