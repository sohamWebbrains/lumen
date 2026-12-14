package com.lumen.music.data.account.spotify

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.account.SpotifyToken
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.testCredentials
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(AndroidJUnit4::class)
class SpotifyClientTest {
    private val server = MockWebServer()
    private val requests = CopyOnWriteArrayList<RecordedRequest>()
    private val forms = CopyOnWriteArrayList<String>()
    private val clock = MutableClock()
    private val credentials = testCredentials()
    private var tokenResponse: MockResponse = jsonResponse(ApiFixtures.read("spotify/token.json"))

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request
                    val path = request.requestUrl!!.encodedPath
                    if (path == "/api/token") {
                        forms += request.body.readUtf8()
                        return tokenResponse
                    }
                    val offset = request.requestUrl!!.queryParameter("offset")
                    val fixture =
                        when (path) {
                            "/v1/me" -> {
                                "spotify/me.json"
                            }

                            "/v1/me/playlists" -> {
                                pageFixture(offset, "spotify/me_playlists_1.json", "spotify/me_playlists_2.json")
                            }

                            "/v1/playlists/37i9dQZF1DXcBWIGoYBM5M" -> {
                                "spotify/playlist.json"
                            }

                            "/v1/playlists/37i9dQZF1DXcBWIGoYBM5M/items" -> {
                                pageFixture(offset, "spotify/playlist_tracks_1.json", "spotify/playlist_tracks_2.json")
                            }

                            else -> {
                                return jsonResponse(ApiFixtures.read("spotify/error_401.json"), code = 404)
                            }
                        }
                    return jsonResponse(ApiFixtures.read(fixture))
                }
            }
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun pageFixture(
        offset: String?,
        first: String,
        next: String,
    ): String = if (offset == null) first else next

    private fun client(secret: String = "") =
        SpotifyClient(
            http = OkHttpClient(),
            credentials = credentials,
            clientId = "test-client",
            clientSecret = secret,
            clock = clock,
            accountsUrl = server.url("/"),
            apiUrl = server.url("/"),
        )

    @Test
    fun given_verifier_when_challenge_then_matchesRfc7636Example() {
        assertThat(Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")).isEqualTo("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
    }

    @Test
    fun given_newVerifiers_when_generated_then_areUrlSafeAndLongEnough() {
        val verifier = Pkce.verifier()

        assertThat(verifier.length).isAtLeast(43)
        assertThat(verifier).matches("[A-Za-z0-9_-]+")
        assertThat(Pkce.verifier()).isNotEqualTo(verifier)
    }

    @Test
    fun given_links_when_parsed_then_recognisesWebAndUriForms() {
        assertThat(SpotifyLinks.parse("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=abc"))
            .isEqualTo(SpotifyLink(SpotifyLinkType.Playlist, "37i9dQZF1DXcBWIGoYBM5M"))
        assertThat(
            SpotifyLinks.parse("https://open.spotify.com/intl-de/album/4yP0hdKOZPNshxUOjY0cZj")?.type,
        ).isEqualTo(SpotifyLinkType.Album)
        assertThat(SpotifyLinks.parse("spotify:track:0pqnGHJpmpxLKifKRmU6WP")?.type).isEqualTo(SpotifyLinkType.Track)
        assertThat(SpotifyLinks.parse("https://example.com/playlist/37i9dQZF1DXcBWIGoYBM5M")).isNull()
    }

    @Test
    fun given_notConfigured_when_authorizing_then_throws() {
        val unconfigured = SpotifyClient(OkHttpClient(), credentials, "", "", clock)

        assertThat(unconfigured.isConfigured).isFalse()
        assertThrows(SpotifyNotConfiguredException::class.java) { unconfigured.authorizationUrl() }
    }

    @Test
    fun given_authorizationUrl_when_callbackCompletes_then_exchangesCodeWithVerifier() =
        runTest {
            val spotify = client()
            val url = spotify.authorizationUrl().toHttpUrl()
            assertThat(url.queryParameter("code_challenge_method")).isEqualTo("S256")
            assertThat(url.queryParameter("redirect_uri")).isEqualTo("lumen://spotify-callback")
            assertThat(url.queryParameter("response_type")).isEqualTo("code")
            val state = url.queryParameter("state")!!

            assertThat(spotify.completeAuthorization("auth-code", state)).isTrue()

            val form = forms.single()
            assertThat(form).contains("grant_type=authorization_code")
            assertThat(form).contains("code=auth-code")
            assertThat(form).contains("code_verifier=")
            val verifier = form.split("&").first { it.startsWith("code_verifier=") }.substringAfter("=")
            assertThat(Pkce.challenge(verifier)).isEqualTo(url.queryParameter("code_challenge"))
            assertThat(credentials.spotify()?.userName).isEqualTo("Test Listener")
            assertThat(credentials.status.value.spotifyUser).isEqualTo("Test Listener")
        }

    @Test
    fun given_wrongState_when_callbackCompletes_then_rejectsWithoutNetwork() =
        runTest {
            val spotify = client()
            spotify.authorizationUrl()

            assertThat(spotify.completeAuthorization("auth-code", "forged")).isFalse()
            assertThat(forms).isEmpty()
            assertThat(credentials.spotify()).isNull()
        }

    @Test
    fun given_expiredUserToken_when_token_then_refreshesAndKeepsRefreshToken() =
        runTest {
            credentials.saveSpotify(SpotifyToken("old", "keep-me", clock.millis() - 1, "Test Listener"))
            tokenResponse = jsonResponse("""{"access_token":"fresh","expires_in":3600}""")

            assertThat(client().token()).isEqualTo("fresh")
            assertThat(forms.single()).contains("grant_type=refresh_token")
            assertThat(credentials.spotify()?.refreshToken).isEqualTo("keep-me")
        }

    @Test
    fun given_spotifyServerError_when_refreshing_then_staysConnected() {
        credentials.saveSpotify(SpotifyToken("old", "keep-me", clock.millis() - 1, "Test Listener"))
        tokenResponse = jsonResponse("{}", code = 503)

        assertThrows(SpotifyApiException::class.java) { runBlocking { client().token() } }
        assertThat(credentials.spotify()?.refreshToken).isEqualTo("keep-me")
    }

    @Test
    fun given_revokedRefreshToken_when_refreshing_then_disconnects() {
        credentials.saveSpotify(SpotifyToken("old", "revoked", clock.millis() - 1, "Test Listener"))
        tokenResponse = jsonResponse("""{"error":"invalid_grant"}""", code = 400)

        assertThrows(SpotifyNotConnectedException::class.java) { runBlocking { client().token() } }
        assertThat(credentials.spotify()).isNull()
    }

    @Test
    fun given_noUserButSecret_when_token_then_usesClientCredentialsWithBasicAuth() =
        runTest {
            tokenResponse = jsonResponse(ApiFixtures.read("spotify/token_app.json"))

            assertThat(client(secret = "test-secret").token()).isEqualTo("app-access")
            val basic = requests.single().getHeader("Authorization")!!.removePrefix("Basic ")
            assertThat(String(Base64.getDecoder().decode(basic))).isEqualTo("test-client:test-secret")
            assertThat(forms.single()).isEqualTo("grant_type=client_credentials")
        }

    @Test
    fun given_noUserAndNoSecret_when_token_then_needsConnection() {
        assertThrows(SpotifyNotConnectedException::class.java) { runBlocking { client().token() } }
    }

    @Test
    fun given_playlistLink_when_loading_then_followsPagesAndSkipsEpisodes() =
        runTest {
            credentials.saveSpotify(SpotifyToken("user-access", null, clock.millis() + 3_600_000, null))

            val playlist = client().playlist(SpotifyLink(SpotifyLinkType.Playlist, "37i9dQZF1DXcBWIGoYBM5M"))

            assertThat(playlist.title).isEqualTo("Evening Drive")
            assertThat(playlist.provider).isEqualTo("Spotify")
            assertThat(playlist.artworkUrl).isEqualTo("https://i.scdn.co/image/test-cover")
            assertThat(playlist.tracks.map { it.title }).containsExactly("Believer", "Tu Mil Jaaye").inOrder()
            assertThat(playlist.tracks[1].artists).containsExactly("Sachin-Jigar", "Arijit Singh").inOrder()
            assertThat(playlist.tracks[0].durationMs).isEqualTo(204_000)
            assertThat(requests.map { it.getHeader("Authorization") }.toSet()).containsExactly("Bearer user-access")
            assertThat(requests.last().requestUrl!!.host).isEqualTo(server.hostName)
        }

    @Test
    fun given_missingPlaylist_when_loading_then_throwsApiError() {
        credentials.saveSpotify(SpotifyToken("user-access", null, clock.millis() + 3_600_000, null))

        assertThrows(SpotifyApiException::class.java) {
            runBlocking { client().playlist(SpotifyLink(SpotifyLinkType.Playlist, "0000000000missing")) }
        }
    }

    @Test
    fun given_connectedUser_when_myPlaylists_then_listsEveryPage() =
        runTest {
            credentials.saveSpotify(SpotifyToken("user-access", null, clock.millis() + 3_600_000, null))

            val playlists = client().myPlaylists()

            assertThat(playlists.map { it.title }).containsExactly("Evening Drive", "Gym", "Rainy Day").inOrder()
            assertThat(playlists.map { it.trackCount }).containsExactly(42, 1, 7).inOrder()
            assertThat(playlists.first().url).isEqualTo("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M")
            assertThat(SpotifyLinks.parse(playlists.first().url)?.id).isEqualTo("37i9dQZF1DXcBWIGoYBM5M")
        }

    @Test
    fun given_appTokenOnly_when_myPlaylists_then_needsConnection() {
        assertThrows(SpotifyNotConnectedException::class.java) { runBlocking { client(secret = "test-secret").myPlaylists() } }
    }

    @Test
    fun given_connected_when_disconnect_then_clearsStoredToken() {
        credentials.saveSpotify(SpotifyToken("user-access", "r", clock.millis() + 3_600_000, "x"))

        client().disconnect()

        assertThat(credentials.spotify()).isNull()
    }
}
