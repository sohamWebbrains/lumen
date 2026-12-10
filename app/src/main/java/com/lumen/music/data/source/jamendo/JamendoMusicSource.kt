package com.lumen.music.data.source.jamendo

import com.lumen.music.data.network.SourceApiException
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSource.Companion.PAGE_SIZE
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.LrcParser
import java.time.Clock
import java.time.LocalDate

class JamendoMusicSource(
    private val api: JamendoApi,
    private val clock: Clock,
) : MusicSource {
    override val id: SourceId = SourceId.JAMENDO

    override suspend fun search(
        query: String,
        page: Int,
    ): List<Track> = JamendoMapper.tracks(api.tracks(search = query, limit = PAGE_SIZE, offset = offset(page)).checked())

    override suspend fun trending(page: Int): List<Track> =
        JamendoMapper.tracks(api.tracks(order = JamendoApi.ORDER_POPULARITY_WEEK, limit = PAGE_SIZE, offset = offset(page)).checked())

    override suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track> {
        if (genre.jamendoTags.isEmpty()) return emptyList()
        val (tags, fuzzy) = tagParams(genre.jamendoTags)
        return JamendoMapper.tracks(
            api
                .tracks(
                    tags = tags,
                    fuzzyTags = fuzzy,
                    order = JamendoApi.ORDER_POPULARITY_WEEK,
                    limit = PAGE_SIZE,
                    offset = offset(page),
                ).checked(),
        )
    }

    override suspend fun freshFinds(page: Int): List<Track> {
        val today = LocalDate.now(clock)
        val range = "${today.minusDays(FRESH_DAYS)}_$today"
        return JamendoMapper.tracks(
            api
                .tracks(
                    order = JamendoApi.ORDER_POPULARITY_WEEK,
                    dateBetween = range,
                    limit = PAGE_SIZE,
                    offset = offset(page),
                ).checked(),
        )
    }

    override suspend fun newReleases(
        genres: List<Genre>,
        page: Int,
    ): List<Track> {
        val tags = genres.flatMap { it.jamendoTags }.distinct()
        return JamendoMapper.tracks(
            api
                .tracks(
                    fuzzyTags = tags.takeIf { it.isNotEmpty() }?.joinToString(" "),
                    order = JamendoApi.ORDER_RELEASE_DESC,
                    limit = PAGE_SIZE,
                    offset = offset(page),
                ).checked(),
        )
    }

    override suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> =
        api
            .artists(nameSearch = query, order = JamendoApi.ORDER_POPULARITY_TOTAL, limit = PAGE_SIZE, offset = offset(page))
            .checked()
            .map(JamendoMapper::artist)

    override suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> =
        api
            .albums(nameSearch = query, order = JamendoApi.ORDER_POPULARITY_TOTAL, limit = PAGE_SIZE, offset = offset(page))
            .checked()
            .map(JamendoMapper::album)

    override suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> =
        api
            .playlists(nameSearch = query, limit = PAGE_SIZE, offset = offset(page))
            .checked()
            .map(JamendoMapper::playlist)

    override suspend fun popularArtists(
        genre: Genre?,
        page: Int,
    ): List<Artist> {
        if (genre == null || genre.jamendoTags.isEmpty()) {
            return api
                .artists(order = JamendoApi.ORDER_POPULARITY_WEEK, limit = PAGE_SIZE, offset = offset(page))
                .checked()
                .map(JamendoMapper::artist)
        }
        val (tags, fuzzy) = tagParams(genre.jamendoTags)
        val pool =
            api
                .tracks(
                    tags = tags,
                    fuzzyTags = fuzzy,
                    order = JamendoApi.ORDER_POPULARITY_WEEK,
                    include = null,
                    audioFormat = null,
                    limit = PAGE_SIZE * ARTIST_POOL_FACTOR,
                    offset = offset(page) * ARTIST_POOL_FACTOR,
                ).checked()
        val ids =
            pool
                .map { it.artistId }
                .filter { it.isNotBlank() }
                .distinct()
                .take(PAGE_SIZE)
        if (ids.isEmpty()) return emptyList()
        val byId = api.artists(id = ids.joinToString(" "), limit = ids.size).checked().associateBy { it.id }
        return ids.mapNotNull { byId[it] }.map(JamendoMapper::artist)
    }

    override suspend fun track(id: String): Track? =
        api
            .tracks(id = id, limit = 1)
            .checked()
            .firstOrNull()
            ?.let { JamendoMapper.track(it) }

    override suspend fun artist(id: String): Artist? =
        api
            .artists(id = id, limit = 1)
            .checked()
            .firstOrNull()
            ?.let(JamendoMapper::artist)

    override suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track> =
        JamendoMapper.tracks(
            api.tracks(artistId = id, order = JamendoApi.ORDER_POPULARITY_TOTAL, limit = PAGE_SIZE, offset = offset(page)).checked(),
        )

    override suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> =
        api
            .albums(artistId = id, order = JamendoApi.ORDER_RELEASE_DESC, limit = PAGE_SIZE, offset = offset(page))
            .checked()
            .map(JamendoMapper::album)

    override suspend fun artistSingles(
        id: String,
        page: Int,
    ): List<Track> =
        JamendoMapper.tracks(
            api
                .tracks(
                    artistId = id,
                    type = JamendoApi.TYPE_SINGLE,
                    order = JamendoApi.ORDER_RELEASE_DESC,
                    limit = PAGE_SIZE,
                    offset = offset(page),
                ).checked(),
        )

    override suspend fun album(id: String): Album? =
        api
            .albumTracks(id = id)
            .checked()
            .firstOrNull()
            ?.let(JamendoMapper::album)

    override suspend fun playlist(id: String): Playlist? =
        api
            .playlistTracks(id = id)
            .checked()
            .firstOrNull()
            ?.let(JamendoMapper::playlist)

    override suspend fun lyrics(track: Track): Lyrics? {
        val text =
            api
                .tracks(id = track.key.rawId, include = JamendoApi.INCLUDE_LYRICS, audioFormat = null, limit = 1)
                .checked()
                .firstOrNull()
                ?.lyrics
        if (text.isNullOrBlank()) return null
        return LrcParser.parseSynced(text, PROVIDER) ?: LrcParser.parsePlain(text, PROVIDER)
    }

    override suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String? =
        api
            .tracks(id = track.key.rawId, include = null, audioFormat = streamFormat(quality), limit = 1)
            .checked()
            .firstOrNull()
            ?.audio
            ?.takeIf { it.isNotBlank() }

    private fun <T> JamendoEnvelope<T>.checked(): List<T> {
        if (!headers.status.equals(STATUS_SUCCESS, ignoreCase = true)) {
            throw SourceApiException(SourceId.JAMENDO, headers.code, headers.errorMessage.ifBlank { headers.status })
        }
        return results
    }

    private fun tagParams(tags: List<String>): Pair<String?, String?> =
        if (tags.size == 1) tags.first() to null else null to tags.joinToString(" ")

    private fun offset(page: Int): Int = page.coerceAtLeast(0) * PAGE_SIZE

    companion object {
        const val PROVIDER = "Jamendo"
        private const val STATUS_SUCCESS = "success"
        private const val FRESH_DAYS = 120L
        private const val ARTIST_POOL_FACTOR = 3

        fun streamFormat(quality: AudioQuality): String =
            when (quality) {
                AudioQuality.Low, AudioQuality.Normal -> JamendoApi.FORMAT_LOW
                AudioQuality.High, AudioQuality.VeryHigh -> JamendoApi.FORMAT_STREAM
            }
    }
}
