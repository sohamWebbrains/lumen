package com.lumen.music.playback

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceUtil
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.scheduler.Requirements
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.DeviceStorage
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.DownloadStatus
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class OfflinePlaybackTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val database = StandaloneDatabaseProvider(context)
    private val server = MockWebServer()
    private val executor = Executors.newFixedThreadPool(2)
    private val scope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    private val songs = mutableMapOf("one" to Wav.silence(1_500), "two" to Wav.silence(2_500))
    private val tokens = AtomicInteger()
    private val completed = mutableListOf<String>()
    private lateinit var mediaDir: File
    private lateinit var downloadDir: File
    private lateinit var playback: PlaybackCache
    private lateinit var downloads: DownloadCache
    private lateinit var manager: DownloadManager
    private lateinit var engine: Media3DownloadEngine
    private var throttled = false
    private var expiredToken: String? = null
    private var player: ExoPlayer? = null
    private val resolver =
        object : StreamResolver {
            val calls = mutableListOf<Pair<StreamRequest, Boolean>>()

            override suspend fun resolve(
                request: StreamRequest,
                forceRefresh: Boolean,
            ): String {
                synchronized(calls) { calls += request to forceRefresh }
                return server.url("/${request.key.rawId}?token=${if (forceRefresh) "fresh" else "t${tokens.get()}"}").toString()
            }
        }

    @Before
    fun setUp() {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse = respond(request)
            }
        server.start()
        mediaDir = folder.newFolder("media")
        downloadDir = folder.newFolder("downloads")
        playback = PlaybackCache(mediaDir, database) { 64 }
        downloads = DownloadCache(downloadDir, database)
        val sources = PlaybackDataSources.downloading(downloads, OkHttpClient(), "Lumen/test", resolver)
        manager =
            DownloadManager(context, DefaultDownloadIndex(database), TrackDownloaderFactory(sources, executor)).apply {
                maxParallelDownloads = Media3DownloadEngine.MAX_PARALLEL
                minRetryCount = 0
                requirements = Requirements(0)
            }
        engine = Media3DownloadEngine(manager, scope, startService = {}, tickMs = 50, onCompleted = { completed += it })
        scope.launch { engine.state.collect {} }
        waitUntil { engine.state.value.loaded }
    }

    @After
    fun tearDown() {
        player?.release()
        scope.cancel()
        manager.release()
        executor.shutdownNow()
        downloads.cache.release()
        playback.cache.release()
        server.shutdown()
    }

    private fun respond(request: RecordedRequest): MockResponse {
        val url = request.requestUrl!!
        if (expiredToken != null && url.queryParameter("token") == expiredToken) return MockResponse().setResponseCode(403)
        return songs[url.encodedPath.removePrefix("/")]?.let { serve(it, request) } ?: MockResponse().setResponseCode(404)
    }

    private fun serve(
        audio: ByteArray,
        request: RecordedRequest,
    ): MockResponse {
        val start =
            request
                .getHeader("Range")
                ?.removePrefix("bytes=")
                ?.substringBefore('-')
                ?.toInt() ?: 0
        if (start >= audio.size) return MockResponse().setResponseCode(416)
        val body = Buffer().write(audio, start, audio.size - start)
        return MockResponse()
            .setResponseCode(if (request.getHeader("Range") != null) 206 else 200)
            .setHeader("Content-Type", "audio/wav")
            .setHeader("Content-Range", "bytes $start-${audio.size - 1}/${audio.size}")
            .setBody(body)
            .apply { if (throttled) throttleBody(1_024, 100, TimeUnit.MILLISECONDS) }
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        while (!condition()) {
            check(System.nanoTime() < deadline) { "Timed out: ${engine.state.value}" }
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(10))
            Thread.sleep(5)
        }
    }

    private fun onEngine(block: suspend () -> Unit) {
        val job = scope.launch { block() }
        waitUntil { job.isCompleted }
    }

    private fun status(id: String): DownloadStatus? = engine.state.value.statuses["audius:$id"]

    private fun key(id: String) = TrackKey.of(SourceId.AUDIUS, id)

    private fun download(vararg ids: String) {
        onEngine { engine.enqueue(ids.map { DownloadJob(key(it), AudioQuality.High) }) }
        waitUntil { ids.all { status(it)?.state == DownloadState.Completed } }
    }

    private fun playerSources(): DataSource.Factory =
        PlaybackDataSources.offlineFirst(
            downloads,
            PlaybackDataSources.chain(playback.cache, OkHttpClient(), "Lumen/test", resolver),
        ) { AudioQuality.Normal }

    private fun read(id: String): ByteArray {
        val source = playerSources().createDataSource()
        return try {
            source.open(DataSpec(Uri.parse(LumenUri.forTrack(key(id)))))
            DataSourceUtil.readToEnd(source)
        } finally {
            source.close()
        }
    }

    @Test
    fun given_track_when_downloaded_then_storedUnderTheTrackKeyAtTheRequestedQuality() {
        download("one")

        assertThat(downloads.isComplete("audius:one")).isTrue()
        assertThat(downloads.cache.keys).containsExactly("audius:one")
        assertThat(status("one")!!.progress).isEqualTo(1f)
        assertThat(completed).containsExactly("audius:one")
        assertThat(resolver.calls.first().first).isEqualTo(StreamRequest(key("one"), AudioQuality.High, download = true))
    }

    @Test
    fun given_airplaneMode_when_downloadedPlaylistPlays_then_everySongPlaysToTheEnd() {
        download("one", "two")
        server.shutdown()
        val requests = server.requestCount
        val exo =
            TestExoPlayerBuilder(context)
                .setMediaSourceFactory(PlayerFactory.mediaSourceFactory(playerSources()))
                .build()
                .also { player = it }
        val played = mutableListOf<String>()
        exo.addListener(
            object : Player.Listener {
                override fun onMediaItemTransition(
                    mediaItem: androidx.media3.common.MediaItem?,
                    reason: Int,
                ) {
                    mediaItem?.let { played += it.mediaId }
                }
            },
        )

        exo.setMediaItems(listOf("one", "two").map { MediaItemFactory.build(testTrack(SourceId.AUDIUS, it)) })
        exo.prepare()
        exo.play()
        waitUntil { exo.playbackState == Player.STATE_ENDED || exo.playerError != null }

        assertThat(exo.playerError).isNull()
        assertThat(played).containsExactly("audius:one", "audius:two").inOrder()
        assertThat(server.requestCount).isEqualTo(requests)
    }

    @Test
    fun given_airplaneMode_when_trackNotDownloaded_then_readingFails() {
        download("one")
        server.shutdown()

        assertThat(read("one")).isEqualTo(songs["one"])
        assertThrows(IOException::class.java) { read("two") }
    }

    @Test
    fun given_downloadAndStream_when_cacheCleared_then_onlyTheStreamIsRemoved() {
        download("one")
        read("two")
        val storage = DeviceStorage(context, playback, downloads, Dispatchers.Unconfined)
        assertThat(playback.cache.keys).containsExactly("audius:two@Normal")

        runBlocking { storage.clearCache() }

        assertThat(playback.cache.keys).isEmpty()
        assertThat(downloads.isComplete("audius:one")).isTrue()
        assertThat(read("one")).isEqualTo(songs["one"])
    }

    @Test
    fun given_downloads_when_measured_then_matchesFilesOnDiskWithinFivePercent() {
        download("one", "two")
        val audioBytes = songs.values.sumOf { it.size }.toLong()
        val onDisk = downloadDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        val measured = runBlocking { DeviceStorage(context, playback, downloads, Dispatchers.Unconfined).downloads().usedBytes }

        assertThat(measured).isEqualTo(onDisk)
        assertThat(measured.toDouble() / audioBytes).isWithin(0.05).of(1.0)
    }

    @Test
    fun given_expiredLink_when_downloading_then_asksForAFreshOneAndFinishes() {
        expiredToken = "t0"

        download("one")

        assertThat(resolver.calls.map { it.second }).containsAtLeast(false, true).inOrder()
        assertThat(read("one")).isEqualTo(songs["one"])
    }

    @Test
    fun given_pausedDownload_when_resumed_then_continuesFromWhereItStopped() {
        throttled = true
        onEngine { engine.enqueue(listOf(DownloadJob(key("two"), AudioQuality.High))) }
        waitUntil { (status("two")?.bytes ?: 0) > 2_048 }
        onEngine { engine.setPaused(listOf("audius:two"), paused = true) }
        waitUntil { status("two")?.state == DownloadState.Paused }
        throttled = false

        onEngine { engine.setPaused(listOf("audius:two"), paused = false) }
        waitUntil { status("two")?.state == DownloadState.Completed }

        assertThat(read("two")).isEqualTo(songs["two"])
        val ranges = generateSequence { server.takeRequest(0, TimeUnit.MILLISECONDS) }.mapNotNull { it.getHeader("Range") }.toList()
        assertThat(ranges.any { !it.startsWith("bytes=0-") }).isTrue()
    }

    @Test
    fun given_fileChangedWhilePaused_when_resumed_then_startsOverInsteadOfMixingFiles() {
        throttled = true
        onEngine { engine.enqueue(listOf(DownloadJob(key("two"), AudioQuality.High))) }
        waitUntil { (status("two")?.bytes ?: 0) > 2_048 }
        onEngine { engine.setPaused(listOf("audius:two"), paused = true) }
        waitUntil { status("two")?.state == DownloadState.Paused }
        throttled = false
        songs["two"] = Wav.silence(3_000, sampleRate = 16_000)

        onEngine { engine.setPaused(listOf("audius:two"), paused = false) }
        waitUntil { status("two")?.state == DownloadState.Completed }

        assertThat(read("two")).isEqualTo(songs["two"])
    }

    @Test
    fun given_missingTrack_when_downloading_then_reportsFailed() {
        onEngine { engine.enqueue(listOf(DownloadJob(key("gone"), AudioQuality.High))) }

        waitUntil { status("gone")?.state == DownloadState.Failed }
    }

    @Test
    fun given_downloadedTrack_when_removed_then_filesAndStatusGo() {
        download("one")

        onEngine { engine.remove(listOf("audius:one")) }
        waitUntil { downloads.cache.keys.isEmpty() }

        assertThat(status("one")).isNull()
    }

    @Test
    fun given_wifiOnlySetting_when_mapped_then_requiresAnUnmeteredNetwork() {
        assertThat(Media3DownloadEngine.requirementsFor(true).isUnmeteredNetworkRequired).isTrue()
        assertThat(Media3DownloadEngine.requirementsFor(false).isUnmeteredNetworkRequired).isFalse()
        assertThat(Media3DownloadEngine.requirementsFor(false).isNetworkRequired).isTrue()
    }
}
