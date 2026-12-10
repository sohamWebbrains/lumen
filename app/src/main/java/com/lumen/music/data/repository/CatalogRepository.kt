package com.lumen.music.data.repository

import com.lumen.music.data.local.db.HiddenTrackDao
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.CatalogResult
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.text.TextNormalizer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Clock

@Suppress("TooManyFunctions")
class CatalogRepository(
    private val registry: MusicSourceRegistry,
    private val trackDao: TrackDao,
    private val hiddenTrackDao: HiddenTrackDao,
    private val connectivity: ConnectivityObserver,
    private val clock: Clock,
) {
    suspend fun trending(page: Int = 0): CatalogResult<Track> = mergeTracks { trending(page) }

    suspend fun trendingByGenre(
        genre: Genre,
        page: Int = 0,
    ): CatalogResult<Track> = mergeTracks { trendingByGenre(genre, page) }

    suspend fun freshFinds(page: Int = 0): CatalogResult<Track> = mergeTracks { freshFinds(page) }

    suspend fun newReleases(
        genres: List<Genre>,
        page: Int = 0,
    ): CatalogResult<Track> = mergeTracks { newReleases(genres, page) }

    suspend fun popularArtists(genres: List<Genre>): CatalogResult<Artist> {
        val targets: List<Genre?> = genres.ifEmpty { listOf(null) }
        val result =
            merge { source ->
                coroutineScope { targets.map { genre -> async { source.popularArtists(genre, 0) } }.awaitAll().flatten() }
            }
        return result.copy(items = result.items.distinctBy { TextNormalizer.normalize(it.name) })
    }

    suspend fun searchArtists(query: String): CatalogResult<Artist> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return CatalogResult(emptyList())
        val result = merge { source -> source.searchArtists(trimmed, 0) }
        return result.copy(items = result.items.distinctBy { TextNormalizer.normalize(it.name) })
    }

    suspend fun searchPlaylists(query: String): CatalogResult<Playlist> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return CatalogResult(emptyList())
        val result = merge { source -> source.searchPlaylists(trimmed, 0) }
        return result.copy(items = result.items.distinctBy { it.key })
    }

    suspend fun track(key: TrackKey): Track? {
        val cached = trackDao.get(key.value)?.toDomain()
        val source = registry.forKey(key.value)?.takeIf { connectivity.isOnline.value }
        val fresh = source?.let { catching { it.track(key.rawId) }.getOrNull() }
        if (fresh != null) remember(listOf(fresh))
        return fresh ?: cached
    }

    suspend fun artist(key: String): Artist? = single(key) { artist(it) }

    suspend fun artistTracks(
        key: String,
        page: Int = 0,
    ): CatalogResult<Track> = singleList(key) { artistTracks(it, page) }.filterHidden()

    suspend fun artistSingles(
        key: String,
        page: Int = 0,
    ): CatalogResult<Track> = singleList(key) { artistSingles(it, page) }.filterHidden()

    suspend fun artistAlbums(
        key: String,
        page: Int = 0,
    ): CatalogResult<Album> = singleList(key) { artistAlbums(it, page) }

    suspend fun relatedArtists(key: String): CatalogResult<Artist> = singleList(key) { relatedArtists(it) }

    suspend fun album(key: String): Album? = single(key) { album(it) }

    suspend fun playlist(key: String): Playlist? = single(key) { playlist(it) }

    suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String? {
        val source = registry.forKey(track.key.value) ?: return null
        return source.streamUri(track, quality)
    }

    suspend fun streamUri(
        key: TrackKey,
        quality: AudioQuality,
    ): String? {
        val source = registry.forKey(key.value) ?: return null
        val track = trackDao.get(key.value)?.toDomain() ?: placeholder(key)
        return source.streamUri(track, quality)
    }

    suspend fun remember(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val now = clock.millis()
        trackDao.upsert(tracks.distinctBy { it.key }.map { it.toEntity(now) })
    }

    private suspend fun mergeTracks(block: suspend MusicSource.() -> List<Track>): CatalogResult<Track> {
        val result = merge { it.block() }
        return result.copy(items = dedupTracks(result.items)).filterHidden()
    }

    private suspend fun <T> merge(block: suspend (MusicSource) -> List<T>): CatalogResult<T> {
        if (!connectivity.isOnline.value) return CatalogResult.offline()
        val sources = registry.active()
        val outcomes =
            coroutineScope {
                sources.map { source -> async { source.id to catching { block(source) } } }.awaitAll()
            }
        val failed = outcomes.filter { it.second.isFailure }.map { it.first }.toSet()
        val items = outcomes.flatMap { it.second.getOrDefault(emptyList()) }
        return CatalogResult(items = items, failedSources = failed)
    }

    private suspend fun <T> single(
        key: String,
        block: suspend MusicSource.(String) -> T?,
    ): T? {
        if (!connectivity.isOnline.value) throw OfflineException()
        val source = registry.forKey(key) ?: return null
        return source.block(ContentKey.rawIdOf(key))
    }

    private suspend fun <T> singleList(
        key: String,
        block: suspend MusicSource.(String) -> List<T>,
    ): CatalogResult<T> {
        if (!connectivity.isOnline.value) return CatalogResult.offline()
        val source = registry.forKey(key) ?: return CatalogResult(emptyList())
        val outcome = catching { source.block(ContentKey.rawIdOf(key)) }
        return CatalogResult(
            items = outcome.getOrDefault(emptyList()),
            failedSources = if (outcome.isFailure) setOf(ContentKey.sourceOf(key) ?: SourceId.LOCAL) else emptySet(),
        )
    }

    private suspend fun CatalogResult<Track>.filterHidden(): CatalogResult<Track> {
        val hidden = hiddenTrackDao.keys().toSet()
        return if (hidden.isEmpty()) this else copy(items = items.filterNot { it.key.value in hidden })
    }

    private fun placeholder(key: TrackKey): Track =
        Track(
            key = key,
            source = key.source ?: SourceId.LOCAL,
            title = "",
            artist = ArtistRef(ContentKey.of(key.source ?: SourceId.LOCAL, ""), ""),
            album = null,
            durationMs = 0,
            artwork = Artwork.None,
            genre = null,
            playCount = null,
            license = null,
            shareUrl = null,
        )

    companion object {
        fun dedupTracks(tracks: List<Track>): List<Track> {
            val seenKeys = HashSet<String>()
            val seenSignatures = HashSet<String>()
            return tracks.filter { track ->
                val signature = TextNormalizer.dedupKey(track.title, track.artist.name)
                val fresh = seenKeys.add(track.key.value) && seenSignatures.add(signature)
                fresh
            }
        }
    }
}
