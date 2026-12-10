package com.lumen.music.live

import com.google.common.truth.Truth.assertThat
import com.lumen.music.BuildConfig
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.source.audius.AudiusApi
import com.lumen.music.data.source.audius.AudiusAppNameInterceptor
import com.lumen.music.data.source.audius.AudiusHostInterceptor
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.data.source.audius.AudiusMusicSource
import com.lumen.music.data.source.audius.HttpAudiusDiscovery
import com.lumen.music.data.source.jamendo.JamendoApi
import com.lumen.music.data.source.jamendo.JamendoInterceptor
import com.lumen.music.data.source.jamendo.JamendoMusicSource
import com.lumen.music.data.source.lrclib.UserAgentInterceptor
import com.lumen.music.di.NetworkModule
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.testutil.InMemoryHostStore
import com.lumen.music.testutil.retrofitApi
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock

class LiveApiSmokeTest {
    private val clock = Clock.systemUTC()
    private val base =
        NetworkModule
            .baseClient(
                cacheDir = null,
            ).newBuilder()
            .addInterceptor(UserAgentInterceptor(NetworkModule.userAgent))
            .build()

    @Before
    fun requireOptIn() {
        assumeTrue("Run with -Plumen.liveApi=true", System.getProperty(PROPERTY) == "true")
    }

    private fun audius(): AudiusMusicSource {
        val provider = AudiusHostProvider(HttpAudiusDiscovery(base), InMemoryHostStore(), clock)
        val client =
            base
                .newBuilder()
                .addInterceptor(AudiusAppNameInterceptor(BuildConfig.AUDIUS_APP_NAME))
                .addInterceptor(AudiusHostInterceptor(provider))
                .build()
        return AudiusMusicSource(
            retrofitApi(AudiusApi.PLACEHOLDER_BASE_URL, client, AudiusApi::class.java),
            provider,
            BuildConfig.AUDIUS_APP_NAME,
            clock,
        )
    }

    private fun jamendo(): JamendoMusicSource {
        val client = base.newBuilder().addInterceptor(JamendoInterceptor(BuildConfig.JAMENDO_CLIENT_ID)).build()
        return JamendoMusicSource(retrofitApi(JamendoApi.BASE_URL, client, JamendoApi::class.java), clock)
    }

    @Test
    fun given_liveAudius_when_trending_then_returnsStreamableTracks() =
        runBlocking {
            val source = audius()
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
            val source = jamendo()
            val tracks = source.trending(0)
            val stream = source.streamUri(tracks.first(), AudioQuality.Normal)

            tracks.take(PRINT).forEach { println("JAMENDO ${it.title} - ${it.artist.name} (${it.license?.name}) ${it.key}") }
            assertThat(tracks).isNotEmpty()
            assertThat(tracks.first().license).isNotNull()
            assertThat(stream).contains("format=mp31")
            assertThat(status(stream, followRedirects = true)).isEqualTo(OK)
        }

    private fun status(
        url: String?,
        followRedirects: Boolean,
    ): Int {
        val client = base.newBuilder().followRedirects(followRedirects).build()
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
