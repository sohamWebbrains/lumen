package com.lumen.music.data.source.audius

import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSource.Companion.PAGE_SIZE
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.net.URLEncoder
import java.time.Clock
import java.time.LocalDate

class AudiusMusicSource(
    private val api: AudiusApi,
    private val hostProvider: AudiusHostProvider,
    private val appName: String,
    private val clock: Clock,
) : MusicSource {
    override val id: SourceId = SourceId.AUDIUS

    override suspend fun search(
        query: String,
        page: Int,
    ): List<Track> = AudiusMapper.tracks(api.searchTracks(query, offset(page), PAGE_SIZE).data)

    override suspend fun trending(page: Int): List<Track> = AudiusMapper.tracks(api.trending(offset = offset(page), limit = PAGE_SIZE).data)

    override suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track> {
        val audiusGenre = genre.audiusGenre ?: return emptyList()
        return AudiusMapper.tracks(api.trending(genre = audiusGenre, offset = offset(page), limit = PAGE_SIZE).data)
    }

    override suspend fun freshFinds(page: Int): List<Track> =
        AudiusMapper.tracks(api.undergroundTrending(offset = offset(page), limit = PAGE_SIZE).data)

    override suspend fun newReleases(
        genres: List<Genre>,
        page: Int,
    ): List<Track> {
        val names = genres.mapNotNull { it.audiusGenre }.take(MAX_RELEASE_GENRES).ifEmpty { listOf(null) }
        val cutoff = LocalDate.now(clock).minusDays(NEW_RELEASE_DAYS)
        val pool =
            coroutineScope {
                names
                    .map { name -> async { api.trending(genre = name, time = AudiusApi.TIME_WEEK, offset = 0, limit = RELEASE_POOL).data } }
                    .flatMap { AudiusMapper.tracks(it.await()) }
            }
        return pool
            .filter { track -> track.releaseDate?.let { !it.isBefore(cutoff) } ?: false }
            .distinctBy { it.key }
            .sortedByDescending { it.releaseDate }
            .drop(offset(page))
            .take(PAGE_SIZE)
    }

    override suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> = AudiusMapper.artists(api.searchUsers(query, offset(page), PAGE_SIZE).data)

    override suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> {
        val result = api.autocomplete(query, offset(page), PAGE_SIZE).data ?: return emptyList()
        return AudiusMapper.visible(result.albums).filter { it.isAlbum }.map(AudiusMapper::album)
    }

    override suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> =
        AudiusMapper
            .visible(api.searchPlaylists(query, offset(page), PAGE_SIZE).data)
            .filterNot { it.isAlbum }
            .map(AudiusMapper::playlist)

    override suspend fun popularArtists(
        genre: Genre?,
        page: Int,
    ): List<Artist> {
        val tracks =
            api
                .trending(genre = genre?.audiusGenre, offset = offset(page) * ARTIST_POOL_FACTOR, limit = PAGE_SIZE * ARTIST_POOL_FACTOR)
                .data
                .orEmpty()
        return AudiusMapper.artists(tracks.mapNotNull { it.user }).distinctBy { it.key }.take(PAGE_SIZE)
    }

    override suspend fun track(id: String): Track? =
        notFoundAsNull { api.track(id).data }
            ?.takeIf { with(AudiusMapper) { it.isPlayable() } }
            ?.let(AudiusMapper::track)

    override suspend fun artist(id: String): Artist? = notFoundAsNull { api.user(id).data }?.let(AudiusMapper::artist)

    override suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track> = AudiusMapper.tracks(api.userTracks(id, AudiusApi.SORT_PLAYS, offset(page), PAGE_SIZE).data)

    override suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> = AudiusMapper.visible(api.userAlbums(id, offset(page), PAGE_SIZE).data).map(AudiusMapper::album)

    override suspend fun artistSingles(
        id: String,
        page: Int,
    ): List<Track> = AudiusMapper.tracks(api.userTracks(id, AudiusApi.SORT_DATE, offset(page), PAGE_SIZE).data)

    override suspend fun relatedArtists(id: String): List<Artist> = AudiusMapper.artists(api.relatedUsers(id, PAGE_SIZE).data)

    override suspend fun album(id: String): Album? {
        val dto = notFoundAsNull { api.playlist(id).data?.firstOrNull() } ?: return null
        return AudiusMapper.album(dto.copy(tracks = dto.tracks.ifEmpty { api.playlistTracks(id).data.orEmpty() }))
    }

    override suspend fun playlist(id: String): Playlist? {
        val dto = notFoundAsNull { api.playlist(id).data?.firstOrNull() } ?: return null
        return AudiusMapper.playlist(dto.copy(tracks = dto.tracks.ifEmpty { api.playlistTracks(id).data.orEmpty() }))
    }

    override suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String {
        val encodedId = URLEncoder.encode(track.key.rawId, Charsets.UTF_8.name())
        val encodedApp = URLEncoder.encode(appName, Charsets.UTF_8.name())
        return "${hostProvider.currentHost()}/v1/tracks/$encodedId/stream?${AudiusAppNameInterceptor.APP_NAME}=$encodedApp"
    }

    private fun offset(page: Int): Int = page.coerceAtLeast(0) * PAGE_SIZE

    private suspend fun <T> notFoundAsNull(block: suspend () -> T?): T? =
        try {
            block()
        } catch (error: HttpException) {
            if (error.code() == NOT_FOUND || error.code() == BAD_REQUEST) null else throw error
        }

    private companion object {
        const val MAX_RELEASE_GENRES = 3
        const val NEW_RELEASE_DAYS = 45L
        const val RELEASE_POOL = 50
        const val ARTIST_POOL_FACTOR = 2
        const val NOT_FOUND = 404
        const val BAD_REQUEST = 400
    }
}
