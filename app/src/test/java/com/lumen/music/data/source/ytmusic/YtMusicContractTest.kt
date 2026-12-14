package com.lumen.music.data.source.ytmusic

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.network.RateLimitedException
import com.lumen.music.data.source.youtube.AudioCodec
import com.lumen.music.data.source.youtube.YouTubeAudioFormat
import com.lumen.music.data.source.youtube.YouTubeExtractor
import com.lumen.music.data.source.youtube.YouTubeStreamResolver
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class YtMusicContractTest {
    private val server = MockWebServer()
    private val bodies = CopyOnWriteArrayList<JsonObject>()
    private val store = FakeVisitorStore()
    private var override: MockResponse? = null
    private var videos = false
    private val requestedVideos = mutableListOf<String>()
    private lateinit var source: YtMusicMusicSource

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    override?.let { return it }
                    val body = Json.parseToJsonElement(request.body.readUtf8()) as JsonObject
                    bodies += body
                    val endpoint = request.requestUrl!!.encodedPath.removePrefix("/youtubei/v1/")
                    val fixture = fixtureFor(endpoint, body) ?: return jsonResponse("{}")
                    return jsonResponse(ApiFixtures.read(fixture))
                }
            }
        server.start()
        val client = InnerTubeClient(testClient().build(), store, server.url("/"))
        val streams =
            YouTubeStreamResolver(
                YouTubeExtractor { id ->
                    requestedVideos += id
                    listOf(
                        YouTubeAudioFormat("https://rr1.googlevideo.com/low?id=$id", 249, 50_000, AudioCodec.Opus),
                        YouTubeAudioFormat("https://rr1.googlevideo.com/mid?id=$id", 140, 128_000, AudioCodec.Aac),
                        YouTubeAudioFormat("https://rr1.googlevideo.com/high?id=$id", 251, 160_000, AudioCodec.Opus),
                    )
                },
            )
        source = YtMusicMusicSource(client, streams, includeMusicVideos = { videos }, country = { "US" })
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Suppress("CyclomaticComplexMethod")
    private fun fixtureFor(
        endpoint: String,
        body: JsonObject,
    ): String? {
        if (body.containsKey("continuation")) return null
        val browseId = body["browseId"]?.jsonPrimitive?.content
        val params = body["params"]?.jsonPrimitive?.content
        return when (endpoint) {
            "search" -> {
                when (params) {
                    YtSearchFilter.Songs.decodedParams -> "ytmusic/search_songs.json"
                    YtSearchFilter.Albums.decodedParams -> "ytmusic/search_albums.json"
                    YtSearchFilter.Artists.decodedParams -> "ytmusic/search_artists.json"
                    YtSearchFilter.CommunityPlaylists.decodedParams -> "ytmusic/search_playlists.json"
                    else -> "ytmusic/search_top.json"
                }
            }

            "music/get_search_suggestions" -> {
                "ytmusic/suggestions.json"
            }

            "next" -> {
                if (body.containsKey("playlistId")) "ytmusic/radio.json" else "ytmusic/next_song.json"
            }

            "browse" -> {
                when {
                    browseId == "FEmusic_home" -> "ytmusic/home.json"
                    browseId == "FEmusic_charts" -> "ytmusic/charts.json"
                    browseId?.startsWith("UC") == true -> "ytmusic/artist.json"
                    browseId?.startsWith("MPREb_") == true -> "ytmusic/album.json"
                    browseId?.startsWith("MPLYt_") == true -> "ytmusic/lyrics.json"
                    browseId?.startsWith("VL") == true -> "ytmusic/playlist.json"
                    else -> null
                }
            }

            else -> {
                null
            }
        }
    }

    @Test
    fun given_songsSearch_when_search_then_mapsTracksAndSendsWebRemixContext() =
        runTest {
            val tracks = source.search("believer", 0)

            val first = tracks.first()
            assertThat(first.key.value).isEqualTo("ytmusic:Kx7B-XvmFtE")
            assertThat(first.source).isEqualTo(SourceId.YTMUSIC)
            assertThat(first.title).isEqualTo("Believer")
            assertThat(first.artist.name).isEqualTo("Imagine Dragons")
            assertThat(first.artist.key).startsWith("ytmusic:UC")
            assertThat(first.album?.title).isEqualTo("Evolve")
            assertThat(first.durationMs).isEqualTo(205_000)
            assertThat(first.artwork.large).contains("w544-h544")
            val client = (bodies.first()["context"] as JsonObject)["client"] as JsonObject
            assertThat(client["clientName"]?.jsonPrimitive?.content).isEqualTo("WEB_REMIX")
            assertThat(client["gl"]?.jsonPrimitive?.content).isEqualTo("US")
            assertThat(store.saved).isEqualTo("test-visitor")
        }

    @Test
    fun given_firstPage_when_nextPageRequested_then_usesTheStoredContinuation() =
        runTest {
            source.search("believer", 0)

            source.search("believer", 1)

            assertThat(bodies.last().containsKey("continuation")).isTrue()
            assertThat(source.search("never searched", 3)).isEmpty()
        }

    @Test
    fun given_entitySearches_when_searching_then_mapsAlbumsArtistsAndPlaylists() =
        runTest {
            val albums = source.searchAlbums("believer", 0)
            assertThat(albums.first().key).isEqualTo("ytmusic:MPREb_OnwBl6oBRyS")
            assertThat(albums.first().releaseDate?.year).isEqualTo(2023)

            val artists = source.searchArtists("imagine", 0)
            assertThat(artists.single().key).isEqualTo("ytmusic:UC0aXrjVxG5pZr99v77wZdPQ")

            val playlists = source.searchPlaylists("lofi", 0)
            assertThat(playlists.first().key).isEqualTo("ytmusic:PL115iZFgSUHaEbv9Why0FV7jvAN4qREdJ")
            assertThat(playlists.first().owner).isEqualTo("Lofi 747")
        }

    @Test
    fun given_input_when_suggestions_then_returnsQueries() =
        runTest {
            assertThat(source.searchSuggestions("imagine")).containsAtLeast("imagine dragons", "imagine dragons songs").inOrder()
            assertThat(source.searchSuggestions(" ")).isEmpty()
        }

    @Test
    fun given_homeAndCharts_when_loaded_then_buildShelvesAndChartPlaylists() =
        runTest {
            val shelves = source.homeFeed()
            assertThat(shelves.map { it.title }).containsAtLeast("Band Baaja Baraat", "Old School Romance")
            assertThat(shelves.all { it.items.isNotEmpty() }).isTrue()

            val charts = source.charts("US")
            assertThat(charts.map { it.key }).contains("ytmusic:PL4fGSI1pDJn4yCNzulPkUbxgr4pl0gmI-")
            val form = bodies.last()["formData"] as JsonObject
            assertThat(form.toString()).contains("US")
        }

    @Test
    fun given_artistPage_when_loaded_then_mapsAlbumsAndRelatedArtists() =
        runTest {
            val artist = source.artist("UC0aXrjVxG5pZr99v77wZdPQ")
            assertThat(artist?.name).isEqualTo("Imagine Dragons")

            val albums = source.artistAlbums("UC0aXrjVxG5pZr99v77wZdPQ", 0)
            assertThat(albums.map { it.key }).containsAtLeast("ytmusic:MPREb_WOqUMNyA4PV", "ytmusic:MPREb_qu92Ww5nIuj")
            assertThat(source.artistAlbums("UC0aXrjVxG5pZr99v77wZdPQ", 1)).isEmpty()

            val related = source.relatedArtists("UC0aXrjVxG5pZr99v77wZdPQ")
            assertThat(related.map { it.key }).contains("ytmusic:UCqR2ATuiV-PN2fWzuRYjcbg")

            assertThat(source.artistTracks("UC0aXrjVxG5pZr99v77wZdPQ", 0)).isNotEmpty()
        }

    @Test
    fun given_album_when_loaded_then_readsHeaderAndTracks() =
        runTest {
            val album = source.album("MPREb_test")

            assertThat(album?.title).isEqualTo("Evolve")
            assertThat(album?.artist?.name).isEqualTo("Imagine Dragons")
            assertThat(album?.releaseDate?.year).isEqualTo(2017)
            assertThat(album?.tracks?.first()?.title).isEqualTo("Next To Me")
            assertThat(
                album
                    ?.tracks
                    ?.first()
                    ?.key
                    ?.value,
            ).isEqualTo("ytmusic:-C_rvt0SwLE")
            assertThat(album?.tracks?.first()?.durationMs).isEqualTo(231_000)
            assertThat(album?.shareUrl).contains("OLAK5uy_")
        }

    @Test
    fun given_playlist_when_loaded_then_readsTitleAndTracks() =
        runTest {
            val playlist = source.playlist("PL115iZFgSUHaEbv9Why0FV7jvAN4qREdJ")

            assertThat(playlist?.title).isEqualTo("Sad Lofi songs💔")
            assertThat(playlist?.tracks).isNotEmpty()
            assertThat(bodies.mapNotNull { it["browseId"]?.jsonPrimitive?.content }).contains("VLPL115iZFgSUHaEbv9Why0FV7jvAN4qREdJ")
        }

    @Test
    fun given_seed_when_radio_then_requestsRdamvmQueue() =
        runTest {
            val radio = source.radio(testTrack(SourceId.YTMUSIC, "Kx7B-XvmFtE"))

            assertThat(radio.map { it.title }).containsAtLeast("Believer", "Bones")
            assertThat(radio.first().durationMs).isEqualTo(217_000)
            assertThat(bodies.last()["playlistId"]?.jsonPrimitive?.content).isEqualTo("RDAMVMKx7B-XvmFtE")
        }

    @Test
    fun given_track_when_lyrics_then_followsTheLyricsTab() =
        runTest {
            val lyrics = source.lyrics(testTrack(SourceId.YTMUSIC, "Kx7B-XvmFtE"))

            assertThat(lyrics?.lines?.first()?.text).startsWith("First things first")
            assertThat(lyrics?.provider).isEqualTo("YouTube Music · Musixmatch")
            assertThat(bodies.last()["browseId"]?.jsonPrimitive?.content).isEqualTo("MPLYt_q16Gzaa1WK8-4")
        }

    @Test
    fun given_videoId_when_track_then_readsFromTheWatchQueue() =
        runTest {
            val track = source.track("Kx7B-XvmFtE")

            assertThat(track?.title).isEqualTo("Believer")
        }

    @Test
    fun given_quality_when_streamUri_then_picksAudioFormatForTheVideo() =
        runTest {
            val high = source.streamUri(testTrack(SourceId.YTMUSIC, "Kx7B-XvmFtE"), AudioQuality.High)
            val low = source.streamUri(testTrack(SourceId.YTMUSIC, "Kx7B-XvmFtE"), AudioQuality.Low)

            assertThat(high).contains("/high?")
            assertThat(low).contains("/mid?")
            assertThat(requestedVideos).containsExactly("Kx7B-XvmFtE", "Kx7B-XvmFtE")
        }

    @Test
    fun given_links_when_parsed_then_recognisesPlaylistsAlbumsAndVideos() {
        assertThat(YtMusicLinks.parse("https://music.youtube.com/playlist?list=PL115iZFgSUHaEbv9Why0FV7jvAN4qREdJ"))
            .isEqualTo(YtMusicLink.PlaylistLink("PL115iZFgSUHaEbv9Why0FV7jvAN4qREdJ"))
        assertThat(
            YtMusicLinks.parse("https://music.youtube.com/browse/MPREb_OnwBl6oBRyS"),
        ).isEqualTo(YtMusicLink.AlbumLink("MPREb_OnwBl6oBRyS"))
        assertThat(YtMusicLinks.parse("https://youtu.be/Kx7B-XvmFtE")).isEqualTo(YtMusicLink.VideoLink("Kx7B-XvmFtE"))
        assertThat(YtMusicLinks.parse("https://www.youtube.com/watch?v=Kx7B-XvmFtE&list=RDKx7B-XvmFtE"))
            .isEqualTo(YtMusicLink.VideoLink("Kx7B-XvmFtE"))
        assertThat(YtMusicLinks.parse("https://example.com/watch?v=Kx7B-XvmFtE")).isNull()
    }

    @Test
    fun given_429_when_searching_then_reportsRateLimit() {
        override = jsonResponse("{}", code = 429)

        assertThrows(RateLimitedException::class.java) { runBlocking { source.search("x", 0) } }
    }

    private class FakeVisitorStore : VisitorDataStore {
        var saved: String? = null

        override suspend fun locale(): InnerTubeLocale = InnerTubeLocale("US", visitorData = saved)

        override suspend fun saveVisitorData(value: String) {
            saved = value
        }
    }
}
