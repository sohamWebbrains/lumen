package com.lumen.music.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.lumen.music.BuildConfig
import com.lumen.music.data.network.CacheControlInterceptor
import com.lumen.music.data.network.LumenJson
import com.lumen.music.data.network.RateLimitInterceptor
import com.lumen.music.data.network.RetryInterceptor
import com.lumen.music.data.source.SourcePreferences
import com.lumen.music.data.source.audius.AudiusApi
import com.lumen.music.data.source.audius.AudiusAppNameInterceptor
import com.lumen.music.data.source.audius.AudiusHostInterceptor
import com.lumen.music.data.source.audius.AudiusHostProvider
import com.lumen.music.data.source.audius.DataStoreAudiusHostStore
import com.lumen.music.data.source.audius.HttpAudiusDiscovery
import com.lumen.music.data.source.jamendo.JamendoApi
import com.lumen.music.data.source.jamendo.JamendoInterceptor
import com.lumen.music.data.source.lrclib.LrclibApi
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.data.source.lrclib.UserAgentInterceptor
import com.lumen.music.data.source.saavn.SaavnApi
import com.lumen.music.data.source.saavn.SaavnInterceptor
import com.lumen.music.data.source.youtube.NewPipeYouTubeExtractor
import com.lumen.music.data.source.youtube.YouTubeExtractor
import com.lumen.music.data.source.ytmusic.InnerTubeClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val HTTP_CACHE_BYTES = 20L * 1024 * 1024
    private const val CONNECT_TIMEOUT_S = 10L
    private const val READ_TIMEOUT_S = 20L
    private val RedactedParams = arrayOf("api_key", "api_sig", "sk", "code", "code_verifier", "access_token", "refresh_token", "token")
    private val RedactedHeaders = listOf("Authorization", "Cookie", "Set-Cookie", "X-Goog-Visitor-Id")

    val userAgent: String get() = "Lumen/${BuildConfig.VERSION_NAME} (Android; personal non-commercial music player)"

    fun baseClient(cacheDir: File?): OkHttpClient {
        val builder =
            OkHttpClient
                .Builder()
                .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
                .addInterceptor(RetryInterceptor())
        if (cacheDir != null) builder.cache(Cache(File(cacheDir, "http"), HTTP_CACHE_BYTES))
        return builder.build()
    }

    private fun OkHttpClient.Builder.withLogging(): OkHttpClient.Builder {
        if (!BuildConfig.HTTP_BODY_LOGGING) return this
        val logging =
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
                redactQueryParams(JamendoInterceptor.CLIENT_ID, *RedactedParams)
                RedactedHeaders.forEach(::redactHeader)
            }
        return addInterceptor(logging)
    }

    private fun retrofit(
        baseUrl: String,
        client: OkHttpClient,
    ): Retrofit =
        Retrofit
            .Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(LumenJson.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    @BaseHttpClient
    fun provideBaseClient(
        @ApplicationContext context: Context,
    ): OkHttpClient = baseClient(context.cacheDir)

    @Provides
    @Singleton
    fun provideAudiusHostProvider(
        @BaseHttpClient base: OkHttpClient,
        @NetworkPrefsStore store: DataStore<Preferences>,
        clock: Clock,
    ): AudiusHostProvider =
        AudiusHostProvider(
            discovery = HttpAudiusDiscovery(base.newBuilder().addInterceptor(UserAgentInterceptor(userAgent)).build()),
            store = DataStoreAudiusHostStore(store),
            clock = clock,
        )

    @Provides
    @Singleton
    fun provideAudiusApi(
        @BaseHttpClient base: OkHttpClient,
        hostProvider: AudiusHostProvider,
    ): AudiusApi {
        val client =
            base
                .newBuilder()
                .addInterceptor(UserAgentInterceptor(userAgent))
                .addInterceptor(AudiusAppNameInterceptor(BuildConfig.AUDIUS_APP_NAME))
                .addInterceptor(AudiusHostInterceptor(hostProvider))
                .withLogging()
                .addNetworkInterceptor(CacheControlInterceptor())
                .build()
        return retrofit(AudiusApi.PLACEHOLDER_BASE_URL, client).create(AudiusApi::class.java)
    }

    @Provides
    @Singleton
    fun provideJamendoApi(
        @BaseHttpClient base: OkHttpClient,
    ): JamendoApi {
        val client =
            base
                .newBuilder()
                .addInterceptor(UserAgentInterceptor(userAgent))
                .addInterceptor(JamendoInterceptor(BuildConfig.JAMENDO_CLIENT_ID))
                .withLogging()
                .addNetworkInterceptor(CacheControlInterceptor())
                .build()
        return retrofit(JamendoApi.BASE_URL, client).create(JamendoApi::class.java)
    }

    @Provides
    @Singleton
    fun provideLrclibProvider(
        @BaseHttpClient base: OkHttpClient,
    ): LrclibLyricsProvider {
        val client =
            base
                .newBuilder()
                .addInterceptor(UserAgentInterceptor(userAgent))
                .withLogging()
                .build()
        return LrclibLyricsProvider(retrofit(LrclibApi.BASE_URL, client).create(LrclibApi::class.java))
    }

    @Provides
    @Singleton
    fun provideSaavnApi(
        @BaseHttpClient base: OkHttpClient,
        sourcePreferences: SourcePreferences,
    ): SaavnApi {
        val client =
            base
                .newBuilder()
                .addInterceptor(RateLimitInterceptor())
                .addInterceptor(SaavnInterceptor(SaavnInterceptor.BROWSER_AGENT) { sourcePreferences.saavnLanguages })
                .withLogging()
                .build()
        return retrofit(SaavnApi.BASE_URL, client).create(SaavnApi::class.java)
    }

    @Provides
    @Singleton
    fun provideInnerTubeClient(
        @BaseHttpClient base: OkHttpClient,
        sourcePreferences: SourcePreferences,
    ): InnerTubeClient {
        val client =
            base
                .newBuilder()
                .cache(null)
                .addInterceptor(RateLimitInterceptor())
                .withLogging()
                .build()
        return InnerTubeClient(client, sourcePreferences)
    }

    @Provides
    @Singleton
    fun provideYouTubeExtractor(
        @BaseHttpClient base: OkHttpClient,
    ): YouTubeExtractor =
        NewPipeYouTubeExtractor(
            base
                .newBuilder()
                .cache(null)
                .addInterceptor(RateLimitInterceptor())
                .build(),
        )
}
