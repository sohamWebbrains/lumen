package com.lumen.music.live

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceUtil
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.PlaceholderDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.source.MusicSource
import com.lumen.music.di.NetworkModule
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.DownloadCache
import com.lumen.music.playback.DownloadJob
import com.lumen.music.playback.LumenUri
import com.lumen.music.playback.Media3DownloadEngine
import com.lumen.music.playback.PlaybackDataSources
import com.lumen.music.playback.StreamResolver
import com.lumen.music.playback.TrackDownloaderFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.IOException
import java.util.concurrent.Executor

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class LiveDownloadSmokeTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun requireOptIn() {
        assumeTrue("Run with -Plumen.liveApi=true", System.getProperty("lumen.liveApi") == "true")
    }

    private fun download(
        source: MusicSource,
        quality: AudioQuality,
        pick: suspend (MusicSource) -> Track,
    ): ByteArray {
        val track = runBlocking { pick(source) }
        val cache =
            DownloadCache(folder.newFolder(), StandaloneDatabaseProvider(ApplicationProvider.getApplicationContext()))
        val resolver =
            StreamResolver { request, _ ->
                requireNotNull(source.downloadUri(track, requireNotNull(request.quality)))
            }
        val client =
            LiveSources.base
                .newBuilder()
                .cache(null)
                .build()
        val sources = PlaybackDataSources.downloading(cache, client, NetworkModule.userAgent, resolver)
        val request = Media3DownloadEngine.requestOf(DownloadJob(track.key, quality))
        TrackDownloaderFactory(sources, Executor(Runnable::run)).createDownloader(request).download(null)

        assertThat(cache.isComplete(track.key.value)).isTrue()
        val noNetwork = DataSource.Factory { ResolvingDataSource(PlaceholderDataSource.INSTANCE) { throw IOException("offline") } }
        val stored = PlaybackDataSources.offlineFirst(cache, noNetwork) { AudioQuality.Low }.createDataSource()
        stored.open(DataSpec(Uri.parse(LumenUri.forTrack(track.key))))
        val audio = DataSourceUtil.readToEnd(stored)
        stored.close()
        cache.cache.release()
        println("LIVE download ${track.title} - ${track.artist.name} [${track.key}] ${audio.size} bytes, ${track.durationMs} ms")
        return audio
    }

    private suspend fun short(tracks: List<Track>): Track = tracks.first { it.durationMs in 60_000..420_000 }

    @Test
    fun given_jamendoVeryHigh_when_downloaded_then_savesFlac() {
        val audio = download(LiveSources.jamendo(), AudioQuality.VeryHigh) { short(it.trending(0)) }

        assertThat(String(audio, 0, 4)).isEqualTo("fLaC")
    }

    @Test
    fun given_audius_when_downloaded_then_savesTheWholeFile() {
        assertThat(download(LiveSources.audius(), AudioQuality.High) { short(it.trending(0)) }.size).isGreaterThan(MIN_BYTES)
    }

    @Test
    fun given_jioSaavn_when_downloaded_then_savesTheWholeFile() {
        assertThat(download(LiveSources.saavn(), AudioQuality.High) { short(it.search("believer", 0)) }.size).isGreaterThan(MIN_BYTES)
    }

    @Test
    fun given_youTubeMusic_when_downloaded_then_savesTheWholeFile() {
        val audio = download(LiveSources.ytMusic(), AudioQuality.High) { short(it.search("believer imagine dragons", 0)) }

        assertThat(audio.size).isGreaterThan(MIN_BYTES)
    }

    private companion object {
        const val MIN_BYTES = 500_000
    }
}
