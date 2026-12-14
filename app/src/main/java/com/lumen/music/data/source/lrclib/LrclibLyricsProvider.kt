package com.lumen.music.data.source.lrclib

import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.text.LrcParser
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.domain.usecase.TrackMatchScorer
import okhttp3.Interceptor
import okhttp3.Response

data class LyricsCandidate(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val synced: Boolean,
    val instrumental: Boolean,
)

class LrclibLyricsProvider(
    private val api: LrclibApi,
) {
    suspend fun lyrics(track: Track): Lyrics? = exact(track)?.let(::toLyrics)

    suspend fun exact(track: Track): LrclibLyricsDto? {
        if (track.title.isBlank() || track.artist.name.isBlank()) return null
        val response =
            api.get(
                trackName = track.title,
                artistName = track.artist.name,
                albumName = track.album?.title?.takeIf { it.isNotBlank() },
                durationSeconds = (track.durationMs / MS_PER_SECOND).takeIf { it > 0 },
            )
        val body = response.body()
        return if (!response.isSuccessful || body == null || body.instrumental) null else body
    }

    @Suppress("ReturnCount")
    suspend fun searchSynced(track: Track): Lyrics? {
        if (track.title.isBlank()) return null
        val response =
            api.search(
                trackName =
                    TrackMatchScorer.cleanTitle(track.title).ifBlank {
                        track.title
                    },
                artistName = track.artist.name.ifBlank { null },
            )
        val candidates = response.body().orEmpty().filter { !it.instrumental && !it.syncedLyrics.isNullOrBlank() }
        if (!response.isSuccessful || candidates.isEmpty()) return null
        val target = MatchTarget.of(track)
        val best =
            candidates
                .map { it to TrackMatchScorer.score(target, asTrack(it)) }
                .filter { it.second >= TrackMatchScorer.THRESHOLD }
                .maxByOrNull { it.second }
                ?.first ?: return null
        return toLyrics(best)
    }

    suspend fun search(query: String): List<LyricsCandidate> {
        if (query.isBlank()) return emptyList()
        val response = api.search(query = query.trim())
        if (!response.isSuccessful) return emptyList()
        return response
            .body()
            .orEmpty()
            .filter { it.id > 0 }
            .map {
                LyricsCandidate(
                    id = it.id,
                    title = it.trackName.orEmpty(),
                    artist = it.artistName.orEmpty(),
                    album = it.albumName,
                    durationMs = ((it.duration ?: 0.0) * MS_PER_SECOND).toLong(),
                    synced = !it.syncedLyrics.isNullOrBlank(),
                    instrumental = it.instrumental,
                )
            }.sortedByDescending { it.synced }
    }

    suspend fun byId(id: Long): Lyrics? {
        val response = api.byId(id)
        val body = response.body()
        if (!response.isSuccessful || body == null || body.instrumental) return null
        return toLyrics(body)
    }

    private fun asTrack(dto: LrclibLyricsDto): Track =
        Track(
            key = TrackKey.of(SourceId.FIXTURE, "lrclib-${dto.id}"),
            source = SourceId.FIXTURE,
            title = dto.trackName.orEmpty(),
            artist = ArtistRef("", dto.artistName.orEmpty()),
            album = null,
            durationMs = ((dto.duration ?: 0.0) * MS_PER_SECOND).toLong(),
            artwork = Artwork.None,
            genre = null,
            playCount = null,
            license = null,
            shareUrl = null,
        )

    companion object {
        const val PROVIDER = "LRCLIB"
        private const val MS_PER_SECOND = 1000L

        fun toLyrics(dto: LrclibLyricsDto): Lyrics? =
            dto.syncedLyrics?.takeIf { it.isNotBlank() }?.let { LrcParser.parseSynced(it, PROVIDER) }
                ?: dto.plainLyrics?.takeIf { it.isNotBlank() }?.let { LrcParser.parsePlain(it, PROVIDER) }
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
