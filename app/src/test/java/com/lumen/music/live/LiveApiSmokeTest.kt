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
import com.lumen.music.data.source.saavn.SaavnApi
import com.lumen.music.data.source.saavn.SaavnInterceptor
import com.lumen.music.data.source.saavn.SaavnMusicSource
import com.lumen.music.data.source.youtube.NewPipeYouTubeExtractor
import com.lumen.music.data.source.youtube.YouTubeStreamResolver
import com.lumen.music.data.source.ytmusic.InnerTubeClient
import com.lumen.music.data.source.ytmusic.InnerTubeLocale
import com.lumen.music.data.source.ytmusic.VisitorDataStore
import com.lumen.music.data.source.ytmusic.YtMusicMusicSource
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

    private fun saavn(): SaavnMusicSource {
        val client =
            base
                .newBuilder()
                .addInterceptor(
                    SaavnInterceptor(SaavnInterceptor.BROWSER_AGENT) { setOf("hindi", "english") },
                ).build()
        return SaavnMusicSource(retrofitApi(SaavnApi.BASE_URL, client, SaavnApi::class.java))
    }

    private fun ytMusic(): YtMusicMusicSource {
        val store =
            object : VisitorDataStore {
                var visitor: String? = null

                override suspend fun locale(): InnerTubeLocale = InnerTubeLocale("US", visitorData = visitor)

                override suspend fun saveVisitorData(value: String) {
                    visitor = value
                }
            }
        val client = base.newBuilder().cache(null).build()
        return YtMusicMusicSource(
            InnerTubeClient(client, store),
            YouTubeStreamResolver(NewPipeYouTubeExtractor(client)),
            includeMusicVideos = { false },
            country = { "US" },
        )
    }

    @Test
    fun given_liveJioSaavn_when_searching_then_returnsDecryptableStreams() =
        runBlocking {
            val source = saavn()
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
            val source = ytMusic()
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
