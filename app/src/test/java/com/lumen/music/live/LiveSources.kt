package com.lumen.music.live

import com.lumen.music.BuildConfig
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
import com.lumen.music.testutil.InMemoryHostStore
import com.lumen.music.testutil.retrofitApi
import java.time.Clock

object LiveSources {
    private val clock = Clock.systemUTC()
    val base =
        NetworkModule
            .baseClient(
                cacheDir = null,
            ).newBuilder()
            .addInterceptor(UserAgentInterceptor(NetworkModule.userAgent))
            .build()

    fun audius(): AudiusMusicSource {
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

    fun jamendo(): JamendoMusicSource {
        val client = base.newBuilder().addInterceptor(JamendoInterceptor(BuildConfig.JAMENDO_CLIENT_ID)).build()
        return JamendoMusicSource(retrofitApi(JamendoApi.BASE_URL, client, JamendoApi::class.java), clock)
    }

    fun saavn(): SaavnMusicSource {
        val client =
            base
                .newBuilder()
                .addInterceptor(
                    SaavnInterceptor(SaavnInterceptor.BROWSER_AGENT) { setOf("hindi", "english") },
                ).build()
        return SaavnMusicSource(retrofitApi(SaavnApi.BASE_URL, client, SaavnApi::class.java))
    }

    fun ytMusic(): YtMusicMusicSource {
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
}
