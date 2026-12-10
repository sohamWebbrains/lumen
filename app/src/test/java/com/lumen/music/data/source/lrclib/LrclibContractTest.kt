package com.lumen.music.data.source.lrclib

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.AlbumRef
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test

class LrclibContractTest {
    private val server = MockWebServer()
    private lateinit var provider: LrclibLyricsProvider

    @Before
    fun setUp() {
        server.start()
        val client = testClient().addInterceptor(UserAgentInterceptor("Lumen/test")).build()
        provider = LrclibLyricsProvider(retrofitApi(server.url("/").toString(), client, LrclibApi::class.java))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun given_hit_when_lyrics_then_parsesSyncedLinesAndSendsSignature() =
        runTest {
            server.enqueue(jsonResponse(ApiFixtures.read("lrclib/get_hit.json")))
            val track =
                testTrack(SourceId.AUDIUS, "x", title = "Apricot Receiver", artist = "Iona Veyl", durationMs = 201_000)
                    .copy(album = AlbumRef("audius:al", "Afterglow Index"))

            val lyrics = provider.lyrics(track)

            assertThat(lyrics?.synced).isTrue()
            assertThat(lyrics?.provider).isEqualTo("LRCLIB")
            assertThat(lyrics?.lines?.map { it.timeMs }).containsExactly(6_210L, 11_890L, 17_930L, 23_420L).inOrder()
            assertThat(lyrics?.lines?.first()?.text).isEqualTo("Static on the window")
            val request = server.takeRequest()
            assertThat(request.requestUrl!!.encodedPath).isEqualTo("/api/get")
            assertThat(request.requestUrl!!.queryParameter("track_name")).isEqualTo("Apricot Receiver")
            assertThat(request.requestUrl!!.queryParameter("artist_name")).isEqualTo("Iona Veyl")
            assertThat(request.requestUrl!!.queryParameter("album_name")).isEqualTo("Afterglow Index")
            assertThat(request.requestUrl!!.queryParameter("duration")).isEqualTo("201")
            assertThat(request.getHeader("User-Agent")).isEqualTo("Lumen/test")
        }

    @Test
    fun given_notFound_when_lyrics_then_returnsNull() =
        runTest {
            server.enqueue(jsonResponse(ApiFixtures.read("lrclib/get_miss.json"), code = 404))

            assertThat(provider.lyrics(testTrack(SourceId.JAMENDO, "1"))).isNull()
        }

    @Test
    fun given_instrumental_when_lyrics_then_returnsNull() =
        runTest {
            server.enqueue(jsonResponse("""{"id":1,"instrumental":true,"plainLyrics":null,"syncedLyrics":null}"""))

            assertThat(provider.lyrics(testTrack(SourceId.JAMENDO, "1"))).isNull()
        }

    @Test
    fun given_plainOnly_when_lyrics_then_returnsUnsyncedLines() =
        runTest {
            server.enqueue(jsonResponse("""{"id":2,"plainLyrics":"one\ntwo","syncedLyrics":null}"""))

            val lyrics = provider.lyrics(testTrack(SourceId.JAMENDO, "1"))

            assertThat(lyrics?.synced).isFalse()
            assertThat(lyrics?.lines?.map { it.text }).containsExactly("one", "two").inOrder()
        }
}
