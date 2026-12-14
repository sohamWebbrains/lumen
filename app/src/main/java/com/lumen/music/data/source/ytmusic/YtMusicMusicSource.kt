package com.lumen.music.data.source.ytmusic

import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSource.Companion.PAGE_SIZE
import com.lumen.music.data.source.youtube.YouTubeStreamResolver
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.text.LrcParser
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate

enum class YtSearchFilter(
    val params: String,
) {
    Songs("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    Videos("EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D"),
    Albums("EgWKAQIYAWoKEAkQBRAKEAMQBA%3D%3D"),
    Artists("EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D"),
    CommunityPlaylists("EgeKAQQoAEABagoQCRAFEAoQAxAE"),
    ;

    val decodedParams: String get() = java.net.URLDecoder.decode(params, Charsets.UTF_8.name())
}

@Suppress("TooManyFunctions")
class YtMusicMusicSource(
    private val client: InnerTubeClient,
    private val streams: YouTubeStreamResolver,
    private val includeMusicVideos: suspend () -> Boolean,
    private val country: suspend () -> String,
) : MusicSource {
    override val id: SourceId = SourceId.YTMUSIC

    private val continuations = BoundedCache<String, String>(CONTINUATION_CACHE)
    private val playlistCache = BoundedCache<String, List<Track>>(PLAYLIST_CACHE)

    override suspend fun search(
        query: String,
        page: Int,
    ): List<Track> {
        val videos = includeMusicVideos()
        return searchItems(query, YtSearchFilter.Songs, page).filterIsInstance<YtItem.Song>().mapNotNull { track(it, videos) }
    }

    override suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> = searchItems(query, YtSearchFilter.Albums, page).filterIsInstance<YtItem.Album>().map(::album)

    override suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> = searchItems(query, YtSearchFilter.Artists, page).filterIsInstance<YtItem.Artist>().map(::artist)

    override suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> = searchItems(query, YtSearchFilter.CommunityPlaylists, page).filterIsInstance<YtItem.Playlist>().map(::playlist)

    override suspend fun searchSuggestions(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        return YtMusicParser.suggestions(client.post("music/get_search_suggestions", mapOf("input" to JsonPrimitive(query))))
    }

    override suspend fun trending(page: Int): List<Track> {
        if (page > 0) return emptyList()
        val chart = charts(country()).firstOrNull() ?: return emptyList()
        return playlist(ContentKey.rawIdOf(chart.key))?.tracks.orEmpty().take(PAGE_SIZE)
    }

    override suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track> = search(genre.title, page)

    override suspend fun homeFeed(): List<HomeShelf> {
        val videos = includeMusicVideos()
        val first = client.browse(HOME)
        val (shelves, token) = YtMusicParser.homeShelves(first)
        val more =
            token
                ?.let { runCatching { YtMusicParser.homeContinuation(client.continuation("browse", it)).first }.getOrNull() }
                .orEmpty()
        return (shelves + more).mapIndexedNotNull { index, shelf ->
            val items = shelf.items.mapNotNull { shelfItem(it, videos) }
            if (items.isEmpty()) null else HomeShelf("ytmusic:home-$index", SourceId.YTMUSIC, shelf.title, items)
        }
    }

    override suspend fun charts(region: String): List<Playlist> {
        val form = buildJsonObject { put("selectedValues", JsonArray(listOf(JsonPrimitive(region.ifBlank { DEFAULT_COUNTRY })))) }
        return YtMusicParser.charts(client.browse(CHARTS, extra = mapOf("formData" to form))).map(::playlist)
    }

    override suspend fun radio(seed: Track): List<Track> {
        val videos = includeMusicVideos()
        val response =
            client.post(
                "next",
                mapOf(
                    "videoId" to JsonPrimitive(seed.key.rawId),
                    "playlistId" to JsonPrimitive(RADIO_PREFIX + seed.key.rawId),
                    "isAudioOnly" to JsonPrimitive(true),
                ),
            )
        return YtMusicParser.watchQueue(response).mapNotNull { track(it, true, videos) }.filterNot { it.key == seed.key }
    }

    override suspend fun track(id: String): Track? {
        val response = client.post("next", mapOf("videoId" to JsonPrimitive(id), "isAudioOnly" to JsonPrimitive(true)))
        val song = YtMusicParser.watchQueue(response).firstOrNull { it.videoId == id } ?: return null
        return track(song, allowVideos = true, includeVideos = true)
    }

    override suspend fun artist(id: String): Artist? {
        val page = YtMusicParser.artistPage(client.browse(id)) ?: return null
        return Artist(
            key = key(id),
            source = SourceId.YTMUSIC,
            name = page.name,
            avatar = artwork(page.thumbnail),
            cover = artwork(page.thumbnail).takeUnless { it.isEmpty },
            followers = null,
            bio = page.description,
            shareUrl = "$WEB/channel/$id",
        )
    }

    override suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track> {
        val all =
            playlistCache.get("artist:$id") ?: run {
                val artistPage = YtMusicParser.artistPage(client.browse(id)) ?: return emptyList()
                val videos = includeMusicVideos()
                val fromPlaylist = artistPage.topSongsPlaylistId?.let { runCatching { playlistTracks(it, MAX_ARTIST_TRACKS) }.getOrNull() }
                val tracks = fromPlaylist?.takeIf { it.isNotEmpty() } ?: artistPage.topSongs.mapNotNull { track(it, videos) }
                tracks.also { playlistCache.put("artist:$id", it) }
            }
        return all.drop(page * PAGE_SIZE).take(PAGE_SIZE)
    }

    override suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> {
        if (page > 0) return emptyList()
        return YtMusicParser
            .artistPage(client.browse(id))
            ?.albums
            .orEmpty()
            .map(::album)
    }

    override suspend fun relatedArtists(id: String): List<Artist> =
        YtMusicParser
            .artistPage(client.browse(id))
            ?.related
            .orEmpty()
            .map(::artist)

    override suspend fun album(id: String): Album? {
        val browseId = if (id.startsWith("MPREb_")) id else resolveAlbumId(id) ?: return null
        val page = YtMusicParser.collectionPage(client.browse(browseId)) ?: return null
        val artists = page.artists.filter { it.id?.startsWith("UC") == true }.ifEmpty { page.artists }
        val artistRef = ArtistRef(key(artists.firstOrNull()?.id.orEmpty()), artists.joinToString(", ") { it.name })
        val artwork = artwork(page.thumbnail)
        val year =
            page.subtitle.firstOrNull()?.let { text ->
                Regex("""\b(\d{4})\b""")
                    .find(text)
                    ?.groupValues
                    ?.get(1)
                    ?.toIntOrNull()
            }
        val tracks =
            page.songs.mapNotNull { song ->
                track(
                    song.copy(
                        artists = song.artists.ifEmpty { artists },
                        album = song.album ?: YtRef(browseId, page.title),
                        thumbnail = song.thumbnail ?: page.thumbnail,
                    ),
                    allowVideos = true,
                    includeVideos = true,
                )
            }
        return Album(
            key = key(browseId),
            source = SourceId.YTMUSIC,
            title = page.title,
            artist = artistRef,
            artwork = artwork,
            releaseDate = year?.let { LocalDate.of(it, 1, 1) },
            tracks = tracks,
            shareUrl = page.canonicalPlaylistId?.let { "$WEB/playlist?list=$it" } ?: "$WEB/browse/$browseId",
        )
    }

    override suspend fun playlist(id: String): Playlist? {
        val playlistId = id.removePrefix("VL")
        val response = client.browse("VL$playlistId")
        val page = YtMusicParser.collectionPage(response) ?: return null
        val tracks = (
            page.songs.mapNotNull { track(it, allowVideos = true, includeVideos = true) } +
                more(page.continuation, MAX_PLAYLIST_TRACKS)
        )
        playlistCache.put(playlistId, tracks)
        return Playlist(
            key = key(playlistId),
            source = SourceId.YTMUSIC,
            title = page.title,
            owner = page.artists.firstOrNull()?.name,
            artwork = artwork(page.thumbnail),
            description = page.description,
            tracks = tracks,
            shareUrl = "$WEB/playlist?list=$playlistId",
        )
    }

    override suspend fun lyrics(track: Track): Lyrics? {
        val next = client.post("next", mapOf("videoId" to JsonPrimitive(track.key.rawId)))
        val browseId = YtMusicParser.lyricsBrowseId(next) ?: return null
        val lyrics = YtMusicParser.lyrics(client.browse(browseId)) ?: return null
        val provider = listOfNotNull(PROVIDER, lyrics.source).joinToString(" · ")
        return LrcParser.parsePlain(lyrics.text, provider)
    }

    override suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String? = streams.streamUrl(track.key.rawId, quality)

    override fun canImport(url: String): Boolean = YtMusicLinks.parse(url) != null

    override suspend fun importPlaylist(url: String): Playlist? =
        when (val link = YtMusicLinks.parse(url)) {
            is YtMusicLink.PlaylistLink -> {
                if (link.id.startsWith("OLAK5uy_")) {
                    album(
                        link.id,
                    )?.let {
                        Playlist(
                            it.key,
                            SourceId.YTMUSIC,
                            it.title,
                            it.artist.name,
                            it.artwork,
                            null,
                            it.tracks,
                            shareUrl = it.shareUrl,
                        )
                    }
                } else {
                    playlist(link.id)
                }
            }

            is YtMusicLink.AlbumLink -> {
                album(link.browseId)?.let {
                    Playlist(it.key, SourceId.YTMUSIC, it.title, it.artist.name, it.artwork, null, it.tracks, shareUrl = it.shareUrl)
                }
            }

            is YtMusicLink.VideoLink -> {
                track(link.videoId)?.let {
                    Playlist(it.key.value, SourceId.YTMUSIC, it.title, it.artist.name, it.artwork, null, listOf(it), shareUrl = it.shareUrl)
                }
            }

            null -> {
                null
            }
        }

    private suspend fun more(
        token: String?,
        limit: Int,
    ): List<Track> {
        val out = ArrayList<Track>()
        var next = token
        while (next != null && out.size < limit) {
            val (songs, following) = YtMusicParser.playlistContinuation(client.continuation("browse", next))
            if (songs.isEmpty()) break
            out += songs.mapNotNull { track(it, allowVideos = true, includeVideos = true) }
            next = following
        }
        return out
    }

    private suspend fun playlistTracks(
        playlistId: String,
        limit: Int,
    ): List<Track> {
        playlistCache.get(playlistId)?.let { return it }
        val page = YtMusicParser.collectionPage(client.browse("VL$playlistId")) ?: return emptyList()
        return (page.songs.mapNotNull { track(it, allowVideos = true, includeVideos = true) } + more(page.continuation, limit)).take(limit)
    }

    private suspend fun resolveAlbumId(playlistId: String): String? = YtMusicParser.firstAlbumBrowseId(client.browse("VL$playlistId"))

    private suspend fun searchItems(
        query: String,
        filter: YtSearchFilter,
        page: Int,
    ): List<YtItem> {
        val cacheKey = "${filter.name}|$query"
        val result =
            if (page == 0) {
                YtMusicParser.searchPage(
                    client.post("search", mapOf("query" to JsonPrimitive(query), "params" to JsonPrimitive(filter.decodedParams))),
                )
            } else {
                val token = continuations.get("$cacheKey|$page") ?: return emptyList()
                YtMusicParser.searchContinuation(client.continuation("search", token))
            }
        result.continuation?.let { continuations.put("$cacheKey|${page + 1}", it) }
        return result.items
    }

    private fun shelfItem(
        item: YtItem,
        includeVideos: Boolean,
    ): ShelfItem? =
        when (item) {
            is YtItem.Song -> track(item, includeVideos)?.let(ShelfItem::TrackItem)
            is YtItem.Album -> ShelfItem.AlbumItem(album(item))
            is YtItem.Artist -> ShelfItem.ArtistItem(artist(item))
            is YtItem.Playlist -> ShelfItem.PlaylistItem(playlist(item))
        }

    private fun track(
        song: YtItem.Song,
        includeVideos: Boolean,
    ): Track? = track(song, allowVideos = false, includeVideos = includeVideos)

    private fun track(
        song: YtItem.Song,
        allowVideos: Boolean,
        includeVideos: Boolean,
    ): Track? {
        val playable =
            when (song.type) {
                YtVideoType.Song, YtVideoType.Unknown -> true
                YtVideoType.OfficialVideo, YtVideoType.UserVideo -> allowVideos || includeVideos
                YtVideoType.Podcast -> false
            }
        if (!playable) return null
        return YtMusicMapper.track(song)
    }

    private fun album(item: YtItem.Album): Album =
        Album(
            key = key(item.browseId),
            source = SourceId.YTMUSIC,
            title = item.title,
            artist =
                ArtistRef(
                    key(
                        item.artists
                            .firstOrNull()
                            ?.id
                            .orEmpty(),
                    ),
                    item.artists.joinToString(", ") { it.name },
                ),
            artwork = artwork(item.thumbnail),
            releaseDate = item.year?.let { LocalDate.of(it, 1, 1) },
            tracks = emptyList(),
            trackCount = 0,
            shareUrl = "$WEB/browse/${item.browseId}",
        )

    private fun artist(item: YtItem.Artist): Artist =
        Artist(key(item.browseId), SourceId.YTMUSIC, item.name, artwork(item.thumbnail), null, null, null, "$WEB/channel/${item.browseId}")

    private fun playlist(item: YtItem.Playlist): Playlist =
        Playlist(
            key = key(item.playlistId),
            source = SourceId.YTMUSIC,
            title = item.title,
            owner = item.owner,
            artwork = artwork(item.thumbnail),
            description = null,
            tracks = emptyList(),
            trackCount = item.trackCount ?: 0,
            shareUrl = "$WEB/playlist?list=${item.playlistId}",
        )

    companion object {
        const val PROVIDER = "YouTube Music"
        const val DEFAULT_COUNTRY = "US"
        private const val HOME = "FEmusic_home"
        private const val CHARTS = "FEmusic_charts"
        private const val RADIO_PREFIX = "RDAMVM"
        private const val WEB = "https://music.youtube.com"
        private const val CONTINUATION_CACHE = 64
        private const val PLAYLIST_CACHE = 16
        private const val MAX_PLAYLIST_TRACKS = 1000
        private const val MAX_ARTIST_TRACKS = 100

        fun key(id: String): String = ContentKey.of(SourceId.YTMUSIC, id)

        fun artwork(url: String?): Artwork {
            if (url.isNullOrBlank()) return Artwork.None
            return Artwork(
                small = YtMusicParser.resize(url, YtMusicParser.SIZE_SMALL),
                medium = YtMusicParser.resize(url, YtMusicParser.SIZE_LARGE),
                large = YtMusicParser.resize(url, YtMusicParser.SIZE_LARGE),
            )
        }
    }
}

object YtMusicMapper {
    fun track(song: YtItem.Song): Track {
        val artists = song.artists
        val artistId = artists.firstOrNull { it.id?.startsWith("UC") == true }?.id
        return Track(
            key = TrackKey.of(SourceId.YTMUSIC, song.videoId),
            source = SourceId.YTMUSIC,
            title = song.title,
            artist = ArtistRef(YtMusicMusicSource.key(artistId.orEmpty()), artists.joinToString(", ") { it.name }),
            album = song.album?.id?.let { AlbumRef(YtMusicMusicSource.key(it), song.album.name) },
            durationMs = song.durationMs,
            artwork = YtMusicMusicSource.artwork(song.thumbnail),
            genre = null,
            playCount = null,
            license = null,
            shareUrl = "https://music.youtube.com/watch?v=${song.videoId}",
        )
    }
}

sealed interface YtMusicLink {
    data class PlaylistLink(
        val id: String,
    ) : YtMusicLink

    data class AlbumLink(
        val browseId: String,
    ) : YtMusicLink

    data class VideoLink(
        val videoId: String,
    ) : YtMusicLink
}

object YtMusicLinks {
    private val host = Regex("""^(?:https?://)?(?:www\.|m\.|music\.)?(?:youtube\.com|youtu\.be)/""", RegexOption.IGNORE_CASE)
    private val list = Regex("""[?&]list=([A-Za-z0-9_-]+)""")
    private val video = Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
    private val shortLink = Regex("""youtu\.be/([A-Za-z0-9_-]{11})""")
    private val browse = Regex("""/browse/(MPREb_[A-Za-z0-9_-]+)""")

    @Suppress("ReturnCount")
    fun parse(url: String): YtMusicLink? {
        val trimmed = url.trim()
        if (!host.containsMatchIn(trimmed)) return null
        browse.find(trimmed)?.let { return YtMusicLink.AlbumLink(it.groupValues[1]) }
        list
            .find(trimmed)
            ?.groupValues
            ?.get(1)
            ?.takeUnless { it.startsWith("RD") }
            ?.let { return YtMusicLink.PlaylistLink(it) }
        (video.find(trimmed) ?: shortLink.find(trimmed))?.let { return YtMusicLink.VideoLink(it.groupValues[1]) }
        return null
    }
}

class BoundedCache<K : Any, V : Any>(
    private val capacity: Int,
) {
    private val map =
        object : LinkedHashMap<K, V>(capacity, LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > capacity
        }

    fun get(key: K): V? = synchronized(map) { map[key] }

    fun put(
        key: K,
        value: V,
    ) {
        synchronized(map) { map[key] = value }
    }

    private companion object {
        const val LOAD_FACTOR = 0.75f
    }
}
