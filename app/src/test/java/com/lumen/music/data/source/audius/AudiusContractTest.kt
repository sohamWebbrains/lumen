package com.lumen.music.data.source.audius

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.testutil.InMemoryHostStore
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.RoutingDispatcher
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test

class AudiusContractTest {
    private val server = MockWebServer()
    private val dispatcher =
        RoutingDispatcher(
            mapOf(
                "/v1/tracks/trending" to "audius/tracks_trending.json",
                "/v1/tracks/trending/underground" to "audius/tracks_trending_underground.json",
                "/v1/tracks/search" to "audius/tracks_search.json",
                "/v1/users/search" to "audius/users_search.json",
                "/v1/playlists/search" to "audius/playlists_search.json",
                "/v1/search/autocomplete" to "audius/search_autocomplete.json",
                "/v1/tracks/ZRRBr6" to "audius/track.json",
                "/v1/users/2zWwGoZ" to "audius/user.json",
                "/v1/users/2zWwGoZ/tracks" to "audius/user_tracks.json",
                "/v1/users/2zWwGoZ/albums" to "audius/user_albums.json",
                "/v1/users/2zWwGoZ/related" to "audius/users_related.json",
                "/v1/playlists/nqZmb" to "audius/playlist.json",
                "/v1/playlists/nqZmb/tracks" to "audius/playlist_tracks.json",
            ),
        )
    private val clock = MutableClock()
    private lateinit var source: AudiusMusicSource
    private lateinit var host: String

