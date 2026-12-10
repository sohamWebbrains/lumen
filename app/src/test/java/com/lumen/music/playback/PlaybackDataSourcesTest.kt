package com.lumen.music.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSourceUtil
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class PlaybackDataSourcesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer().apply { start() }
    private val audio = Wav.silence(millis = 500)
    private val cache by lazy {
        SimpleCache(
            folder.newFolder("media"),
            LeastRecentlyUsedCacheEvictor(10L * 1024 * 1024),
            StandaloneDatabaseProvider(ApplicationProvider.getApplicationContext()),
        )
    }
    private val resolver = RecordingResolver { key -> server.url("/stream/${key.rawId}").toString() }

    @After
    fun tearDown() {
        cache.release()
        server.shutdown()
    }

    private fun read(uri: String): ByteArray {
        val source = PlaybackDataSources.chain(cache, OkHttpClient(), "Lumen/test", resolver).createDataSource()
        source.open(DataSpec(Uri.parse(uri)))
        return try {
            DataSourceUtil.readToEnd(source)
        } finally {
            source.close()
        }
    }

    @Test
    fun given_lumenUri_when_read_then_resolvesThroughSourceAndStreams() {
        server.enqueue(MockResponse().setBody(Buffer().write(audio)))

        val bytes = read("lumen://audius/track/x1")

        assertThat(bytes).isEqualTo(audio)
        assertThat(resolver.calls.single()).isEqualTo(TrackKey.of(SourceId.AUDIUS, "x1") to false)
        val request = server.takeRequest()
        assertThat(request.requestUrl!!.encodedPath).isEqualTo("/stream/x1")
        assertThat(request.getHeader("User-Agent")).isEqualTo("Lumen/test")
    }

    @Test
    fun given_trackAlreadyPlayed_when_replayed_then_servedFromCacheWithoutNetworkOrResolving() {
        server.enqueue(MockResponse().setBody(Buffer().write(audio)))

        read("lumen://jamendo/track/42")
        val again = read("lumen://jamendo/track/42")

        assertThat(again).isEqualTo(audio)
        assertThat(server.requestCount).isEqualTo(1)
        assertThat(resolver.calls).hasSize(1)
        assertThat(cache.keys).containsExactly("jamendo:42")
        assertThat(cache.getCachedBytes("jamendo:42", 0, audio.size.toLong())).isEqualTo(audio.size.toLong())
    }

    @Test
    fun given_streamUrlChanges_when_cached_then_cacheKeyStaysTheTrackKey() {
        var version = 0
        val rotating = RecordingResolver { key -> server.url("/signed/${key.rawId}?token=${++version}").toString() }
        server.enqueue(MockResponse().setBody(Buffer().write(audio)))
        val factory = PlaybackDataSources.chain(cache, OkHttpClient(), "Lumen/test", rotating)

        repeat(2) {
            val source = factory.createDataSource()
            source.open(DataSpec(Uri.parse("lumen://audius/track/rot")))
            DataSourceUtil.readToEnd(source)
            source.close()
        }

        assertThat(server.requestCount).isEqualTo(1)
        assertThat(cache.keys).containsExactly("audius:rot")
    }
}
