package com.lumen.music.data.source.ytmusic

import com.lumen.music.data.source.common.arr
import com.lumen.music.data.source.common.findAll
import com.lumen.music.data.source.common.firstKey
import com.lumen.music.data.source.common.obj
import com.lumen.music.data.source.common.objects
import com.lumen.music.data.source.common.path
import com.lumen.music.data.source.common.str
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class YtVideoType {
    Song,
    OfficialVideo,
    UserVideo,
    Podcast,
    Unknown,
    ;

    val isMusicVideo: Boolean get() = this == OfficialVideo || this == UserVideo

    companion object {
        fun of(raw: String?): YtVideoType =
            when (raw) {
                "MUSIC_VIDEO_TYPE_ATV" -> Song
                "MUSIC_VIDEO_TYPE_OMV" -> OfficialVideo
                "MUSIC_VIDEO_TYPE_UGC" -> UserVideo
                "MUSIC_VIDEO_TYPE_PODCAST_EPISODE" -> Podcast
                null -> Unknown
                else -> Unknown
            }
    }
}

data class YtRef(
    val id: String?,
    val name: String,
)

sealed interface YtItem {
    data class Song(
        val videoId: String,
        val title: String,
        val artists: List<YtRef>,
        val album: YtRef?,
        val durationMs: Long,
        val thumbnail: String?,
        val type: YtVideoType,
    ) : YtItem

    data class Album(
        val browseId: String,
        val title: String,
        val artists: List<YtRef>,
        val year: Int?,
        val thumbnail: String?,
        val single: Boolean,
    ) : YtItem

    data class Artist(
        val browseId: String,
        val name: String,
        val thumbnail: String?,
        val audience: String?,
    ) : YtItem

    data class Playlist(
        val playlistId: String,
        val title: String,
        val owner: String?,
        val thumbnail: String?,
        val trackCount: Int?,
    ) : YtItem
}

data class YtShelf(
    val title: String,
    val items: List<YtItem>,
)

data class YtPage(
    val items: List<YtItem>,
    val continuation: String?,
)

data class YtArtistPage(
    val name: String,
    val thumbnail: String?,
    val description: String?,
    val subscribers: String?,
    val topSongs: List<YtItem.Song>,
    val topSongsPlaylistId: String?,
    val albums: List<YtItem.Album>,
    val related: List<YtItem.Artist>,
    val playlists: List<YtItem.Playlist>,
)

data class YtCollectionPage(
    val title: String,
    val subtitle: List<String>,
    val artists: List<YtRef>,
    val thumbnail: String?,
    val description: String?,
    val songs: List<YtItem.Song>,
    val continuation: String?,
    val canonicalPlaylistId: String?,
)

data class YtLyrics(
    val text: String,
    val source: String?,
)

@Suppress("TooManyFunctions")
object YtMusicParser {
    private val durationText = Regex("""^\d{1,2}(:\d{2}){1,2}$""")
    private val yearText = Regex("""^\d{4}$""")
    private val countText = Regex("""(\d[\d,.]*)\s+(tracks?|songs?)""", RegexOption.IGNORE_CASE)
    private val sizeSuffix = Regex("""=w\d+-h\d+[^/?]*$""")
    private val separators = setOf(" • ", " · ", ", ", " & ", " and ", " x ", "•", "&")
    private val typeLabels = setOf("Song", "Video", "Album", "Single", "EP", "Playlist", "Artist", "Episode", "Podcast", "Profile")
    private const val MS_PER_SECOND = 1000L
    private const val SECONDS_PER_UNIT = 60L

    fun searchPage(response: JsonElement): YtPage {
        val sections =
            response
                .path("contents", "tabbedSearchResultsRenderer", "tabs", 0, "tabRenderer", "content", "sectionListRenderer", "contents")
                .objects()
        val shelves = sections.mapNotNull { it.obj("musicShelfRenderer") }
        val items = shelves.flatMap { shelf -> shelf.objects("contents").mapNotNull(::anyItem) }
        val continuation = shelves.firstNotNullOfOrNull { it.str("continuations", 0, "nextContinuationData", "continuation") }
        return YtPage(items, continuation)
    }

