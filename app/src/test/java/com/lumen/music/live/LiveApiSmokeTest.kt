package com.lumen.music.live

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.AudioQuality
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

class LiveApiSmokeTest {
    @Before
    fun requireOptIn() {
        assumeTrue("Run with -Plumen.liveApi=true", System.getProperty(PROPERTY) == "true")
    }

    @Test
    fun given_liveAudius_when_trending_then_returnsStreamableTracks() =
        runBlocking {
            val source = LiveSources.audius()
            val tracks = source.trending(0)
            val lofi = source.trendingByGenre(GenreCatalog.Genres.first { it.id == "lofi" }, 0)
            val stream = source.streamUri(tracks.first(), AudioQuality.High)

            tracks.take(PRINT).forEach { println("AUDIUS  ${it.title} - ${it.artist.name} (${it.genre}) ${it.key}") }
            assertThat(tracks).isNotEmpty()
            assertThat(lofi.map { it.genre }.toSet()).containsExactly("Lo-Fi")
            assertThat(status(stream, followRedirects = false)).isEqualTo(FOUND)
        }

    @Test
    fun given_liveJamendo_when_trending_then_returnsTracksWithAudio() =
        runBlocking {
            val source = LiveSources.jamendo()
            val tracks = source.trending(0)
            val stream = source.streamUri(tracks.first(), AudioQuality.Normal)

            tracks.take(PRINT).forEach { println("JAMENDO ${it.title} - ${it.artist.name} (${it.license?.name}) ${it.key}") }
            assertThat(tracks).isNotEmpty()
            assertThat(tracks.first().license).isNotNull()
            assertThat(stream).contains("format=mp31")
            assertThat(status(stream, followRedirects = true)).isEqualTo(OK)
        }

    @Test
    fun given_liveJioSaavn_when_searching_then_returnsDecryptableStreams() =
        runBlocking {
            val source = LiveSources.saavn()
            val tracks = source.search("believer", 0)
            val stream = source.streamUri(tracks.first(), AudioQuality.High)

            tracks.take(PRINT).forEach { println("SAAVN   ${it.title} - ${it.artist.name} ${it.key}") }
            assertThat(tracks).isNotEmpty()
            assertThat(stream).contains("saavncdn.com")
            assertThat(status(stream, followRedirects = true)).isEqualTo(OK)
            assertThat(source.searchSuggestions("arijit")).isNotEmpty()
        }

    @Test
    fun given_liveYouTubeMusic_when_searching_then_returnsPlayableAudio() =
        runBlocking {
            val source = LiveSources.ytMusic()
            val tracks = source.search("believer imagine dragons", 0)
            val stream = source.streamUri(tracks.first(), AudioQuality.High)

            tracks.take(PRINT).forEach { println("YTMUSIC ${it.title} - ${it.artist.name} ${it.durationMs} ${it.key}") }
            assertThat(tracks).isNotEmpty()
            assertThat(tracks.first().durationMs).isGreaterThan(0)
            assertThat(source.searchSuggestions("imagine")).isNotEmpty()
            assertThat(source.charts("US")).isNotEmpty()
            assertThat(stream).contains("googlevideo.com")
            assertThat(status(stream, followRedirects = true)).isEqualTo(OK)
        }

    private fun status(
        url: String?,
        followRedirects: Boolean,
    ): Int {
        val client =
            LiveSources.base
                .newBuilder()
                .followRedirects(followRedirects)
                .build()
        val request =
            Request
                .Builder()
                .url(requireNotNull(url))
                .header("Range", "bytes=0-1023")
                .build()
        return client.newCall(request).execute().use { if (it.code == PARTIAL) OK else it.code }
    }

    private companion object {
        const val PROPERTY = "lumen.liveApi"
        const val PRINT = 5
        const val OK = 200
        const val PARTIAL = 206
        const val FOUND = 302
    }
}
