package com.lumen.music.data.source.jamendo

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.network.SourceApiException
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.RoutingDispatcher
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class JamendoContractTest {
    private val server = MockWebServer()
    private val dispatcher =
        RoutingDispatcher(
            mapOf(
                "/v3.0/tracks/" to "jamendo/tracks_popular.json",
                "/v3.0/artists/" to "jamendo/artists.json",
                "/v3.0/albums/" to "jamendo/albums.json",
                "/v3.0/albums/tracks/" to "jamendo/album_tracks.json",
                "/v3.0/playlists/" to "jamendo/playlists.json",
                "/v3.0/playlists/tracks/" to "jamendo/playlist_tracks.json",
            ),
        )
    private val clock = MutableClock()
    private lateinit var source: JamendoMusicSource

    @Before
    fun setUp() {
        server.dispatcher = dispatcher
        server.start()
        val client = testClient().addInterceptor(JamendoInterceptor("test-client")).build()
        val api = retrofitApi(server.url("/v3.0/").toString(), client, JamendoApi::class.java)
        source = JamendoMusicSource(api, clock)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun lastTracksQuery(name: String): String? = dispatcher.lastRequestTo("/v3.0/tracks/").requestUrl!!.queryParameter(name)

    @Test
    fun given_popularFixture_when_trending_then_mapsTrackFieldsAndSendsClientId() =
        runTest {
            val tracks = source.trending(0)

            assertThat(tracks.map { it.key.value }).containsExactly("jamendo:2069449", "jamendo:1538710", "jamendo:1593988").inOrder()
            val first = tracks.first()
            assertThat(first.source).isEqualTo(SourceId.JAMENDO)
            assertThat(first.title).isEqualTo("Cosmic Inspiration")
            assertThat(first.artist.key).isEqualTo("jamendo:527486")
            assertThat(first.artist.name).isEqualTo("ZaharVips")
            assertThat(first.album?.key).isEqualTo("jamendo:534717")
            assertThat(first.album?.title).isEqualTo("Future Bass")
            assertThat(first.durationMs).isEqualTo(130_000)
            assertThat(first.genre).isEqualTo("Futurebass")
            assertThat(first.license?.name).isEqualTo("CC BY-NC-SA 3.0")
            assertThat(first.license?.url).isEqualTo("http://creativecommons.org/licenses/by-nc-sa/3.0/")
            assertThat(first.shareUrl).isEqualTo("https://www.jamendo.com/track/2069449")
            assertThat(first.artwork.small).contains("width=200")
            assertThat(first.artwork.large).contains("width=600")
            assertThat(first.playCount).isEqualTo(29637)
            assertThat(tracks[2].genre).isEqualTo("Chillhop")
            assertThat(lastTracksQuery("client_id")).isEqualTo("test-client")
            assertThat(lastTracksQuery("format")).isEqualTo("json")
            assertThat(lastTracksQuery("order")).isEqualTo("popularity_week")
            assertThat(lastTracksQuery("audioformat")).isEqualTo("mp32")
        }

    @Test
    fun given_genres_when_trendingByGenre_then_usesTagsOrFuzzyTags() =
        runTest {
            source.trendingByGenre(GenreCatalog.Genres.first { it.id == "lofi" }, 0)
            assertThat(lastTracksQuery("tags")).isEqualTo("lofi")
            assertThat(lastTracksQuery("fuzzytags")).isNull()

            source.trendingByGenre(GenreCatalog.Genres.first { it.id == "chill" }, 1)
            assertThat(lastTracksQuery("tags")).isNull()
            assertThat(lastTracksQuery("fuzzytags")).isEqualTo("chillout lounge")
            assertThat(lastTracksQuery("offset")).isEqualTo("20")
        }

    @Test
    fun given_queries_when_freshFindsAndNewReleases_then_sendsDateRangeAndReleaseOrder() =
        runTest {
            source.freshFinds(0)
            assertThat(lastTracksQuery("datebetween")).isEqualTo("2026-08-12_2026-12-10")

            source.newReleases(GenreCatalog.Genres.filter { it.id in setOf("jazz", "house") }, 0)
            assertThat(lastTracksQuery("order")).isEqualTo("releasedate_desc")
            assertThat(lastTracksQuery("fuzzytags")).isEqualTo("jazz house")
        }

    @Test
    fun given_searchFixtures_when_searching_then_mapsArtistsAlbumsAndPlaylists() =
        runTest {
            dispatcher.inline["/v3.0/tracks/"] = jsonResponse(ApiFixtures.read("jamendo/tracks_search.json"))

            val tracks = source.search("lofi", 0)
            val artists = source.searchArtists("moon", 0)
            val albums = source.searchAlbums("broken", 0)
            val playlists = source.searchPlaylists("chill", 0)

            assertThat(tracks.first().title).isEqualTo("Master Beat inside Lofi")
            assertThat(lastTracksQuery("search")).isEqualTo("lofi")
            assertThat(artists.map { it.name }).containsExactly("Sweet Orange Music", "Gio 22/6", "Crackers").inOrder()
            assertThat(artists.first().avatar.isEmpty).isTrue()
            assertThat(artists[1].avatar.medium).contains("width=400")
            assertThat(dispatcher.lastRequestTo("/v3.0/artists/").requestUrl!!.queryParameter("namesearch")).isEqualTo("moon")
            assertThat(albums.first().title).isEqualTo("Broken Heart")
            assertThat(albums.first().releaseDate.toString()).isEqualTo("2026-07-09")
            assertThat(playlists.map { it.owner }).containsExactly("curator", "jdhall75", "sleeva").inOrder()
        }

    @Test
    fun given_albumTracksWithStringNumbers_when_album_then_parsesLeniently() =
        runTest {
            val album = source.album("534717")

            assertThat(album?.title).isEqualTo("Future Bass")
            assertThat(album?.artist?.name).isEqualTo("ZaharVips")
            assertThat(album?.tracks).hasSize(7)
            assertThat(album?.tracks?.first()?.durationMs).isEqualTo(130_000)
            assertThat(
                album
                    ?.tracks
                    ?.first()
                    ?.artist
                    ?.key,
            ).isEqualTo("jamendo:527486")
            assertThat(
                album
                    ?.tracks
                    ?.first()
                    ?.album
                    ?.key,
            ).isEqualTo("jamendo:534717")
            assertThat(
                album
                    ?.tracks
                    ?.first()
                    ?.artwork
                    ?.large,
            ).contains("width=600")
        }

    @Test
    fun given_playlistTracks_when_playlist_then_mapsTracksInPositionOrder() =
        runTest {
            val playlist = source.playlist("100276")

            assertThat(playlist?.title).isEqualTo("chillout")
            assertThat(playlist?.owner).isEqualTo("sleeva")
            assertThat(playlist?.tracks?.map { it.title }).containsExactly("burn", "experience I", "empty").inOrder()
            assertThat(
                playlist
                    ?.tracks
                    ?.first()
                    ?.artist
                    ?.name,
            ).isEqualTo("Grace Valhalla")
        }

    @Test
    fun given_artistQueries_when_loadingArtistPage_then_usesArtistIdAndSingleType() =
        runTest {
            val artist = source.artist("527486")
            source.artistTracks("527486", 0)
            assertThat(lastTracksQuery("artist_id")).isEqualTo("527486")
            assertThat(lastTracksQuery("order")).isEqualTo("popularity_total")
            source.artistSingles("527486", 0)
            assertThat(lastTracksQuery("type")).isEqualTo("single")

            assertThat(artist?.name).isEqualTo("Sweet Orange Music")
            assertThat(source.relatedArtists("527486")).isEmpty()
        }

    @Test
    fun given_tagGenre_when_popularArtists_then_collectsDistinctArtistsFromTracks() =
        runTest {
            dispatcher.inline["/v3.0/artists/"] = jsonResponse(ApiFixtures.read("jamendo/artist.json"))

            val artists = source.popularArtists(GenreCatalog.Genres.first { it.id == "electronic" }, 0)

            assertThat(artists.map { it.name }).containsExactly("ZaharVips")
            assertThat(lastTracksQuery("tags")).isEqualTo("electronic")
            assertThat(dispatcher.lastRequestTo("/v3.0/artists/").requestUrl!!.queryParameter("id")).isEqualTo(ARTIST_IDS)
        }

    @Test
    fun given_lyricsFixture_when_lyrics_then_returnsPlainLines() =
        runTest {
            dispatcher.inline["/v3.0/tracks/"] = jsonResponse(ApiFixtures.read("jamendo/track_lyrics.json"))

            val lyrics = source.lyrics(testTrack(SourceId.JAMENDO, "1214935"))

            assertThat(lyrics?.synced).isFalse()
            assertThat(lyrics?.provider).isEqualTo("Jamendo")
            assertThat(lyrics?.lines?.first()?.text).isEqualTo("There's not a single day that passes,")
            assertThat(lastTracksQuery("include")).isEqualTo("lyrics")
        }

    @Test
    fun given_quality_when_streamUri_then_requestsMatchingAudioFormat() =
        runTest {
            val uri = source.streamUri(testTrack(SourceId.JAMENDO, "2069449"), AudioQuality.Low)

            assertThat(uri).startsWith("https://prod-1.storage.jamendo.com/?trackid=2069449")
            assertThat(lastTracksQuery("audioformat")).isEqualTo("mp31")
            assertThat(lastTracksQuery("id")).isEqualTo("2069449")
            assertThat(JamendoMusicSource.streamFormat(AudioQuality.VeryHigh)).isEqualTo("mp32")
        }

    @Test
    fun given_veryHighQuality_when_downloadUri_then_asksForFlacAndUsesTheDownloadLink() =
        runTest {
            val uri = source.downloadUri(testTrack(SourceId.JAMENDO, "2069449"), AudioQuality.VeryHigh)

            assertThat(lastTracksQuery("audiodlformat")).isEqualTo("flac")
            assertThat(uri).contains("/download/track/2069449/")
        }

    @Test
    fun given_highQuality_when_downloadUri_then_usesTheStreamFile() =
        runTest {
            val uri = source.downloadUri(testTrack(SourceId.JAMENDO, "2069449"), AudioQuality.High)

            assertThat(uri).startsWith("https://prod-1.storage.jamendo.com/?trackid=2069449")
            assertThat(lastTracksQuery("audiodlformat")).isNull()
        }

    @Test
    fun given_failedHeader_when_calling_then_throwsSourceApiException() {
        dispatcher.inline["/v3.0/tracks/"] = jsonResponse(ApiFixtures.read("jamendo/error_invalid_client.json"))

        val error = assertThrows(SourceApiException::class.java) { kotlinx.coroutines.runBlocking { source.trending(0) } }

        assertThat(error.code).isEqualTo(5)
        assertThat(error.source).isEqualTo(SourceId.JAMENDO)
    }

    @Test
    fun given_minimalPayload_when_mapping_then_optionalFieldsFallBack() =
        runTest {
            dispatcher.inline["/v3.0/tracks/"] =
                jsonResponse(
                    """{"headers":{"status":"success","code":0},"results":[""" +
                        """{"id":7,"name":"Bare","duration":"61","audio":"https://a/7"},{"id":"8","name":"No audio"}]}""",
                )

            val tracks = source.trending(0)

            val bare = tracks.single()
            assertThat(bare.key.value).isEqualTo("jamendo:7")
            assertThat(bare.durationMs).isEqualTo(61_000)
            assertThat(bare.album).isNull()
            assertThat(bare.license).isNull()
            assertThat(bare.genre).isNull()
            assertThat(bare.artwork.isEmpty).isTrue()
        }

    @Test
    fun given_artistGenres_when_relatedArtists_then_poolsByTopTagsAndExcludesSelf() =
        runTest {
            dispatcher.inline["/v3.0/artists/"] =
                jsonResponse(
                    """{"headers":{"status":"success","code":0},"results":[""" +
                        """{"id":"460908","name":"Joystock"},{"id":"508325","name":"LoveRecycle"}]}""",
                )

            val related = source.relatedArtists("527486")

            assertThat(related.map { it.name }).containsExactly("LoveRecycle", "Joystock").inOrder()
            assertThat(related.first().shareUrl).isEqualTo("https://www.jamendo.com/artist/508325")
            val trackRequests = dispatcher.requests.filter { it.requestUrl?.encodedPath == "/v3.0/tracks/" }
            assertThat(trackRequests.first().requestUrl!!.queryParameter("artist_id")).isEqualTo("527486")
            assertThat(trackRequests.last().requestUrl!!.queryParameter("fuzzytags")).isEqualTo("futurebass electronic indierock")
            assertThat(dispatcher.lastRequestTo("/v3.0/artists/").requestUrl!!.queryParameter("id")).isEqualTo("508325 460908")
        }

    @Test
    fun given_untaggedArtist_when_relatedArtists_then_emptyWithoutPoolRequest() =
        runTest {
            dispatcher.inline["/v3.0/tracks/"] =
                jsonResponse("""{"headers":{"status":"success","code":0},"results":[{"id":7,"name":"Bare","audio":"https://a/7"}]}""")

            assertThat(source.relatedArtists("1")).isEmpty()
            assertThat(dispatcher.requests.count { it.requestUrl?.encodedPath == "/v3.0/tracks/" }).isEqualTo(1)
        }

    private companion object {
        const val ARTIST_IDS = "527486 508325 460908"
    }
}
