package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.lrclib.LrclibApi
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.ApiFixtures
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Test

class LyricsRepositoryTest {
    private val server = MockWebServer().apply { start() }
    private val lrclib = LrclibLyricsProvider(retrofitApi(server.url("/").toString(), testClient().build(), LrclibApi::class.java))
    private val audius = FakeMusicSource(SourceId.AUDIUS)
    private val jamendo = FakeMusicSource(SourceId.JAMENDO)
    private val connectivity = FakeConnectivity()
    private val repository =
        LyricsRepository(MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)), lrclib, connectivity)

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun given_jamendoHasLyrics_when_lyrics_then_usesJamendoAndSkipsLrclib() =
        runTest {
            jamendo.lyrics = Lyrics(listOf(LyricLine(null, "from jamendo")), synced = false, provider = "Jamendo")

            val lyrics = repository.lyrics(testTrack(SourceId.JAMENDO, "1"))

            assertThat(lyrics?.provider).isEqualTo("Jamendo")
            assertThat(server.requestCount).isEqualTo(0)
        }

    @Test
    fun given_sourceHasNone_when_lyrics_then_fallsBackToLrclibAndCaches() =
        runTest {
            server.enqueue(jsonResponse(ApiFixtures.read("lrclib/get_hit.json")))
            val track = testTrack(SourceId.AUDIUS, "1", title = "Apricot Receiver", artist = "Iona Veyl")

            val first = repository.lyrics(track)
            val second = repository.lyrics(track)

            assertThat(first?.provider).isEqualTo("LRCLIB")
            assertThat(second).isSameInstanceAs(first)
            assertThat(server.requestCount).isEqualTo(1)
        }

    @Test
    fun given_sourceFailsAndLrclibMisses_when_lyrics_then_returnsNull() =
        runTest {
            jamendo.failure = SourceDownException()
            server.enqueue(jsonResponse(ApiFixtures.read("lrclib/get_miss.json"), code = 404))

            assertThat(repository.lyrics(testTrack(SourceId.JAMENDO, "2"))).isNull()
        }

    @Test
    fun given_offline_when_lyrics_then_returnsNullWithoutNetwork() =
        runTest {
            connectivity.isOnline.value = false

            assertThat(repository.lyrics(testTrack(SourceId.JAMENDO, "3"))).isNull()
            assertThat(jamendo.calls).isEmpty()
            assertThat(server.requestCount).isEqualTo(0)
        }
}
