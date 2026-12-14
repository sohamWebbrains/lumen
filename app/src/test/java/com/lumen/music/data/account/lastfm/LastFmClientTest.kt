package com.lumen.music.data.account.lastfm

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.account.LastFmSession
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.db.ScrobbleQueueEntity
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.inMemoryDatabase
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
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(AndroidJUnit4::class)
class LastFmClientTest {
    private val server = MockWebServer()
    private val requests = CopyOnWriteArrayList<Pair<RecordedRequest, Map<String, String>>>()
    private val credentials = testCredentials("lastfm_test")
    private var next: (Map<String, String>) -> MockResponse = { jsonResponse(ApiFixtures.read("lastfm/scrobble_ok.json")) }
    private lateinit var db: LumenDatabase
    private lateinit var client: LastFmClient

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val params =
                        if (request.method == "POST") {
                            form(request.body.readUtf8())
                        } else {
                            val url = request.requestUrl!!
                            url.queryParameterNames.associateWith { url.queryParameter(it).orEmpty() }
                        }
                    requests += request to params
                    return next(params)
                }
            }
        server.start()
        db = inMemoryDatabase()
        client = LastFmClient(OkHttpClient(), credentials, "test-key", "test-secret", server.url("/2.0/"), server.url("/api/auth/"))
    }

    @After
    fun tearDown() {
        server.shutdown()
        db.close()
    }

    private fun form(body: String): Map<String, String> =
        body
            .split("&")
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val (key, value) = pair.split("=", limit = 2)
                URLDecoder.decode(key, "UTF-8") to URLDecoder.decode(value, "UTF-8")
            }

    @Test
    fun given_params_when_signing_then_matchesKnownMd5() {
        val signature =
            LastFmSigner.signature(
                mapOf(
                    "method" to "auth.getSession",
                    "token" to "test-token",
                    "api_key" to "test-key",
                    "format" to "json",
                    "callback" to "x",
                ),
                "test-secret",
            )

        assertThat(signature).isEqualTo("e41d3e6ad9435493c2d9fdd15598a30e")
    }

    @Test
    fun given_unicodeParams_when_signing_then_hashesUtf8() {
        assertThat(
            LastFmSigner.signature(mapOf("track[0]" to "Jóga", "artist[0]" to "Björk"), "sec"),
        ).isEqualTo("1f57aef901eb91fc027060cf1917ecc5")
    }

    @Test
    fun given_apiKey_when_authorizationUrl_then_pointsBackToTheApp() {
        val url = client.authorizationUrl().toHttpUrl()

        assertThat(url.queryParameter("api_key")).isEqualTo("test-key")
        assertThat(url.queryParameter("cb")).isEqualTo("lumen://lastfm-callback")
    }

    @Test
    fun given_token_when_completeAuthorization_then_signsGetSessionAndStoresKey() =
        runTest {
            next = { jsonResponse(ApiFixtures.read("lastfm/session.json")) }

            assertThat(client.completeAuthorization("test-token")).isTrue()

            val (request, params) = requests.single()
            assertThat(request.method).isEqualTo("GET")
            assertThat(params["method"]).isEqualTo("auth.getSession")
            assertThat(params["format"]).isEqualTo("json")
            assertThat(params["api_sig"]).isEqualTo("e41d3e6ad9435493c2d9fdd15598a30e")
            assertThat(credentials.lastFm()).isEqualTo(LastFmSession("session-key", "testlistener"))
            assertThat(credentials.status.value.lastFmUser).isEqualTo("testlistener")
        }

    @Test
    fun given_batch_when_scrobble_then_postsIndexedSignedParams() =
        runTest {
            credentials.saveLastFm(LastFmSession("session-key", "testlistener"))

            client.scrobble(
                listOf(
                    Scrobble("Imagine Dragons", "Believer", "Evolve", 204_000, 1_765_300_000),
                    Scrobble("Arijit Singh", "Tu Mil Jaaye", null, 0, 1_765_300_300),
                ),
            )

            val (request, params) = requests.single()
            assertThat(request.method).isEqualTo("POST")
            assertThat(params["method"]).isEqualTo("track.scrobble")
            assertThat(params["sk"]).isEqualTo("session-key")
            assertThat(params["artist[0]"]).isEqualTo("Imagine Dragons")
            assertThat(params["duration[0]"]).isEqualTo("204")
            assertThat(params["timestamp[1]"]).isEqualTo("1765300300")
            assertThat(params).doesNotContainKey("album[1]")
            assertThat(params).doesNotContainKey("duration[1]")
            val unsigned = params - "api_sig" - "format"
            assertThat(params["api_sig"]).isEqualTo(LastFmSigner.signature(unsigned, "test-secret"))
        }

    @Test
    fun given_invalidSession_when_scrobble_then_clearsSessionAndThrows() {
        credentials.saveLastFm(LastFmSession("session-key", "testlistener"))
        next = { jsonResponse(ApiFixtures.read("lastfm/error_invalid_session.json"), code = 403) }

        val error = assertThrows(LastFmException::class.java) { runBlocking { client.scrobble(listOf(Scrobble("a", "b", null, 0, 1))) } }

        assertThat(error.sessionInvalid).isTrue()
        assertThat(credentials.lastFm()).isNull()
    }

    @Test
    fun given_artist_when_similarArtists_then_returnsNamesUnsigned() =
        runTest {
            next = { jsonResponse(ApiFixtures.read("lastfm/similar.json")) }

            assertThat(client.similarArtists("Imagine Dragons")).containsExactly("OneRepublic", "Bastille", "Twenty One Pilots").inOrder()
            val params = requests.single().second
            assertThat(params["method"]).isEqualTo("artist.getSimilar")
            assertThat(params).doesNotContainKey("api_sig")
        }

    @Test
    fun given_song_when_similarTracks_then_returnsTargetsAndSkipsEntriesWithoutArtist() =
        runTest {
            next = { jsonResponse(ApiFixtures.read("lastfm/similar_tracks.json")) }

            assertThat(client.similarTracks("Imagine Dragons", "Believer"))
                .containsExactly(
                    MatchTarget("Radioactive", listOf("Imagine Dragons")),
                    MatchTarget("Counting Stars", listOf("OneRepublic")),
                ).inOrder()
            val params = requests.single().second
            assertThat(params["method"]).isEqualTo("track.getSimilar")
            assertThat(params["track"]).isEqualTo("Believer")
            assertThat(params).doesNotContainKey("api_sig")
        }

    @Test
    fun given_queuedScrobbles_when_flushSucceeds_then_queueEmpties() =
        runTest {
            credentials.saveLastFm(LastFmSession("session-key", "testlistener"))
            repeat(3) { db.scrobbleDao().insert(entry(it)) }

            val result = ScrobbleFlushWorker.flush(db.scrobbleDao(), client)

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(db.scrobbleDao().count()).isEqualTo(0)
            assertThat(requests.single().second["track[2]"]).isEqualTo("Song 2")
        }

    @Test
    fun given_rateLimited_when_flush_then_retriesAndKeepsQueue() =
        runTest {
            credentials.saveLastFm(LastFmSession("session-key", "testlistener"))
            db.scrobbleDao().insert(entry(0))
            next = { jsonResponse(ApiFixtures.read("lastfm/error_rate_limit.json"), code = 429) }

            assertThat(ScrobbleFlushWorker.flush(db.scrobbleDao(), client)).isEqualTo(ListenableWorker.Result.retry())
            assertThat(db.scrobbleDao().count()).isEqualTo(1)
        }

    @Test
    fun given_invalidSession_when_flush_then_failsAndKeepsQueue() =
        runTest {
            credentials.saveLastFm(LastFmSession("session-key", "testlistener"))
            db.scrobbleDao().insert(entry(0))
            next = { jsonResponse(ApiFixtures.read("lastfm/error_invalid_session.json"), code = 403) }

            assertThat(ScrobbleFlushWorker.flush(db.scrobbleDao(), client)).isEqualTo(ListenableWorker.Result.failure())
            assertThat(db.scrobbleDao().count()).isEqualTo(1)
        }

    private fun entry(index: Int) =
        ScrobbleQueueEntity(
            trackKey = "saavn:$index",
            artist = "Artist",
            title = "Song $index",
            album = null,
            durationMs = 200_000,
            startedAt = 1_765_300_000_000 + index * 1000L,
            nowPlayingSent = true,
        )
}
