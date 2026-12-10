package com.lumen.music.feature.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.OutputDevice
import com.lumen.music.playback.OutputKind
import com.lumen.music.playback.OutputState
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.playback.QueueEntry
import com.lumen.music.playback.SleepOption
import com.lumen.music.playback.SleepTimerState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase9ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val track = FixtureCatalog.ApricotReceiver
    private val afterglow = FixtureCatalog.Playlists.first { it.title == "Afterglow Index" }
    private val upNext =
        listOf("Glass Meridian", "Silt in Stereo", "Quiet Antenna").map { title -> FixtureCatalog.AllTracks.first { it.title == title } }
    private val fromContext =
        listOf("Lantern Lattice", "Mica at Midnight", "Opal Relay").map { title -> FixtureCatalog.AllTracks.first { it.title == title } }

    private val playing =
        PlayerUiState(
            connected = true,
            current = track,
            isPlaying = true,
            positionMs = 83_000,
            durationMs = 228_000,
            context = PlaybackContext(PlaybackContext.TYPE_PLAYLIST, afterglow.key, afterglow.title),
            upcoming =
                upNext.mapIndexed { index, item -> QueueEntry(index + 1, item, queued = true) } +
                    fromContext.mapIndexed { index, item -> QueueEntry(index + 1 + upNext.size, item, queued = false) },
        )

    private val outputs =
        OutputState(
            devices =
                listOf(
                    OutputDevice(1, "This phone", OutputKind.Phone, active = true),
                    OutputDevice(2, "Bluetooth headphones", OutputKind.Bluetooth, active = false),
                ),
            volume = 0.68f,
        )

    private val sleep = SleepTimerState(SleepOption.Thirty, totalMs = 1_800_000, remainingMs = 1_440_000)

    private val extras =
        NowPlayingExtras(
            output = outputs,
            lyrics = LyricsUiState.Ready(FixtureCatalog.ApricotLyrics),
        )

    @Composable
    private fun Player(
        page: PlayerPage = PlayerPage.NowPlaying,
        player: PlayerUiState = playing,
        nowPlaying: NowPlayingExtras = extras,
        themeMode: ThemeMode = ThemeMode.Dark,
        open: (PlayerSheets) -> Unit = {},
    ) {
        val context = LocalContext.current
        val overlays = remember { OverlayController() }
        val sheets =
            remember {
                PlayerSheets(
                    overlays = overlays,
                    sleep = SleepControls.inert(sleep),
                    outputs = OutputControls.inert(outputs),
                    text = context::getString,
                )
            }
        LumenTheme(themeMode = themeMode) {
            LumenShell(
                chromeMode = ChromeMode.Full,
                player = player,
                actions = PlayerActions(),
                selectedTab = TopLevelDestination.Home,
                onTabSelected = {},
                playerExpanded = true,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                overlayController = overlays,
                extras = nowPlaying,
                sheets = sheets,
                initialPlayerPage = page,
            ) { Box(Modifier.fillMaxSize()) }
        }
        LaunchedEffect(Unit) { open(sheets) }
    }

    private fun capture(name: String) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    }

    @Test
    fun given_apricotReceiver_when_nowPlaying_then_matchesScreenshot() {
        composeRule.setContent { Player() }

        capture("13-now-playing")
    }

    @Test
    fun given_lightTheme_when_nowPlaying_then_matchesScreenshot() {
        composeRule.setContent { Player(themeMode = ThemeMode.Light) }

        capture("13-now-playing-light")
    }

    @Test
    fun given_sleepTimerRunning_when_nowPlaying_then_timerChipShows() {
        composeRule.setContent { Player(nowPlaying = extras.copy(sleepTimer = sleep)) }

        capture("13-now-playing-timer")
    }

    @Test
    fun given_syncedLyrics_when_lyricsPage_then_matchesScreenshot() {
        composeRule.setContent { Player(page = PlayerPage.Lyrics, player = playing.copy(positionMs = 25_000)) }

        capture("14-lyrics")
    }

    @Test
    fun given_offline_when_lyricsPage_then_emptyStateShows() {
        composeRule.setContent { Player(page = PlayerPage.Lyrics, nowPlaying = extras.copy(lyrics = LyricsUiState.Offline)) }

        capture("14-lyrics-offline")
    }

    @Test
    fun given_queuedAndContextTracks_when_queuePage_then_matchesScreenshot() {
        composeRule.setContent { Player(page = PlayerPage.Queue) }

        capture("15-queue")
    }

    @Test
    fun given_apricotReceiver_when_trackOptions_then_matchesScreenshot() {
        composeRule.setContent { Player(open = { it.trackOptions(track) }) }

        capture("16-track-options")
    }

    @Test
    fun given_apricotReceiver_when_shareSheet_then_matchesScreenshot() {
        composeRule.setContent { Player(open = { it.share(track) }) }

        capture("26-share")
    }

    @Test
    fun given_thirtyMinutes_when_sleepTimerSheet_then_matchesScreenshot() {
        composeRule.setContent { Player(open = { it.sleepTimer() }) }

        capture("27-sleep-timer")
    }

    @Test
    fun given_phoneAndHeadphones_when_outputSheet_then_matchesScreenshot() {
        composeRule.setContent { Player(open = { it.outputDevices() }) }

        capture("28-output-devices")
    }

    private companion object {
        const val SETTLE_MS = 1_500L
    }
}
