package com.lumen.music.live

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.LumenApp
import com.lumen.music.MainActivity
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.feature.downloads.DownloadsUiState
import com.lumen.music.feature.downloads.DownloadsViewModel
import com.lumen.music.feature.player.NowPlayingViewModel
import com.lumen.music.feature.settings.AudioQualityStorageViewModel
import com.lumen.music.feature.shell.AppStartupViewModel
import com.lumen.music.playback.LumenDownloadService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
@Config(application = LumenApp::class, qualifiers = "w411dp-h914dp-420dpi")
class LiveAppDownloadTest {
    @Before
    fun requireOptIn() {
        assumeTrue("Run with -Plumen.liveApi=true", System.getProperty("lumen.liveApi") == "true")
    }

    private fun waitUntil(
        what: () -> Any? = { null },
        condition: () -> Boolean,
    ) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(90)
        while (!condition()) {
            check(System.nanoTime() < deadline) { "Timed out: ${what()}" }
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20))
            Thread.sleep(10)
        }
    }

    @Test
    fun given_realApp_when_songDownloaded_then_completesAndShowsInDownloads() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        connect(app)
        val activity = Robolectric.buildActivity(MainActivity::class.java).create()
        val models = ViewModelProvider(activity.get())
        models[AppStartupViewModel::class.java]
        val actions = models[NowPlayingViewModel::class.java].trackActions
        val downloads = models[DownloadsViewModel::class.java]
        models[AudioQualityStorageViewModel::class.java].setWifiOnly(false)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        var shown = DownloadsUiState()
        scope.launch { downloads.state.collect { shown = it } }
        val track = runBlocking { LiveSources.audius().trending(0).first { it.durationMs in 60_000..300_000 } }

        actions.download(track) {}
        waitUntil({ shown }) { shown.downloads.songs.isNotEmpty() }
        val started = generateSequence { shadowOf(app).nextStartedService }.mapNotNull { it.component?.className }.toList()
        assertThat(started).contains(LumenDownloadService::class.java.name)
        val service = Robolectric.buildService(LumenDownloadService::class.java).create().startCommand(0, 1)
        waitUntil({ shown }) { summaryOf(shown)?.phase == DownloadPhase.Complete }

        val onDisk = {
            app.filesDir
                .resolve("downloads")
                .walk()
                .filter { it.extension == "exo" }
                .sumOf { it.length() }
        }
        waitUntil({ "${shown.storage} but ${onDisk()} on disk" }) { shown.storage.usedBytes == onDisk() }
        println("LIVE app download ${track.title}: ${shown.storage}, ${onDisk()} on disk")
        assertThat(onDisk()).isGreaterThan(track.durationMs * MIN_BYTES_PER_MS)
        scope.cancel()
        service.destroy()
        activity.destroy()
    }

    private fun connect(app: Application) {
        val manager = app.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        listOf(
            NetworkCapabilities.NET_CAPABILITY_INTERNET,
            NetworkCapabilities.NET_CAPABILITY_VALIDATED,
            NetworkCapabilities.NET_CAPABILITY_NOT_METERED,
        ).forEach { shadowOf(capabilities).addCapability(it) }
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
    }

    private fun summaryOf(state: DownloadsUiState): DownloadSummary? =
        state.downloads.songs
            .firstOrNull()
            ?.summary

    private companion object {
        const val MIN_BYTES_PER_MS = 12
    }
}
