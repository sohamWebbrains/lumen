package com.lumen.music.data.source.saavn

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.network.RateLimitedException
import com.lumen.music.data.network.RegionBlockedException
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class SaavnContractTest {
    private val server = MockWebServer()
    private val calls =
        mutableMapOf(
            "search.getResults" to "saavn/search.json",
            "search.getAlbumResults" to "saavn/search_albums.json",
            "search.getArtistResults" to "saavn/search_artists.json",
            "search.getPlaylistResults" to "saavn/search_playlists.json",
            "autocomplete.get" to "saavn/autocomplete.json",
            "content.getTopSearches" to "saavn/top_searches.json",
            "content.getTrending" to "saavn/trending.json",
            "content.getCharts" to "saavn/charts.json",
            "webapi.getLaunchData" to "saavn/launch.json",
            "song.getDetails" to "saavn/song.json",
            "content.getAlbumDetails" to "saavn/album.json",
            "playlist.getDetails" to "saavn/playlist.json",
            "artist.getArtistPageDetails" to "saavn/artist_by_id.json",
            "webradio.createEntityStation" to "saavn/radio_create.json",
            "webradio.getSong" to "saavn/radio_songs.json",
            "lyrics.getLyrics" to "saavn/lyrics.json",
        )
    private val inline = mutableMapOf<String, MockResponse>()
    private val requests = CopyOnWriteArrayList<RecordedRequest>()
    private lateinit var source: SaavnMusicSource

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request
                    val call = request.requestUrl?.queryParameter("__call").orEmpty()
                    inline[call]?.let { return it }
                    val fixture = calls[call] ?: return jsonResponse("[]")
                    return jsonResponse(ApiFixtures.read(fixture))
                }
            }
        server.start()
        val client = testClient().addInterceptor(SaavnInterceptor("test-agent") { setOf("hindi", "english") }).build()
        source = SaavnMusicSource(retrofitApi(server.url("/").toString(), client, SaavnApi::class.java))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun last(call: String): RecordedRequest = requests.last { it.requestUrl?.queryParameter("__call") == call }

    @Test
    fun given_searchFixture_when_search_then_mapsSongsAndSendsCommonParams() =
        runTest {
            val tracks = source.search("believer", 0)

            assertThat(tracks).isNotEmpty()
            val first = tracks.first()
            assertThat(first.key.value).isEqualTo("saavn:BeXBcbVK")
            assertThat(first.source).isEqualTo(SourceId.SAAVN)
            assertThat(first.title).isEqualTo("Believer")
            assertThat(first.artist.name).isEqualTo("Imagine Dragons")
            assertThat(first.album?.key).isEqualTo("saavn:13435951")
            assertThat(first.durationMs).isEqualTo(204_000)
            val url = last("search.getResults").requestUrl!!
            assertThat(url.queryParameter("q")).isEqualTo("believer")
            assertThat(url.queryParameter("p")).isEqualTo("1")
            assertThat(url.queryParameter("_format")).isEqualTo("json")
            assertThat(url.queryParameter("ctx")).isEqualTo("web6dot0")
            assertThat(last("search.getResults").getHeader("Cookie")).contains("hindi")
        }

    @Test
    fun given_entitySearches_when_searching_then_mapsAlbumsArtistsAndPlaylists() =
        runTest {
            assertThat(source.searchAlbums("believer", 0).first().key).isEqualTo("saavn:14799536")
            assertThat(source.searchArtists("arijit", 0).first().name).isEqualTo("Arijit Singh")
            val playlists = source.searchPlaylists("lofi", 0)
            assertThat(playlists.first().key).isEqualTo("saavn:1214335916")
            assertThat(playlists.map { it.title }).contains("Bhakti Bhajan - Lofi & New Age Vibes")
        }

    @Test
    fun given_queries_when_suggestions_then_usesAutocompleteOrTopSearches() =
        runTest {
            assertThat(source.searchSuggestions("arijit")).contains("Arijit Singh")
            assertThat(source.searchSuggestions("")).contains("Saiyaara")
        }

    @Test
    fun given_trendingFixture_when_trending_then_returnsSongsOnFirstPageOnly() =
        runTest {
            val tracks = source.trending(0)

            assertThat(tracks.first().key.value).isEqualTo("saavn:IPYbcAPa")
            assertThat(source.trending(1)).isEmpty()
        }

    @Test
    fun given_songDetails_when_track_then_unescapesTitle() =
        runTest {
            val track = source.track("QcfFd62t")

            assertThat(track?.title).isEqualTo("Tu Mil Jaaye (From \"KING\")")
            assertThat(track?.durationMs).isEqualTo(315_000)
        }

    @Test
    fun given_missingSong_when_track_then_returnsNull() =
        runTest {
            calls["song.getDetails"] = "saavn/song_missing.json"

            assertThat(source.track("nope")).isNull()
        }

    @Test
    fun given_albumAndPlaylist_when_loaded_then_includeTracks() =
        runTest {
            val album = source.album("82860841")
            assertThat(album?.title).isEqualTo("Tu Mil Jaaye (From \"KING\")")
            assertThat(album?.tracks).hasSize(1)

            val playlist = source.playlist("1214335916")
            assertThat(playlist?.title).isEqualTo("Lofi India Hits")
            assertThat(playlist?.tracks?.first()?.title).isEqualTo("Yeh Vaada Raha (Lofi Flip)")
        }

    @Test
    fun given_missingAlbum_when_album_then_returnsNull() =
        runTest {
            calls["content.getAlbumDetails"] = "saavn/album_missing.json"

            assertThat(source.album("0")).isNull()
        }

    @Test
    fun given_artistPage_when_loadingArtist_then_mapsProfileSongsAndAlbums() =
        runTest {
            val artist = source.artist("459320")
            assertThat(artist?.name).isEqualTo("Arijit Singh")
            assertThat(artist?.followers).isEqualTo(110_495_851)
            assertThat(source.artistTracks("459320", 0)).hasSize(5)
            assertThat(source.artistTracks("459320", 1)).isEmpty()
            assertThat(source.artistAlbums("459320", 0)).isNotEmpty()
            assertThat(last("artist.getArtistPageDetails").requestUrl!!.queryParameter("artistId")).isEqualTo("459320")
        }

    @Test
    fun given_launchData_when_homeFeedAndCharts_then_buildShelvesInModuleOrder() =
        runTest {
            val shelves = source.homeFeed()
            assertThat(shelves).isNotEmpty()
            assertThat(shelves.first().title).isEqualTo("Trending Now")
            assertThat(shelves.all { it.source == SourceId.SAAVN }).isTrue()
            assertThat(shelves.flatMap { it.items }.any { it is ShelfItem.PlaylistItem }).isTrue()

            val charts = source.charts("IN")
            assertThat(charts.first().key).isEqualTo("saavn:1134543272")
            assertThat(charts.first().title).isEqualTo("Hindi: India Superhits Top 50")
        }

    @Test
    fun given_seed_when_radio_then_createsAndroidStationAndSkipsTheSeed() =
        runTest {
            val radio = source.radio(testTrack(SourceId.SAAVN, "QcfFd62t"))

            assertThat(radio).isNotEmpty()
            assertThat(radio.none { it.key.rawId == "QcfFd62t" }).isTrue()
            val create = last("webradio.createEntityStation").requestUrl!!
            assertThat(create.queryParameter("ctx")).isEqualTo("android")
            assertThat(create.queryParameter("entity_id")).isEqualTo("[\"QcfFd62t\"]")
            assertThat(last("webradio.getSong").requestUrl!!.queryParameter("stationid")).startsWith("TCLnaXP578")
        }

    @Test
    fun given_lyricsFixture_when_lyrics_then_splitsLineBreaks() =
        runTest {
            val lyrics = source.lyrics(testTrack(SourceId.SAAVN, "QcfFd62t"))

            assertThat(lyrics?.synced).isFalse()
            assertThat(lyrics?.lines?.map { it.text }).containsAtLeast("First line here", "Second line here").inOrder()
            assertThat(lyrics?.provider).isEqualTo("JioSaavn")
        }

    @Test
    fun given_search_when_streamUri_then_decryptsAndAppliesQuality() =
        runTest {
            calls["song.getDetails"] = "saavn/song_stream.json"

            val url = source.streamUri(testTrack(SourceId.SAAVN, "BeXBcbVK"), AudioQuality.High)

            assertThat(url).isEqualTo("https://aac.saavncdn.com/248/46944eb7b4b31f5b0abf5eb2e1be2d2a_320.mp4")
        }

    @Test
    fun given_403_when_searching_then_reportsRegionBlocked() {
        inline["search.getResults"] = jsonResponse("{}", code = 403)

        assertThrows(RegionBlockedException::class.java) { kotlinx.coroutines.runBlocking { source.search("x", 0) } }
    }

    @Test
    fun given_regionMessage_when_searching_then_reportsRegionBlocked() {
        inline["search.getResults"] =
            jsonResponse("""{"status":"failure","error":{"msg":"This content is not available in your country"}}""")

        assertThrows(RegionBlockedException::class.java) { kotlinx.coroutines.runBlocking { source.search("x", 0) } }
    }

    @Test
    fun given_429_when_searching_then_reportsRateLimit() {
        inline["search.getResults"] = jsonResponse("{}", code = 429)

        assertThrows(RateLimitedException::class.java) { kotlinx.coroutines.runBlocking { source.search("x", 0) } }
    }

    @Test
    fun given_links_when_parsed_then_recognisesSongsAlbumsAndPlaylists() {
        assertThat(SaavnLinks.parse("https://www.jiosaavn.com/song/believer/Mg0zcxdSYXg")?.type).isEqualTo(SaavnLinkType.Song)
        assertThat(SaavnLinks.parse("https://www.jiosaavn.com/album/evolve/PBkL6wGhUxs_")?.token).isEqualTo("PBkL6wGhUxs_")
        assertThat(SaavnLinks.parse("https://www.jiosaavn.com/featured/lofi-india-hits/Kx4Ln8,Cqn7c2,jyc7iCs8g__")?.type)
            .isEqualTo(SaavnLinkType.Playlist)
        assertThat(SaavnLinks.parse("https://example.com/song/x/y")).isNull()
        assertThat(source.canImport("https://www.jiosaavn.com/song/believer/Mg0zcxdSYXg")).isTrue()
    }

    @Test
    fun given_playlistLink_when_importPlaylist_then_usesWebApiGetWithToken() =
        runTest {
            calls["webapi.get"] = "saavn/link_playlist.json"

            val playlist = source.importPlaylist("https://www.jiosaavn.com/featured/lofi-india-hits/Kx4Ln8,Cqn7c2,jyc7iCs8g__")

            assertThat(playlist).isNotNull()
            val url = last("webapi.get").requestUrl!!
            assertThat(url.queryParameter("type")).isEqualTo("playlist")
            assertThat(url.queryParameter("token")).isEqualTo("Kx4Ln8,Cqn7c2,jyc7iCs8g__")
        }
}
