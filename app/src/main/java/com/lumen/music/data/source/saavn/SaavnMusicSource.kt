package com.lumen.music.data.source.saavn

import com.lumen.music.data.network.RateLimitedException
import com.lumen.music.data.network.RegionBlockedException
import com.lumen.music.data.network.SourceApiException
import com.lumen.music.data.network.SourceParseException
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSource.Companion.PAGE_SIZE
import com.lumen.music.data.source.common.objects
import com.lumen.music.data.source.common.str
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.Genre
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.text.LrcParser
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.Response

@Suppress("TooManyFunctions")
class SaavnMusicSource(
    private val api: SaavnApi,
) : MusicSource {
    override val id: SourceId = SourceId.SAAVN

    override suspend fun search(
        query: String,
        page: Int,
    ): List<Track> = SaavnMapper.tracks(results(call("search.getResults", paged(page) + ("q" to query))))

    override suspend fun searchAlbums(
        query: String,
        page: Int,
    ): List<Album> = results(call("search.getAlbumResults", paged(page) + ("q" to query))).objectList().mapNotNull(SaavnMapper::album)

    override suspend fun searchArtists(
        query: String,
        page: Int,
    ): List<Artist> = results(call("search.getArtistResults", paged(page) + ("q" to query))).objectList().mapNotNull(SaavnMapper::artist)

    override suspend fun searchPlaylists(
        query: String,
        page: Int,
    ): List<Playlist> =
        results(call("search.getPlaylistResults", paged(page) + ("q" to query))).objectList().mapNotNull(SaavnMapper::playlist)

    override suspend fun searchSuggestions(query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return SaavnMapper.topSearches(call("content.getTopSearches"))
        return SaavnMapper.suggestions(call("autocomplete.get", mapOf("query" to trimmed)))
    }

    override suspend fun trending(page: Int): List<Track> {
        if (page > 0) return emptyList()
        return SaavnMapper.tracks(call("content.getTrending", mapOf("entity_type" to "song", "entity_language" to "hindi,english")))
    }

    override suspend fun trendingByGenre(
        genre: Genre,
        page: Int,
    ): List<Track> = search(genre.title, page)

    override suspend fun newReleases(
        genres: List<Genre>,
        page: Int,
    ): List<Track> {
        if (page > 0) return emptyList()
        val launch = call("webapi.getLaunchData")
        val newAlbums = (launch as? JsonObject)?.get("new_albums")
        return SaavnMapper.tracks(newAlbums)
    }

    override suspend fun homeFeed(): List<HomeShelf> = SaavnMapper.homeShelves(call("webapi.getLaunchData"))

    override suspend fun charts(region: String): List<Playlist> = SaavnMapper.charts(call("content.getCharts"))

    override suspend fun track(id: String): Track? = songDetails(id)?.let(SaavnMapper::track)

    override suspend fun artist(id: String): Artist? = artistPage(id, 0)?.let(SaavnMapper::artist)

    override suspend fun artistTracks(
        id: String,
        page: Int,
    ): List<Track> {
        if (page > 0) return emptyList()
        val node = artistPage(id, 0) ?: return emptyList()
        return SaavnMapper.tracks(node["topSongs"])
    }

    override suspend fun artistAlbums(
        id: String,
        page: Int,
    ): List<Album> {
        if (page > 0) return emptyList()
        val node = artistPage(id, 0) ?: return emptyList()
        return (node.objects("topAlbums") + node.objects("singles")).mapNotNull(SaavnMapper::album).distinctBy { it.key }
    }

    override suspend fun relatedArtists(id: String): List<Artist> =
        artistPage(id, 0)
            .objects("similarArtists")
            .mapNotNull(SaavnMapper::artist)

    override suspend fun album(id: String): Album? {
        val node = call("content.getAlbumDetails", mapOf("albumid" to id)) as? JsonObject ?: return null
        if (node.str("id").isNullOrBlank()) return null
        return SaavnMapper.album(node)
    }

    override suspend fun playlist(id: String): Playlist? {
        val node = call("playlist.getDetails", mapOf("listid" to id, "n" to PLAYLIST_LIMIT, "p" to "1")) as? JsonObject ?: return null
        if (node.str("id").isNullOrBlank()) return null
        return SaavnMapper.playlist(node)
    }

    override suspend fun radio(seed: Track): List<Track> {
        val android = mapOf(SaavnApi.CTX to SaavnApi.CTX_ANDROID)
        val station =
            call(
                "webradio.createEntityStation",
                android + mapOf("entity_id" to "[\"${seed.key.rawId}\"]", "entity_type" to "queue"),
            ).str("stationid") ?: return emptyList()
        val songs = call("webradio.getSong", android + mapOf("stationid" to station, "k" to RADIO_COUNT, "next" to "1"))
        return SaavnMapper.radioSongs(songs).filterNot { it.key == seed.key }
    }

    override suspend fun lyrics(track: Track): Lyrics? {
        val text = runCatching { SaavnMapper.lyrics(call("lyrics.getLyrics", mapOf("lyrics_id" to track.key.rawId))) }.getOrNull()
        return text?.let { LrcParser.parsePlain(it, PROVIDER) }
    }

    override suspend fun streamUri(
        track: Track,
        quality: AudioQuality,
    ): String? {
        val song = songDetails(track.key.rawId) ?: return null
        val encrypted = SaavnMapper.encryptedMediaUrl(song) ?: return null
        return SaavnStreamDecryptor.streamUrl(encrypted, quality, SaavnMapper.has320(song))
    }

    override fun canImport(url: String): Boolean = SaavnLinks.parse(url) != null

    override suspend fun importPlaylist(url: String): Playlist? {
        val link = SaavnLinks.parse(url) ?: return null
        val params = mapOf("token" to link.token, "type" to link.type.apiType, "n" to PLAYLIST_LIMIT, "p" to "1")
        val node = call("webapi.get", params)
        return when (link.type) {
            SaavnLinkType.Song -> {
                val songs = SaavnMapper.tracks((node as? JsonObject)?.get("songs"))
                songs.firstOrNull()?.let { first ->
                    Playlist(first.key.value, SourceId.SAAVN, first.title, first.artist.name, first.artwork, null, songs)
                }
            }

            SaavnLinkType.Album -> {
                (node as? JsonObject)?.let(SaavnMapper::album)?.let { album ->
                    Playlist(album.key, SourceId.SAAVN, album.title, album.artist.name, album.artwork, null, album.tracks)
                }
            }

            SaavnLinkType.Playlist -> {
                (node as? JsonObject)?.let(SaavnMapper::playlist)
            }
        }
    }

    private suspend fun songDetails(id: String): JsonObject? {
        val node =
            try {
                call("song.getDetails", mapOf("pids" to id))
            } catch (missing: SourceApiException) {
                if (missing.code == OK) return null
                throw missing
            }
        val songs = (node as? JsonObject)?.get("songs") as? JsonArray
        return songs?.filterIsInstance<JsonObject>()?.firstOrNull() ?: (node as? JsonObject)?.get(id) as? JsonObject
    }

    private suspend fun artistPage(
        id: String,
        page: Int,
    ): JsonObject? {
        val node =
            call(
                "artist.getArtistPageDetails",
                mapOf("artistId" to id, "n_song" to PAGE_SIZE.toString(), "n_album" to PAGE_SIZE.toString(), "page" to page.toString()),
            ) as? JsonObject
        return node?.takeIf { !it.str("artistId").isNullOrBlank() || !it.str("name").isNullOrBlank() }
    }

    private suspend fun call(
        method: String,
        params: Map<String, String> = emptyMap(),
    ): JsonElement? = checked(api.call(method, params))

    @Suppress("ThrowsCount")
    private fun checked(response: Response<JsonElement>): JsonElement? {
        if (response.code() in REGION_CODES) throw RegionBlockedException(SourceId.SAAVN)
        if (response.code() == TOO_MANY) throw RateLimitedException(SourceId.SAAVN)
        if (!response.isSuccessful) throw SourceApiException(SourceId.SAAVN, response.code(), response.message())
        val body = response.body() ?: throw SourceParseException(SourceId.SAAVN, "empty body")
        val error = errorOf(body)
        if (error != null) {
            if (REGION_WORDS.any { error.contains(it, ignoreCase = true) }) throw RegionBlockedException(SourceId.SAAVN)
            throw SourceApiException(SourceId.SAAVN, response.code(), error)
        }
        return body
    }

    private fun errorOf(body: JsonElement): String? {
        val obj = body as? JsonObject ?: return null
        val failed = obj.str("status")?.equals("failure", ignoreCase = true) == true
        val error = obj["error"]
        if (!failed && error == null) return null
        return obj.str("error", "msg") ?: obj.str("error") ?: obj.str("msg") ?: "failure"
    }

    private fun results(body: JsonElement?): JsonElement? = (body as? JsonObject)?.get("results") ?: body

    private fun JsonElement?.objectList(): List<JsonObject> = (this as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private fun paged(page: Int): Map<String, String> = mapOf("p" to (page.coerceAtLeast(0) + 1).toString(), "n" to PAGE_SIZE.toString())

    companion object {
        const val PROVIDER = "JioSaavn"
        private const val PLAYLIST_LIMIT = "500"
        private const val RADIO_COUNT = "20"
        private const val TOO_MANY = 429
        private const val OK = 200
        private val REGION_CODES = setOf(403, 451)
        private val REGION_WORDS = listOf("region", "country", "not available in your", "geo")
    }
}

enum class SaavnLinkType(
    val apiType: String,
) {
    Song("song"),
    Album("album"),
    Playlist("playlist"),
}

data class SaavnLink(
    val type: SaavnLinkType,
    val token: String,
)

object SaavnLinks {
    private val pattern =
        Regex("""(?:https?://)?(?:www\.)?jiosaavn\.com/(?:s/)?(song|album|featured|playlist)/(?:[^?#]*/)?([^/?#]+)/?(?:[?#].*)?$""")

    fun parse(url: String): SaavnLink? {
        val match = pattern.find(url.trim()) ?: return null
        val type =
            when (match.groupValues[1]) {
                "song" -> SaavnLinkType.Song
                "album" -> SaavnLinkType.Album
                else -> SaavnLinkType.Playlist
            }
        return SaavnLink(type, match.groupValues[2])
    }
}
