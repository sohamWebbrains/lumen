package com.lumen.music.data.repository

import com.lumen.music.data.local.db.HiddenTrackDao
import com.lumen.music.data.local.db.TrackDao
import com.lumen.music.data.local.db.toDomain
import com.lumen.music.data.local.db.toEntity
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.network.SourceDisabledException
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceHealth
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.CatalogResult
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceFailure
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.text.TextNormalizer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

@Suppress("TooManyFunctions")
class CatalogRepository(
    private val registry: MusicSourceRegistry,
    private val trackDao: TrackDao,
    private val hiddenTrackDao: HiddenTrackDao,
    private val connectivity: ConnectivityObserver,
    private val clock: Clock,
    private val health: SourceHealth? = null,
) {
    private val pages = RecentPages(clock)

    suspend fun trending(page: Int = 0): CatalogResult<Track> = mergeTracks { trending(page) }

    fun trendingAsItArrives(): Flow<CatalogResult<Track>> = mergeTracksAsTheyArrive { trending(0) }

    fun newReleasesAsTheyArrive(genres: List<Genre>): Flow<CatalogResult<Track>> = mergeTracksAsTheyArrive { newReleases(genres, 0) }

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

    suspend fun artist(key: String): Artist? = single("artist", key) { artist(it) }

    suspend fun artistTracks(
        key: String,
        page: Int = 0,
    ): CatalogResult<Track> = singleList("artistTracks$page", key) { artistTracks(it, page) }.filterHidden()

    suspend fun artistSingles(
        key: String,
        page: Int = 0,
        fresh: Boolean = false,
    ): CatalogResult<Track> = singleList("artistSingles$page", key, fresh) { artistSingles(it, page) }.filterHidden()

    suspend fun artistAlbums(
        key: String,
        page: Int = 0,
        fresh: Boolean = false,
    ): CatalogResult<Album> = singleList("artistAlbums$page", key, fresh) { artistAlbums(it, page) }

    suspend fun relatedArtists(key: String): CatalogResult<Artist> = singleList("relatedArtists", key) { relatedArtists(it) }

    suspend fun album(key: String): Album? = single("album", key) { album(it) }

    suspend fun playlist(
        key: String,
        fresh: Boolean = false,
    ): Playlist? = single("playlist", key, fresh) { playlist(it) }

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
    ): String? = audioUri(key) { track -> streamUri(track, quality) }

    suspend fun downloadUri(
        key: TrackKey,
        quality: AudioQuality,
    ): String? = audioUri(key) { track -> downloadUri(track, quality) }

    private suspend fun audioUri(
        key: TrackKey,
        block: suspend MusicSource.(Track) -> String?,
    ): String? {
        val source = registry.forKey(key.value) ?: return null
        if (!registry.isEnabled(source.id)) throw SourceDisabledException(source.id)
        val track = trackDao.get(key.value)?.toDomain() ?: placeholder(key)
        return tracked(source) { source.block(track) }
    }

    fun isEnabled(source: SourceId): Boolean = registry.isEnabled(source)

    fun enabledSources(): List<SourceId> = registry.active().map { it.id }

    suspend fun homeShelves(): CatalogResult<HomeShelf> = merge { it.homeFeed() }

    fun homeShelvesAsTheyArrive(): Flow<CatalogResult<HomeShelf>> = mergeAsTheyArrive { it.homeFeed() }

    suspend fun charts(
        source: SourceId,
        region: String,
    ): List<Playlist> {
        val target = registry.active().firstOrNull { it.id == source } ?: return emptyList()
        if (!connectivity.isOnline.value) throw OfflineException()
        return tracked(target) { target.charts(region) }
    }

    suspend fun radio(seed: Track): List<Track> {
        if (!connectivity.isOnline.value) return emptyList()
        val source = registry.forKey(seed.key.value)?.takeIf { registry.isEnabled(it.id) } ?: return emptyList()
        val tracks = catching { tracked(source) { source.radio(seed) } }.getOrDefault(emptyList())
        return dedupTracks(tracks).filterNot { it.key == seed.key }.filterHiddenList()
    }

    fun canImport(url: String): Boolean = registry.importerFor(url) != null

    suspend fun importPlaylist(url: String): Playlist? {
        if (!connectivity.isOnline.value) throw OfflineException()
        val source = registry.importerFor(url) ?: return null
        return tracked(source) { source.importPlaylist(url) }?.also { remember(it.tracks) }
    }

    suspend fun searchTracks(
        query: String,
        sources: List<SourceId>,
    ): List<Track> {
        if (!connectivity.isOnline.value) return emptyList()
        val targets = registry.active().filter { it.id in sources }
        return coroutineScope {
            targets
                .map { source ->
                    async { catching { tracked(source) { source.search(query, 0) } }.getOrDefault(emptyList()) }
                }.awaitAll()
        }.flatten()
    }

    suspend fun withoutHidden(tracks: List<Track>): List<Track> = tracks.filterHiddenList()

    suspend fun remember(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val now = clock.millis()
        trackDao.upsert(tracks.distinctBy { it.key }.map { it.toEntity(now) })
    }

    private suspend fun mergeTracks(block: suspend MusicSource.() -> List<Track>): CatalogResult<Track> {
        val result = merge { it.block() }
        return result.copy(items = dedupTracks(result.items)).filterHidden()
    }

    private fun mergeTracksAsTheyArrive(block: suspend MusicSource.() -> List<Track>): Flow<CatalogResult<Track>> =
        mergeAsTheyArrive { it.block() }.map { it.copy(items = dedupTracks(it.items)).filterHidden() }

    private suspend fun <T> merge(block: suspend (MusicSource) -> List<T>): CatalogResult<T> = mergeAsTheyArrive(block).last()

    private fun <T> mergeAsTheyArrive(block: suspend (MusicSource) -> List<T>): Flow<CatalogResult<T>> =
        channelFlow {
            if (!connectivity.isOnline.value) {
                send(CatalogResult.offline())
                return@channelFlow
            }
            val sources = registry.active()
            if (sources.isEmpty()) send(CatalogResult(emptyList()))
            val answers = arrayOfNulls<Pair<SourceId, Result<List<T>>>>(sources.size)
            val lock = Mutex()
            sources.forEachIndexed { index, source ->
                launch {
                    val answer = source.id to catching { tracked(source) { block(source) } }
                    lock.withLock {
                        answers[index] = answer
                        val arrived = answers.filterNotNull()
                        val result = resultOf(arrived)
                        if (arrived.size == sources.size || result.items.isNotEmpty()) send(result)
                    }
                }
            }
        }

    private fun <T> resultOf(outcomes: List<Pair<SourceId, Result<List<T>>>>): CatalogResult<T> {
        val failed = outcomes.filter { it.second.isFailure }.map { it.first }.toSet()
        val failures =
            outcomes
                .mapNotNull { (id, result) -> result.exceptionOrNull()?.let { id to (SourceHealth.classify(it) ?: SourceFailure.Network) } }
                .toMap()
        val items = outcomes.flatMap { it.second.getOrDefault(emptyList()) }
        return CatalogResult(items = items, failedSources = failed, failures = failures)
    }

    private suspend fun <T> tracked(
        source: MusicSource,
        block: suspend () -> T,
    ): T {
        val outcome = catching { block() }
        outcome
            .onSuccess { health?.reportSuccess(source.id) }
            .onFailure { health?.reportFailure(source.id, it) }
        return outcome.getOrThrow()
    }

    private suspend fun <T> single(
        page: String,
        key: String,
        fresh: Boolean = false,
        block: suspend MusicSource.(String) -> T?,
    ): T? {
        if (!connectivity.isOnline.value) throw OfflineException()
        val source = registry.forKey(key) ?: return null
        return pages.remember("$page|$key", fresh) { tracked(source) { source.block(ContentKey.rawIdOf(key)) } }
    }

    private suspend fun <T> singleList(
        page: String,
        key: String,
        fresh: Boolean = false,
        block: suspend MusicSource.(String) -> List<T>,
    ): CatalogResult<T> {
        if (!connectivity.isOnline.value) return CatalogResult.offline()
        val source = registry.forKey(key) ?: return CatalogResult(emptyList())
        val outcome =
            catching {
                pages.remember<List<T>>("$page|$key", fresh, { it.isNotEmpty() }) {
                    tracked(source) { source.block(ContentKey.rawIdOf(key)) }
                }
            }
        return CatalogResult(
            items = outcome.getOrDefault(emptyList()),
            failedSources = if (outcome.isFailure) setOf(ContentKey.sourceOf(key) ?: SourceId.LOCAL) else emptySet(),
        )
    }

    private suspend fun CatalogResult<Track>.filterHidden(): CatalogResult<Track> {
        val hidden = hiddenTrackDao.keys().toSet()
        return if (hidden.isEmpty()) this else copy(items = items.filterNot { it.key.value in hidden })
    }

    private suspend fun List<Track>.filterHiddenList(): List<Track> {
        val hidden = hiddenTrackDao.keys().toSet()
        return if (hidden.isEmpty()) this else filterNot { it.key.value in hidden }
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