    fun searchContinuation(response: JsonElement): YtPage {
        val shelf = response.obj("continuationContents", "musicShelfContinuation")
        return YtPage(
            items = shelf.objects("contents").mapNotNull(::anyItem),
            continuation = shelf.str("continuations", 0, "nextContinuationData", "continuation"),
        )
    }

    fun suggestions(response: JsonElement): List<String> =
        response
            .objects("contents")
            .flatMap { it.objects("searchSuggestionsSectionRenderer", "contents") }
            .mapNotNull { it.str("searchSuggestionRenderer", "navigationEndpoint", "searchEndpoint", "query") }
            .distinct()

    fun homeShelves(response: JsonElement): Pair<List<YtShelf>, String?> {
        val list = sectionList(response)
        val shelves = list.objects("contents").mapNotNull(::carousel)
        return shelves to list.str("continuations", 0, "nextContinuationData", "continuation")
    }

    fun homeContinuation(response: JsonElement): Pair<List<YtShelf>, String?> {
        val list = response.obj("continuationContents", "sectionListContinuation")
        return list.objects("contents").mapNotNull(::carousel) to list.str("continuations", 0, "nextContinuationData", "continuation")
    }

    fun charts(response: JsonElement): List<YtItem.Playlist> =
        sectionList(response)
            .objects("contents")
            .mapNotNull(::carousel)
            .flatMap { it.items }
            .filterIsInstance<YtItem.Playlist>()
            .distinctBy { it.playlistId }

    @Suppress("ReturnCount")
    fun artistPage(response: JsonElement): YtArtistPage? {
        val header = response.obj("header")?.let { it.obj(it.firstKey() ?: return null) } ?: return null
        val name = runsText(header.obj("title")) ?: return null
        val sections = sectionList(response).objects("contents")
        val songShelf = sections.firstNotNullOfOrNull { it.obj("musicShelfRenderer") }
        val songs = songShelf.objects("contents").mapNotNull(::anyItem).filterIsInstance<YtItem.Song>()
        val topPlaylist =
            (
                songShelf.str("title", "runs", 0, "navigationEndpoint", "browseEndpoint", "browseId")
                    ?: songShelf.str("bottomEndpoint", "browseEndpoint", "browseId")
            )?.removePrefix("VL")
        val carouselItems = sections.mapNotNull(::carousel).flatMap { it.items }
        val description =
            sections.firstNotNullOfOrNull { runsText(it.obj("musicDescriptionShelfRenderer", "description")) }
                ?: runsText(header.obj("description"))
        return YtArtistPage(
            name = name,
            thumbnail = bestThumbnail(header.obj("thumbnail")),
            description = description,
            subscribers = header.str("subscriptionButton", "subscribeButtonRenderer", "subscriberCountText", "runs", 0, "text"),
            topSongs = songs,
            topSongsPlaylistId = topPlaylist,
            albums = carouselItems.filterIsInstance<YtItem.Album>().distinctBy { it.browseId },
            related = carouselItems.filterIsInstance<YtItem.Artist>().distinctBy { it.browseId },
            playlists = carouselItems.filterIsInstance<YtItem.Playlist>().distinctBy { it.playlistId },
        )
    }

