package com.lumen.music.testutil

import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.source.MusicSource
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.text.TextNormalizer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class FakeConnectivity(
    online: Boolean = true,
) : ConnectivityObserver {
    override val isOnline = MutableStateFlow(online)
}

class MutableClock(
    var instant: Instant = Instant.parse("2026-12-10T08:00:00Z"),
    private val zone: ZoneId = ZoneOffset.UTC,
) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)

    override fun instant(): Instant = instant

    fun advanceMillis(millis: Long) {
        instant = instant.plusMillis(millis)
    }
}

fun testTrack(
    source: SourceId,
    id: String,
    title: String = "Track $id",
    artist: String = "Artist $id",
    genre: String? = null,
    durationMs: Long = 180_000,
): Track =
    Track(
        key = TrackKey.of(source, id),
        source = source,
        title = title,
        artist = ArtistRef(ContentKey.of(source, "artist-$artist"), artist),
        album = null,
        durationMs = durationMs,
        artwork = Artwork("https://img/$id/s", "https://img/$id/m", "https://img/$id/l"),
        genre = genre,
        playCount = null,
        license = null,
        shareUrl = null,
    )

fun testPlaylist(
    source: SourceId,
    id: String,
    title: String = "Playlist $id",
    owner: String? = "Owner $id",
    trackCount: Int = 12,
    description: String? = null,
): Playlist =
    Playlist(ContentKey.of(source, id), source, title, owner, Artwork.single("https://img/$id"), description, emptyList(), trackCount)

fun testAlbum(
    source: SourceId,
    id: String,
    title: String = "Album $id",
    artist: String = "Artist $id",
): Album =
    Album(
        ContentKey.of(source, id),
        source,
        title,
        ArtistRef(ContentKey.of(source, "artist-$artist"), artist),
        Artwork.None,
        null,
        emptyList(),
    )

fun testArtist(
    source: SourceId,
    id: String,
    name: String = "Artist $id",
): Artist = Artist(ContentKey.of(source, id), source, name, Artwork.single("https://img/$id"), null, null, null)

class FakeMusicSource(
    override val id: SourceId,
    var tracks: List<Track> = emptyList(),
    var artists: List<Artist> = emptyList(),
    var failure: Throwable? = null,
    var lyrics: Lyrics? = null,
    private val pageSize: Int = MusicSource.PAGE_SIZE,
    var fresh: List<Track> = emptyList(),
    var failingCalls: Set<String> = emptySet(),
    var albums: List<Album> = emptyList(),
    var playlists: List<Playlist> = emptyList(),
    var filterByQuery: Boolean = false,
    var searchDelayMs: Long = 0,
    var singles: List<Track> = emptyList(),
) : MusicSource {
    val calls = mutableListOf<String>()
    var genreGate: CompletableDeferred<Unit>? = null
    val queries = mutableListOf<String>()

    private fun matches(
        query: String,
        vararg fields: String,
    ): Boolean {
        if (!filterByQuery) return true
        val needle = TextNormalizer.normalize(query)
        return fields.any { TextNormalizer.normalize(it).contains(needle) }
    }

    private fun <T> guard(
        name: String,
        block: () -> T,
    ): T {
        calls += name
        failure?.let { throw it }
        if (failingCalls.any { name.startsWith(it) }) throw SourceDownException()
        return block()
    }

    private fun <T> List<T>.page(page: Int) = drop(page * pageSize).take(pageSize)

    override suspend fun search(
        query: String,
        page: Int,
    ): List<Track> {
        queries += query
        if (searchDelayMs > 0) delay(searchDelayMs)
        return guard("search:$page") { tracks.filter { matches(query, it.title, it.artist.name) }.page(page) }
    }

    override suspend fun trending(page: Int): List<Track> = guard("trending:$page") { tracks.page(page) }

    override suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track> {
        val result = runCatching { guard("trendingByGenre:${genre.id}") { tracks.filter { it.genre == genre.title }.page(page) } }
        genreGate?.await()
        return result.getOrThrow()
    }

    override suspend fun freshFinds(page: Int): List<Track> = guard("freshFinds:$page") { fresh.page(page) }

    override suspend fun newReleases(
        genres: List<Genre>,
        page: Int,
    ): List<Track> = guard("newReleases:$page") { fresh.page(page) }

    override suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> = guard("searchArtists:$page") { artists.filter { matches(query, it.name) }.page(page) }

    override suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> = guard("searchAlbums:$page") { albums.filter { matches(query, it.title, it.artist.name) }.page(page) }

    override suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> =
        guard(
            "searchPlaylists:$page",
        ) { playlists.filter { matches(query, it.title, it.owner.orEmpty(), it.description.orEmpty()) }.page(page) }

    override suspend fun popularArtists(
        genre: Genre?,
        page: Int,
    ): List<Artist> = guard("popularArtists:${genre?.id}") { artists }

    override suspend fun track(id: String): Track? = guard("track:$id") { tracks.firstOrNull { it.key.rawId == id } }

    override suspend fun artist(id: String): Artist? = guard("artist:$id") { artists.firstOrNull { ContentKey.rawIdOf(it.key) == id } }

    override suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track> = guard("artistTracks:$id") { tracks.page(page) }

    override suspend fun album(id: String): Album? = guard("album:$id") { albums.firstOrNull { ContentKey.rawIdOf(it.key) == id } }

    override suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> = guard("artistAlbums:$id") { albums.filter { ContentKey.rawIdOf(it.artist.key) == id }.page(page) }

    override suspend fun artistSingles(
        id: String,
        page: Int,
    ): List<Track> = guard("artistSingles:$id") { singles.page(page) }

    override suspend fun relatedArtists(id: String): List<Artist> =
        guard("relatedArtists:$id") { artists.filterNot { ContentKey.rawIdOf(it.key) == id } }

    override suspend fun playlist(id: String): Playlist? =
        guard("playlist:$id") { playlists.firstOrNull { ContentKey.rawIdOf(it.key) == id } }

    override suspend fun lyrics(track: Track): Lyrics? = guard("lyrics:${track.key}") { lyrics }

    override suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String = guard("stream:${track.key}") { "https://stream/${track.key.rawId}?q=$quality" }
}

class SourceDownException : IOException("source down")
