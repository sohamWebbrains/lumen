package com.lumen.music.data.source.saavn

import com.lumen.music.data.source.common.Html
import com.lumen.music.data.source.common.int
import com.lumen.music.data.source.common.long
import com.lumen.music.data.source.common.obj
import com.lumen.music.data.source.common.objects
import com.lumen.music.data.source.common.str
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.ArtistRef
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.TrackCredits
import com.lumen.music.domain.model.TrackKey
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import java.time.LocalDate

@Suppress("TooManyFunctions")
object SaavnMapper {
    private val sizeToken = Regex("""(\d{2,3})x(\d{2,3})""")
    private val songCount = Regex("""(\d+)\s+Songs?""", RegexOption.IGNORE_CASE)
    private const val MS_PER_SECOND = 1000L
    private val HomeModuleOrder = listOf("new_trending", "charts", "new_albums", "top_playlists", "artist_recos", "city_mod")

    fun key(id: String): String = ContentKey.of(SourceId.SAAVN, id)

    fun artwork(url: String?): Artwork {
        if (url.isNullOrBlank()) return Artwork.None
        if (!sizeToken.containsMatchIn(url)) return Artwork.single(url)
        return Artwork(
            small = sizeToken.replace(url, "150x150"),
            medium = sizeToken.replace(url, "500x500"),
            large = sizeToken.replace(url, "500x500"),
        )
    }

    @Suppress("ReturnCount")
    fun track(song: JsonObject): Track? {
        val id = song.str("id") ?: return null
        val type = song.str("type")
        if (type != null && type != "song") return null
        val info = song.obj("more_info")
        val title = Html.unescape(song.str("title") ?: song.str("song") ?: return null)
        val primary = primaryArtists(song)
        val artistName =
            primary.map { it.second }.ifEmpty { listOfNotNull(info.str("singers") ?: info.str("primary_artists")) }.joinToString(", ")
        val artistId = primary.firstOrNull()?.first
        val albumId = info.str("album_id")
        val albumTitle = info.str("album")?.let(Html::unescape)
        val music = info.str("music")?.let(Html::unescape)
        return Track(
            key = TrackKey.of(SourceId.SAAVN, id),
            source = SourceId.SAAVN,
            title = title,
            artist =
                ArtistRef(
                    key(artistId ?: ""),
                    Html.unescape(artistName.ifBlank { song.str("subtitle").orEmpty().substringBefore(" - ") }),
                ),
            album = albumId?.let { AlbumRef(key(it), albumTitle.orEmpty()) },
            durationMs = (info.long("duration") ?: song.long("duration") ?: 0L) * MS_PER_SECOND,
            artwork = artwork(song.str("image")),
            genre = null,
            playCount = song.long("play_count"),
            license = null,
            shareUrl = song.str("perma_url"),
            releaseDate = date(info.str("release_date"), song.str("year")),
            credits = music?.let { TrackCredits(writtenBy = it.split(",").map(String::trim).filter(String::isNotEmpty)) },
        )
    }

    fun tracks(list: JsonElement?): List<Track> = (list as? JsonArray)?.filterIsInstance<JsonObject>()?.mapNotNull(::track).orEmpty()

    fun encryptedMediaUrl(song: JsonObject): String? = song.str("more_info", "encrypted_media_url") ?: song.str("encrypted_media_url")

    fun has320(song: JsonObject): Boolean = (song.str("more_info", "320kbps") ?: song.str("320kbps")) != "false"

    fun album(node: JsonObject): Album? {
        val id = node.str("id") ?: node.str("albumid") ?: return null
        val title = Html.unescape(node.str("title") ?: node.str("name") ?: return null)
        val primary = primaryArtists(node)
        val artistName =
            primary.map { it.second }.ifEmpty { listOfNotNull(node.str("subtitle") ?: node.str("primary_artists")) }.joinToString(", ")
        val tracks = tracks(node["list"] ?: node["songs"])
        return Album(
            key = key(id),
            source = SourceId.SAAVN,
            title = title,
            artist = ArtistRef(key(primary.firstOrNull()?.first.orEmpty()), Html.unescape(artistName)),
            artwork = artwork(node.str("image")),
            releaseDate = date(node.str("more_info", "release_date"), node.str("year")),
            tracks = tracks,
            trackCount = tracks.size.takeIf { it > 0 } ?: node.int("more_info", "song_count") ?: node.int("list_count") ?: 0,
            shareUrl = node.str("perma_url"),
        )
    }

    fun playlist(node: JsonObject): Playlist? {
        val id = node.str("id") ?: node.str("listid") ?: return null
        val title = Html.unescape(node.str("title") ?: node.str("listname") ?: return null)
        val tracks = tracks(node["list"] ?: node["songs"])
        val first = node.str("more_info", "firstname")
        val last = node.str("more_info", "lastname")
        val owner = listOfNotNull(first, last).joinToString(" ").ifBlank { null }
        val count =
            tracks.size.takeIf { it > 0 }
                ?: node.int("more_info", "song_count")
                ?: node.int("count")
                ?: node.int("list_count")
                ?: node.str("subtitle")?.let {
                    songCount
                        .find(it)
                        ?.groupValues
                        ?.get(1)
                        ?.toIntOrNull()
                }
                ?: 0
        return Playlist(
            key = key(id),
            source = SourceId.SAAVN,
            title = title,
            owner = owner,
            artwork = artwork(node.str("image")),
            description = node.str("header_desc")?.let(Html::unescape),
            tracks = tracks,
            trackCount = count,
            shareUrl = node.str("perma_url"),
        )
    }