    @Suppress("CyclomaticComplexMethod")
    fun collectionPage(response: JsonElement): YtCollectionPage? {
        val twoColumn = response.obj("contents", "twoColumnBrowseResultsRenderer")
        val header =
            twoColumn
                .path("tabs", 0, "tabRenderer", "content", "sectionListRenderer", "contents", 0)
                ?.let { it.obj(it.firstKey() ?: return@let null) }
                ?: response.obj("header")?.let { it.obj(it.firstKey() ?: return@let null) }
                ?: return null
        val title = runsText(header.obj("title")) ?: return null
        val shelfHolder =
            twoColumn.path("secondaryContents", "sectionListRenderer", "contents", 0)
                ?: sectionList(response).path("contents", 0)
        val shelf = shelfHolder?.let { it.obj(it.firstKey() ?: return@let null) }
        val songs = shelf.objects("contents").mapNotNull(::anyItem).filterIsInstance<YtItem.Song>()
        val continuation =
            shelf.objects("contents").lastOrNull()?.let(::continuationToken)
                ?: shelf.str("continuations", 0, "nextContinuationData", "continuation")
                ?: twoColumn.str("secondaryContents", "sectionListRenderer", "continuations", 0, "nextContinuationData", "continuation")
        val strapline = header.arr("straplineTextOne", "runs")?.let(::refs).orEmpty()
        val subtitleRuns = header.arr("subtitle", "runs")
        val facepile = header.str("facepile", "avatarStackViewModel", "text", "content")
        val canonical = response.str("microformat", "microformatDataRenderer", "urlCanonical")?.substringAfter("list=", "")
        return YtCollectionPage(
            title = title,
            subtitle =
                listOfNotNull(
                    subtitleRuns?.joinToString("") { it.str("text").orEmpty() },
                    header.arr("secondSubtitle", "runs")?.joinToString("") { it.str("text").orEmpty() },
                ),
            artists =
                strapline
                    .ifEmpty {
                        listOfNotNull(
                            facepile?.let { YtRef(null, it) },
                        )
                    }.ifEmpty { subtitleRuns?.let(::refs).orEmpty() },
            thumbnail = bestThumbnail(header.obj("thumbnail")),
            description =
                runsText(header.obj("description", "musicDescriptionShelfRenderer", "description")) ?: runsText(header.obj("description")),
            songs = songs,
            continuation = continuation,
            canonicalPlaylistId = canonical?.takeIf { it.isNotBlank() },
        )
    }

    fun playlistContinuation(response: JsonElement): Pair<List<YtItem.Song>, String?> {
        val appended =
            response
                .objects("onResponseReceivedActions")
                .flatMap { it.objects("appendContinuationItemsAction", "continuationItems") }
        val legacy = response.obj("continuationContents", "musicPlaylistShelfContinuation")
        val items = appended.ifEmpty { legacy.objects("contents") }
        val songs = items.mapNotNull(::anyItem).filterIsInstance<YtItem.Song>()
        val token = items.lastOrNull()?.let(::continuationToken) ?: legacy.str("continuations", 0, "nextContinuationData", "continuation")
        return songs to token
    }

    fun watchQueue(response: JsonElement): List<YtItem.Song> =
        watchTabs(response)
            .firstNotNullOfOrNull { tab -> tab.obj("tabRenderer", "content", "musicQueueRenderer", "content", "playlistPanelRenderer") }
            .objects("contents")
            .mapNotNull {
                it.obj("playlistPanelVideoRenderer")
                    ?: it.obj("playlistPanelVideoWrapperRenderer", "primaryRenderer", "playlistPanelVideoRenderer")
            }.mapNotNull(::panelSong)

    fun lyricsBrowseId(response: JsonElement): String? =
        watchTabs(response)
            .mapNotNull { it.obj("tabRenderer", "endpoint", "browseEndpoint") }
            .firstOrNull {
                it.str("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType") ==
                    "MUSIC_PAGE_TYPE_TRACK_LYRICS"
            }?.str("browseId")

    fun lyrics(response: JsonElement): YtLyrics? {
        val shelf =
            response
                .path("contents", "sectionListRenderer", "contents")
                .objects()
                .firstNotNullOfOrNull { it.obj("musicDescriptionShelfRenderer") }
                ?: return null
        val text = runsText(shelf.obj("description"))?.takeIf { it.isNotBlank() } ?: return null
        return YtLyrics(text, runsText(shelf.obj("footer"))?.removePrefix("Source:")?.trim())
    }

    fun firstAlbumBrowseId(response: JsonElement): String? =
        response
            .findAll("browseId")
            .mapNotNull { it.str() }
            .firstOrNull { it.startsWith("MPREb_") }

    fun anyItem(node: JsonObject): YtItem? =
        node.obj("musicResponsiveListItemRenderer")?.let(::listItem)
            ?: node.obj("musicTwoRowItemRenderer")?.let(::twoRowItem)
            ?: node.obj("playlistPanelVideoRenderer")?.let(::panelSong)

