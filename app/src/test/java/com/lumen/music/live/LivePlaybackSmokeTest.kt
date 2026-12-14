package com.lumen.music.live

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSourceUtil
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.BuildConfig
import com.lumen.music.data.source.MusicSource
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
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.MediaItemFactory
import com.lumen.music.playback.PlaybackDataSources
import com.lumen.music.playback.PlayerFactory
import com.lumen.music.playback.StreamResolver
import com.lumen.music.testutil.InMemoryHostStore
import com.lumen.music.testutil.retrofitApi
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows
import java.time.Clock
import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class LivePlaybackSmokeTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = Clock.systemUTC()
    private val base =
        NetworkModule
            .baseClient(
                cacheDir = null,
            ).newBuilder()
            .addInterceptor(UserAgentInterceptor(NetworkModule.userAgent))
            .build()
    private val mediaRequests = AtomicInteger()
    private val mediaClient =
        base
            .newBuilder()
            .addInterceptor { chain ->
                mediaRequests.incrementAndGet()
                chain.proceed(chain.request())
            }.build()
    private var cache: SimpleCache? = null
    private var player: ExoPlayer? = null

    @Before
    fun requireOptIn() {
        assumeTrue("Run with -Plumen.liveApi=true", System.getProperty("lumen.liveApi") == "true")
    }

    @After
    fun tearDown() {
        player?.release()
        cache?.release()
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
    fun given_realSources_when_playingAudiusThenJamendo_then_bothPlayBackToBackAndReplayFromCache() {
        val sources: Map<SourceId, MusicSource> = mapOf(SourceId.AUDIUS to audius(), SourceId.JAMENDO to jamendo())
        val queue: List<Track> =
            runBlocking {
                listOf(
                    sources.getValue(SourceId.AUDIUS).trending(0).first { it.durationMs in 30_000..600_000 },
                    sources.getValue(SourceId.JAMENDO).trending(0).first { it.durationMs in 30_000..600_000 },
                )
            }
        val byKey = queue.associateBy { it.key }
        val resolver =
            StreamResolver { request, _ ->
                val track = byKey.getValue(request.key)
                requireNotNull(sources.getValue(track.source).streamUri(track, AudioQuality.Normal))
            }
        val mediaCache =
            SimpleCache(
                folder.newFolder("media"),
                LeastRecentlyUsedCacheEvictor(200L * 1024 * 1024),
                StandaloneDatabaseProvider(ApplicationProvider.getApplicationContext()),
            ).also { cache = it }
        val factory = PlaybackDataSources.chain(mediaCache, mediaClient, NetworkModule.userAgent, resolver)
        val transitions = mutableListOf<String>()
        val exo = buildPlayer(factory, transitions)

        exo.setMediaItems(queue.map { MediaItemFactory.build(it) })
        exo.prepare()
        exo.play()
        waitInRealTime { exo.playbackState == Player.STATE_READY || exo.playerError != null }
        assertThat(exo.playerError).isNull()
        println("LIVE playing ${queue[0].title} - ${queue[0].artist.name} [${queue[0].key}] duration=${exo.duration}")
        exo.seekTo(0, (exo.duration - SEEK_FROM_END_MS).coerceAtLeast(0))
        waitInRealTime {
            (exo.currentMediaItemIndex == 1 && exo.playbackState == Player.STATE_READY) || exo.playerError != null
        }
        assertThat(exo.playerError).isNull()
        println("LIVE then ${queue[1].title} - ${queue[1].artist.name} [${queue[1].key}] duration=${exo.duration}")
        assertThat(transitions).containsAtLeast(queue[0].key.value, queue[1].key.value).inOrder()
        assertThat(mediaCache.keys).containsAtLeast(queue[0].key.value, queue[1].key.value)
        exo.stop()

        val before = mediaRequests.get()
        val bytes = readStart(factory, queue[0])
        println("LIVE replay read ${bytes.size} bytes with ${mediaRequests.get() - before} network requests")
        assertThat(bytes.size).isEqualTo(REPLAY_BYTES)
        assertThat(mediaRequests.get() - before).isEqualTo(0)
    }

    private fun buildPlayer(
        factory: androidx.media3.datasource.DataSource.Factory,
        transitions: MutableList<String>,
    ): ExoPlayer {
        val exo =
            TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
                .setClock(androidx.media3.common.util.Clock.DEFAULT)
                .setMediaSourceFactory(PlayerFactory.mediaSourceFactory(factory))
                .build()
                .also { player = it }
        exo.addListener(
            object : Player.Listener {
                override fun onMediaItemTransition(
                    mediaItem: androidx.media3.common.MediaItem?,
                    reason: Int,
                ) {
                    mediaItem?.let { transitions += it.mediaId }
                }
            },
        )
        return exo
    }

    private fun readStart(
        factory: androidx.media3.datasource.DataSource.Factory,
        track: Track,
    ): ByteArray {
        val uri = requireNotNull(MediaItemFactory.build(track).localConfiguration).uri
        val replay = factory.createDataSource()
        replay.open(DataSpec(uri, 0, REPLAY_BYTES.toLong()))
        return try {
            DataSourceUtil.readToEnd(replay)
        } finally {
            replay.close()
        }
    }

    private fun waitInRealTime(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS)
        while (!condition()) {
            check(System.nanoTime() < deadline) { "Timed out after ${TIMEOUT_MS}ms" }
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(STEP_MS))
            Thread.sleep(STEP_MS)
        }
    }

    private companion object {
        const val STEP_MS = 20L
        const val TIMEOUT_MS = 60_000L
        const val SEEK_FROM_END_MS = 3_000L
        const val REPLAY_BYTES = 32 * 1024
    }
}