    fun artist(node: JsonObject): Artist? {
        val id = node.str("artistId") ?: node.str("id") ?: return null
        val name = Html.unescape(node.str("name") ?: node.str("title") ?: return null)
        return Artist(
            key = key(id),
            source = SourceId.SAAVN,
            name = name,
            avatar = artwork(node.str("image")),
            cover = null,
            followers = node.long("follower_count") ?: node.long("fan_count"),
            bio = bio(node["bio"]),
            shareUrl = node.str("perma_url") ?: node.str("urls", "overview"),
        )
    }

    fun homeShelves(launch: JsonElement?): List<HomeShelf> {
        val root = launch as? JsonObject ?: return emptyList()
        val modules = root.obj("modules")
        val keys =
            modules
                ?.entries
                ?.sortedBy { (it.value as? JsonObject).int("position") ?: Int.MAX_VALUE }
                ?.map { it.key }
                ?: HomeModuleOrder
        return keys.mapNotNull { moduleKey ->
            val items = (root[moduleKey] as? JsonArray)?.filterIsInstance<JsonObject>()?.mapNotNull(::shelfItem).orEmpty()
            val title = modules.str(moduleKey, "title")?.let(Html::unescape) ?: return@mapNotNull null
            if (items.isEmpty()) null else HomeShelf("saavn:$moduleKey", SourceId.SAAVN, title, items)
        }
    }

    fun charts(launch: JsonElement?): List<Playlist> {
        val list = (launch as? JsonObject)?.get("charts") ?: launch
        return (list as? JsonArray)?.filterIsInstance<JsonObject>()?.mapNotNull(::playlist).orEmpty()
    }

    fun shelfItem(node: JsonObject): ShelfItem? =
        when (node.str("type")) {
            "song" -> track(node)?.let(ShelfItem::TrackItem)
            "album" -> album(node)?.let(ShelfItem::AlbumItem)
            "playlist" -> playlist(node)?.let(ShelfItem::PlaylistItem)
            "artist" -> artist(node)?.let(ShelfItem::ArtistItem)
            else -> null
        }

    fun suggestions(autocomplete: JsonElement?): List<String> {
        val root = autocomplete as? JsonObject ?: return emptyList()
        val sections =
            listOf("topquery", "songs", "artists", "albums", "playlists")
                .sortedBy { root.int(it, "position") ?: Int.MAX_VALUE }
        return sections
            .flatMap { section -> root.objects(section, "data") }
            .mapNotNull { it.str("title") ?: it.str("name") }
            .map(Html::unescape)
            .distinct()
    }

    fun topSearches(list: JsonElement?): List<String> =
        (list as? JsonArray)?.filterIsInstance<JsonObject>()?.mapNotNull { it.str("title")?.let(Html::unescape) }.orEmpty()

    fun radioSongs(response: JsonElement?): List<Track> {
        val root = response as? JsonObject ?: return emptyList()
        return root.entries
            .filter { it.key.all(Char::isDigit) }
            .sortedBy { it.key.toInt() }
            .mapNotNull { (it.value as? JsonObject)?.obj("song")?.let(::track) }
    }

    fun lyrics(response: JsonElement?): String? =
        response
            .str("lyrics")
            ?.replace("<br>", "\n")
            ?.replace("<br/>", "\n")
            ?.let(Html::unescape)
            ?.takeIf { it.isNotBlank() }

    private fun primaryArtists(node: JsonObject): List<Pair<String, String>> {
        val map = node.obj("more_info", "artistMap") ?: node.obj("artistMap")
        val primary = map.objects("primary_artists").ifEmpty { map.objects("artists").take(1) }
        return primary.mapNotNull { artist ->
            val id = artist.str("id") ?: return@mapNotNull null
            id to Html.unescape(artist.str("name") ?: return@mapNotNull null)
        }
    }

    private fun bio(raw: JsonElement?): String? {
        val text = (raw as? JsonPrimitive)?.content ?: return null
        if (text.isBlank()) return null
        val parsed =
            runCatching {
                kotlinx.serialization.json.Json
                    .parseToJsonElement(text)
                    .jsonArray
            }.getOrNull()
        val first = parsed?.filterIsInstance<JsonObject>()?.firstOrNull()?.str("text") ?: text
        return Html.unescape(first).trim().takeIf { it.isNotEmpty() }
    }

    private fun date(
        release: String?,
        year: String?,
    ): LocalDate? =
        release?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: year?.toIntOrNull()?.takeIf { it > 0 }?.let { LocalDate.of(it, 1, 1) }
}