    @Suppress("CyclomaticComplexMethod", "LongMethod", "ReturnCount")
    fun listItem(renderer: JsonObject): YtItem? {
        val columns = renderer.objects("flexColumns").map { it.obj("musicResponsiveListItemFlexColumnRenderer", "text") }
        val titleRuns = columns.firstOrNull().arr("runs").orEmpty()
        val title = titleRuns.joinToString("") { it.str("text").orEmpty() }.takeIf { it.isNotBlank() } ?: return null
        val detailRuns = joinColumns(columns.drop(1).map { it.objects("runs") })
        val fixedRuns =
            joinColumns(renderer.objects("fixedColumns").map { it.objects("musicResponsiveListItemFixedColumnRenderer", "text", "runs") })
        val thumbnail = bestThumbnail(renderer.obj("thumbnail"))
        val videoId =
            renderer.str("playlistItemData", "videoId")
                ?: titleRuns.firstNotNullOfOrNull { it.str("navigationEndpoint", "watchEndpoint", "videoId") }
                ?: renderer.str(
                    "overlay",
                    "musicItemThumbnailOverlayRenderer",
                    "content",
                    "musicPlayButtonRenderer",
                    "playNavigationEndpoint",
                    "watchEndpoint",
                    "videoId",
                )
        val browse = renderer.obj("navigationEndpoint", "browseEndpoint")
        if (videoId != null && browse == null) {
            val type =
                YtVideoType.of(
                    titleRuns.firstNotNullOfOrNull {
                        it.str(
                            "navigationEndpoint",
                            "watchEndpoint",
                            "watchEndpointMusicSupportedConfigs",
                            "watchEndpointMusicConfig",
                            "musicVideoType",
                        )
                    }
                        ?: renderer.str(
                            "overlay",
                            "musicItemThumbnailOverlayRenderer",
                            "content",
                            "musicPlayButtonRenderer",
                            "playNavigationEndpoint",
                            "watchEndpoint",
                            "watchEndpointMusicSupportedConfigs",
                            "watchEndpointMusicConfig",
                            "musicVideoType",
                        ),
                )
            return song(videoId, title, joinColumns(listOf(detailRuns, fixedRuns)), thumbnail, type)
        }
        val browseId = browse.str("browseId") ?: return null
        val pageType = browse.str("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType")
        val details = segments(detailRuns)
        return when {
            pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb_") -> {
                YtItem.Album(
                    browseId = browseId,
                    title = title,
                    artists = artistRefs(detailRuns),
                    year = details.firstOrNull { yearText.matches(it) }?.toIntOrNull(),
                    thumbnail = thumbnail,
                    single = details.firstOrNull() in setOf("Single", "EP"),
                )
            }

            pageType == "MUSIC_PAGE_TYPE_ARTIST" || (pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" && browseId.startsWith("UC")) -> {
                YtItem.Artist(browseId, title, thumbnail, details.lastOrNull { it !in typeLabels })
            }

            pageType == "MUSIC_PAGE_TYPE_PLAYLIST" || browseId.startsWith("VL") -> {
                YtItem.Playlist(
                    playlistId = browseId.removePrefix("VL"),
                    title = title,
                    owner = details.firstOrNull { it !in typeLabels },
                    thumbnail = thumbnail,
                    trackCount =
                        details.firstNotNullOfOrNull {
                            countText
                                .find(
                                    it,
                                )?.groupValues
                                ?.get(1)
                                ?.filter(Char::isDigit)
                                ?.toIntOrNull()
                        },
                )
            }

            else -> {
                null
            }
        }
    }

    @Suppress("ReturnCount")
    fun twoRowItem(renderer: JsonObject): YtItem? {
        val titleRuns = renderer.arr("title", "runs").orEmpty()
        val title = titleRuns.joinToString("") { it.str("text").orEmpty() }.takeIf { it.isNotBlank() } ?: return null
        val subtitleRuns = renderer.objects("subtitle", "runs")
        val details = segments(subtitleRuns)
        val thumbnail = bestThumbnail(renderer.obj("thumbnailRenderer"))
        val watch = renderer.obj("navigationEndpoint", "watchEndpoint")
        if (watch != null) {
            val videoId = watch.str("videoId") ?: return null
            val type = YtVideoType.of(watch.str("watchEndpointMusicSupportedConfigs", "watchEndpointMusicConfig", "musicVideoType"))
            return song(videoId, title, subtitleRuns, thumbnail, type)
        }
        val browse = renderer.obj("navigationEndpoint", "browseEndpoint") ?: return null
        val browseId = browse.str("browseId") ?: return null
        val pageType = browse.str("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType")
        return when {
            pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb_") -> {
                YtItem.Album(
                    browseId = browseId,
                    title = title,
                    artists = artistRefs(subtitleRuns),
                    year = details.firstOrNull { yearText.matches(it) }?.toIntOrNull(),
                    thumbnail = thumbnail,
                    single = details.firstOrNull() in setOf("Single", "EP"),
                )
            }

            pageType == "MUSIC_PAGE_TYPE_ARTIST" -> {
                YtItem.Artist(browseId, title, thumbnail, details.firstOrNull())
            }

            pageType == "MUSIC_PAGE_TYPE_PLAYLIST" || browseId.startsWith("VL") -> {
                YtItem.Playlist(
                    playlistId = browseId.removePrefix("VL"),
                    title = title,
                    owner = details.firstOrNull { it !in typeLabels && it != "Chart" },
                    thumbnail = thumbnail,
                    trackCount =
                        details.firstNotNullOfOrNull {
                            countText
                                .find(
                                    it,
                                )?.groupValues
                                ?.get(1)
                                ?.filter(Char::isDigit)
                                ?.toIntOrNull()
                        },
                )
            }

            else -> {
                null
            }
        }
    }

    fun bestThumbnail(holder: JsonElement?): String? {
        val thumbnails =
            holder
                ?.findAll("thumbnails")
                ?.firstOrNull()
                ?.objects()
                .orEmpty()
        val best = thumbnails.maxByOrNull { (it.str("width")?.toIntOrNull() ?: 0) }?.str("url") ?: return null
        return resize(best, SIZE_LARGE)
    }

    fun resize(
        url: String,
        size: Int,
    ): String =
        if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
            if (sizeSuffix.containsMatchIn(url)) url.replace(sizeSuffix, "=w$size-h$size-l90-rj") else "$url=w$size-h$size-l90-rj"
        } else {
            url
        }

    fun durationMs(text: String?): Long {
        if (text.isNullOrBlank() || !durationText.matches(text.trim())) return 0L
        return text
            .trim()
            .split(":")
            .fold(0L) { total, part -> total * SECONDS_PER_UNIT + (part.toLongOrNull() ?: 0L) } * MS_PER_SECOND
    }

    const val SIZE_SMALL = 226
    const val SIZE_LARGE = 544

    private fun song(
        videoId: String,
        title: String,
        runs: List<JsonObject>,
        thumbnail: String?,
        type: YtVideoType,
    ): YtItem.Song {
        val details = segments(runs)
        val artists =
            artistRefs(runs).ifEmpty {
                listOfNotNull(details.firstOrNull { it !in typeLabels && !durationText.matches(it) }?.let { YtRef(null, it) })
            }
        val album =
            runs
                .firstOrNull { it.str("navigationEndpoint", "browseEndpoint", "browseId")?.startsWith("MPREb_") == true }
                ?.let { YtRef(it.str("navigationEndpoint", "browseEndpoint", "browseId"), it.str("text").orEmpty()) }
        return YtItem.Song(
            videoId = videoId,
            title = title,
            artists = artists,
            album = album,
            durationMs = details.firstNotNullOfOrNull { durationMs(it).takeIf { ms -> ms > 0 } } ?: 0L,
            thumbnail = thumbnail,
            type = type,
        )
    }

    private fun panelSong(renderer: JsonObject): YtItem.Song? {
        val videoId = renderer.str("videoId") ?: return null
        val title = runsText(renderer.obj("title")) ?: return null
        val byline = renderer.objects("longBylineText", "runs").ifEmpty { renderer.objects("shortBylineText", "runs") }
        val type =
            YtVideoType.of(
                renderer.str(
                    "navigationEndpoint",
                    "watchEndpoint",
                    "watchEndpointMusicSupportedConfigs",
                    "watchEndpointMusicConfig",
                    "musicVideoType",
                ),
            )
        val base = song(videoId, title, byline, bestThumbnail(renderer.obj("thumbnail")), type)
        val length = durationMs(runsText(renderer.obj("lengthText")))
        val artists =
            if (artistRefs(byline).isEmpty()) {
                listOfNotNull(segments(byline).firstOrNull()?.let { YtRef(null, it) })
            } else {
                base.artists
            }
        return base.copy(durationMs = if (length > 0) length else base.durationMs, artists = artists)
    }

    private fun carousel(section: JsonObject): YtShelf? {
        val shelf = section.obj("musicCarouselShelfRenderer") ?: return null
        val title =
            runsText(shelf.obj("header", "musicCarouselShelfBasicHeaderRenderer", "title"))
                ?: runsText(shelf.obj("header", "musicCarouselShelfBasicHeaderRenderer", "strapline"))
                ?: return null
        val items = shelf.objects("contents").mapNotNull(::anyItem)
        return if (items.isEmpty()) null else YtShelf(title, items)
    }

    private fun sectionList(response: JsonElement): JsonObject? =
        response.obj("contents", "singleColumnBrowseResultsRenderer", "tabs", 0, "tabRenderer", "content", "sectionListRenderer")
            ?: response.obj("contents", "sectionListRenderer")

    private fun watchTabs(response: JsonElement): List<JsonObject> =
        response.objects(
            "contents",
            "singleColumnMusicWatchNextResultsRenderer",
            "tabbedRenderer",
            "watchNextTabbedResultsRenderer",
            "tabs",
        )

    private fun continuationToken(item: JsonObject): String? =
        item.str("continuationItemRenderer", "continuationEndpoint", "continuationCommand", "token")

    private fun runsText(holder: JsonObject?): String? =
        holder
            ?.objects("runs")
            ?.joinToString("") { it.str("text").orEmpty() }
            ?.takeIf { it.isNotBlank() }
            ?: holder?.str("simpleText")

    private fun refs(runs: List<JsonElement>): List<YtRef> =
        runs
            .filterIsInstance<JsonObject>()
            .mapNotNull { run ->
                val text = run.str("text")?.trim() ?: return@mapNotNull null
                if (text in separators || text.isBlank()) null else YtRef(run.str("navigationEndpoint", "browseEndpoint", "browseId"), text)
            }

    private fun artistRefs(runs: List<JsonObject>): List<YtRef> =
        runs
            .filter { run ->
                val browse = run.obj("navigationEndpoint", "browseEndpoint")
                val pageType = browse.str("browseEndpointContextSupportedConfigs", "browseEndpointContextMusicConfig", "pageType")
                val id = browse.str("browseId")
                pageType == "MUSIC_PAGE_TYPE_ARTIST" || (pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" && id?.startsWith("UC") == true)
            }.map { YtRef(it.str("navigationEndpoint", "browseEndpoint", "browseId"), it.str("text").orEmpty()) }

    private val columnBreak = JsonObject(mapOf("text" to JsonPrimitive(" • ")))

    private fun joinColumns(columns: List<List<JsonObject>>): List<JsonObject> =
        columns.filter { it.isNotEmpty() }.flatMapIndexed { index, runs -> if (index == 0) runs else listOf(columnBreak) + runs }

    private fun segments(runs: List<JsonObject>): List<String> {
        val out = ArrayList<String>()
        val current = StringBuilder()
        runs.forEach { run ->
            val text = run.str("text") ?: return@forEach
            if (text.trim() == "•" || text == " • ") {
                if (current.isNotBlank()) out += current.toString().trim()
                current.clear()
            } else {
                current.append(text)
            }
        }
        if (current.isNotBlank()) out += current.toString().trim()
        return out
    }
}