    @Before
    fun setUp() {
        server.dispatcher = dispatcher
        server.start()
        host = server.url("/").toString().trimEnd('/')
        val provider = AudiusHostProvider(discovery = { listOf(host) }, store = InMemoryHostStore(), clock = clock)
        val client =
            testClient()
                .addInterceptor(AudiusAppNameInterceptor("Lumen"))
                .addInterceptor(AudiusHostInterceptor(provider))
                .build()
        val api = retrofitApi(AudiusApi.PLACEHOLDER_BASE_URL, client, AudiusApi::class.java)
        source = AudiusMusicSource(api, provider, "Lumen", clock)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun given_trendingFixture_when_trending_then_mapsTracksAndSendsAppName() =
        runTest {
            val tracks = source.trending(page = 1)

            assertThat(tracks.map { it.key.value }).containsExactly("audius:ZRRBr6", "audius:JZ3BbX6", "audius:35a9O3M").inOrder()
            val first = tracks.first()
            assertThat(first.source).isEqualTo(SourceId.AUDIUS)
            assertThat(first.title).isEqualTo("ya twin (your mom edition)")
            assertThat(first.artist.name).isEqualTo("Ronnie Stelly")
            assertThat(first.artist.key).isEqualTo("audius:2zWwGoZ")
            assertThat(first.durationMs).isEqualTo(114_000)
            assertThat(first.genre).isEqualTo("Dubstep")
            assertThat(first.artwork.large).endsWith("/1000x1000.jpg")
            assertThat(first.artwork.small).endsWith("/150x150.jpg")
            assertThat(first.artwork.mirrors).isNotEmpty()
            assertThat(first.shareUrl).isEqualTo("https://audius.co/ronniestelly/ya-twin-your-mom-edition")
            assertThat(first.releaseDate.toString()).isEqualTo("2026-12-04")
            val request = dispatcher.lastRequestTo("/v1/tracks/trending").requestUrl!!
            assertThat(request.queryParameter("app_name")).isEqualTo("Lumen")
            assertThat(request.queryParameter("offset")).isEqualTo("20")
            assertThat(request.queryParameter("limit")).isEqualTo("20")
        }

    @Test
    fun given_genre_when_trendingByGenre_then_passesAudiusGenreName() =
        runTest {
            source.trendingByGenre(GenreCatalog.Genres.first { it.id == "hiphop" }, 0)

            assertThat(dispatcher.lastRequestTo("/v1/tracks/trending").requestUrl!!.queryParameter("genre")).isEqualTo("Hip-Hop/Rap")
        }

    @Test
    fun given_undergroundFixture_when_freshFinds_then_readsUndergroundTrending() =
        runTest {
            val tracks = source.freshFinds(0)

            assertThat(tracks).hasSize(3)
            assertThat(tracks.first().artist.name).isEqualTo("Behind Stories")
        }

    @Test
    fun given_searchFixtures_when_searching_then_mapsTracksArtistsPlaylistsAndAlbums() =
        runTest {
            val tracks = source.search("lofi", 0)
            val artists = source.searchArtists("lofi", 0)
            val playlists = source.searchPlaylists("lofi", 0)
            val albums = source.searchAlbums("lofi", 0)

            assertThat(tracks.map { it.title }).contains("Lofi")
            assertThat(dispatcher.lastRequestTo("/v1/tracks/search").requestUrl!!.queryParameter("query")).isEqualTo("lofi")
            assertThat(artists.map { it.name }).containsExactly("Lofi", "Lofi Hip-Hop Radio / YoruYoru", "Lofi Army").inOrder()
            assertThat(playlists.map { it.key }).containsExactly("audius:nqZmb", "audius:RKxOQ", "audius:ebd1O").inOrder()
            assertThat(playlists.first().title).isEqualTo("Lo-Fi Nights")
            assertThat(albums.map { it.title }).containsExactly("LoFi Dolls S1", "LoFi Lazy Jazzy S3", "LoFi Ochitsuke S2").inOrder()
        }

    @Test
    fun given_trackAndUserFixtures_when_lookingUp_then_mapsDetails() =
        runTest {
            val track = source.track("ZRRBr6")
            val artist = source.artist("2zWwGoZ")

            assertThat(track?.title).isEqualTo("ya twin (your mom edition)")
            assertThat(artist?.name).isEqualTo("Ronnie Stelly")
            assertThat(artist?.followers).isEqualTo(115)
            assertThat(artist?.cover?.large).endsWith("/2000x.jpg")
            assertThat(artist?.avatar?.medium).endsWith("/480x480.jpg")
            assertThat(artist?.bio).startsWith("Singer/Songwriter")
        }

    @Test
    fun given_artistFixtures_when_loadingArtistPage_then_sortsByPlaysAndMapsAlbumsAndRelated() =
        runTest {
            val popular = source.artistTracks("2zWwGoZ", 0)
            val singles = source.artistSingles("2zWwGoZ", 0)
            val albums = source.artistAlbums("2zWwGoZ", 0)
            val related = source.relatedArtists("2zWwGoZ")

            assertThat(popular).hasSize(3)
            assertThat(singles).hasSize(3)
            val sorts =
                dispatcher.requests
                    .filter {
                        it.requestUrl?.encodedPath == "/v1/users/2zWwGoZ/tracks"
                    }.map { it.requestUrl!!.queryParameter("sort") }
            assertThat(sorts).containsExactly("plays", "date").inOrder()
            assertThat(albums.single().title).isEqualTo("Is This One Of My Episodes")
            assertThat(related.map { it.name }).containsExactly("Yokochi San", "Jorei", "Bermuda").inOrder()
        }

    @Test
    fun given_playlistFixture_when_loadingPlaylist_then_includesEmbeddedTracks() =
        runTest {
            val playlist = source.playlist("nqZmb")

            assertThat(playlist?.title).isEqualTo("Lo-Fi Nights")
            assertThat(playlist?.owner).isEqualTo("Audius Playlists")
            assertThat(playlist?.trackCount).isEqualTo(198)
            assertThat(playlist?.tracks).hasSize(3)
        }

    @Test
    fun given_missingResource_when_lookingUp_then_returnsNull() =
        runTest {
            assertThat(source.track("missing")).isNull()
            assertThat(source.artist("missing")).isNull()
            assertThat(source.playlist("missing")).isNull()
        }

    @Test
    fun given_minimalTrackPayload_when_mapping_then_optionalFieldsFallBack() =
        runTest {
            dispatcher.inline["/v1/tracks/trending"] =
                jsonResponse(
                    """{"data":[{"id":"min1"},{"id":"gone","is_delete":true},{"id":"paid","is_stream_gated":true},""" +
                        """{"id":"locked","access":{"stream":false}},{"id":"ok","title":"Ok","user":{"id":"u1","handle":"handle"}}]}""",
                )

            val tracks = source.trending(0)

            assertThat(tracks.map { it.key.rawId }).containsExactly("min1", "ok").inOrder()
            val minimal = tracks.first()
            assertThat(minimal.title).isEmpty()
            assertThat(minimal.durationMs).isEqualTo(0)
            assertThat(minimal.artwork.isEmpty).isTrue()
            assertThat(minimal.artist.name).isEqualTo("Unknown artist")
            assertThat(minimal.genre).isNull()
            assertThat(minimal.shareUrl).isNull()
            assertThat(tracks.last().artist.name).isEqualTo("handle")
        }

    @Test
    fun given_track_when_streamUri_then_pointsAtSelectedHostWithAppName() =
        runTest {
            val uri = source.streamUri(testTrack(SourceId.AUDIUS, "ZRRBr6"), AudioQuality.High)

            assertThat(uri).isEqualTo("$host/v1/tracks/ZRRBr6/stream?app_name=Lumen")
            assertThat(TrackKey.of(SourceId.AUDIUS, "ZRRBr6").rawId).isEqualTo("ZRRBr6")
        }
}
