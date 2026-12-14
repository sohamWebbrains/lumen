package com.lumen.music.feature.downloads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.component.OfflineState
import com.lumen.music.core.designsystem.component.OfflineTags
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.data.local.StorageUsage
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.DownloadedCollection
import com.lumen.music.domain.model.DownloadedSong
import com.lumen.music.domain.model.DownloadsSnapshot
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.library.LibraryTags
import com.lumen.music.feature.library.LikedActions
import com.lumen.music.feature.library.LikedSongsContent
import com.lumen.music.feature.library.LikedUiState
import com.lumen.music.feature.settings.AudioQualityStorageActions
import com.lumen.music.feature.settings.AudioQualityStorageContent
import com.lumen.music.feature.settings.AudioQualityStorageState
import com.lumen.music.feature.settings.AudioQualityStorageTags
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase12ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val playing =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 82_000,
            durationMs = 228_000,
        )

    private fun track(title: String): Track = FixtureCatalog.AllTracks.first { it.title == title }

    private fun collection(
        title: String,
        count: Int,
        summary: DownloadSummary,
    ) = DownloadedCollection(
        DownloadCollection("audius:$title", DownloadKind.Playlist, title, null, null, SourceId.AUDIUS),
        List(count) { "audius:$title-$it" },
        summary,
    )

    private val complete = DownloadSummary(DownloadPhase.Complete, 1f, 1)
    private val downloads =
        DownloadsUiState(
            loaded = true,
            storage = StorageUsage(2_400_000_000, 64_000_000_000),
            downloads =
                DownloadsSnapshot(
                    collections =
                        listOf(
                            collection("Afterglow Index", 36, complete),
                            collection("Low Sun Club", 32, DownloadSummary(DownloadPhase.Downloading, 0.64f, 32)),
                        ),
                    songs =
                        listOf("Apricot Receiver", "Glass Meridian", "Silt in Stereo", "Quiet Antenna")
                            .map { DownloadedSong(track(it), complete) },
                ),
        )

    private val storage =
        AudioQualityStorageState(
            streaming = AudioQuality.High,
            download = AudioQuality.VeryHigh,
            cacheBytes = 640_000_000,
            cacheLimitMb = 2048,
            activeLimitMb = 2048,
        )

    @Composable
    private fun Shell(
        chrome: ChromeMode = ChromeMode.Full,
        player: PlayerUiState = playing,
        offline: Boolean = false,
        theme: ThemeMode = ThemeMode.Dark,
        onOpenDownloads: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        LumenTheme(themeMode = theme) {
            LumenShell(
                chromeMode = chrome,
                player = player,
                actions = PlayerActions(),
                selectedTab = TopLevelDestination.Library,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                offline = offline,
                onOpenDownloads = onOpenDownloads,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
    }

    private fun capture(name: String) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    }

    @Test
    fun given_downloads_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { DownloadsContent(downloads, DownloadsActions()) } }

        capture("21-downloads")
    }

    @Test
    fun given_downloadsInLightTheme_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell(theme = ThemeMode.Light) { DownloadsContent(downloads, DownloadsActions()) } }

        capture("21-downloads-light")
    }

    @Test
    fun given_mixedProgress_when_offline_then_everyStateReadsClearly() {
        val states =
            downloads.copy(
                storage = StorageUsage(0, 64_000_000_000),
                downloads =
                    DownloadsSnapshot(
                        collections =
                            listOf(
                                collection("Paused One", 12, DownloadSummary(DownloadPhase.Paused, 0.4f, 12)),
                                collection("Waiting Two", 8, DownloadSummary(DownloadPhase.Waiting, 0.1f, 8)),
                                collection("Failed Three", 9, DownloadSummary(DownloadPhase.Failed, 0.7f, 9, failed = 2)),
                            ),
                        songs = listOf(DownloadedSong(track("Glass Meridian"), DownloadSummary(DownloadPhase.Failed, 0f, 1, failed = 1))),
                    ),
            )
        composeRule.setContent { Shell(player = PlayerUiState(), offline = true) { DownloadsContent(states, DownloadsActions()) } }

        composeRule.onNodeWithText("Paused · 40%").assertExists()
        composeRule.onNodeWithText("Waiting for Wi-Fi").assertExists()
        composeRule.onNodeWithText("2 songs didn’t download · Tap to retry").assertExists()
        capture("21-downloads-states")
    }

    @Test
    fun given_noDownloads_when_opened_then_explainsHowToAddThem() {
        val empty = DownloadsUiState(loaded = true, storage = StorageUsage(0, 64_000_000_000))
        composeRule.setContent { Shell(player = PlayerUiState()) { DownloadsContent(empty, DownloadsActions()) } }

        composeRule.onNodeWithTag(DownloadsTags.EMPTY).assertExists()
        capture("21-downloads-empty")
    }

    @Test
    fun given_storageSettings_when_opened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(chrome = ChromeMode.None) { AudioQualityStorageContent(storage, AudioQualityStorageActions()) }
        }

        capture("33-audio-quality-storage")
    }

    @Test
    fun given_noConnectionOrCache_when_shown_then_offlineStateMatchesScreenshot() {
        var opened = 0
        composeRule.setContent {
            Shell(player = PlayerUiState(), offline = true, onOpenDownloads = { opened++ }) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { OfflineState() }
            }
        }
        capture("35a-offline")

        composeRule.onNodeWithTag(OfflineTags.GO_TO_DOWNLOADS).performClick()

        assertThat(opened).isEqualTo(1)
    }

    @Test
    fun given_connectionReturns_when_offline_then_bannerSlidesAway() {
        var offline by mutableStateOf(true)
        composeRule.setContent { Shell(offline = offline) { DownloadsContent(downloads, DownloadsActions()) } }
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onNodeWithTag(OfflineTags.BANNER).assertIsDisplayed()

        offline = false
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)

        composeRule.onAllNodesWithTag(OfflineTags.BANNER).assertCountEquals(0)
    }

    @Test
    fun given_rows_when_ringTappedAndSwiped_then_callsTheRightAction() {
        val ringed = mutableListOf<String>()
        val removed = mutableListOf<String>()
        val opened = mutableListOf<String>()
        val actions =
            DownloadsActions(
                onOpen = { opened += it.collection.title },
                onCollectionRing = { ringed += it.collection.title },
                onRemoveCollection = { removed += it.collection.title },
                onRemoveSong = { removed += it.track.title },
            )
        composeRule.setContent { Shell(player = PlayerUiState()) { DownloadsContent(downloads, actions) } }

        composeRule.onAllNodesWithTag(DownloadsTags.RING, useUnmergedTree = true).onFirst().performClick()
        composeRule.onNodeWithText("Low Sun Club").performClick()
        composeRule.onAllNodesWithTag(DownloadsTags.COLLECTION).onFirst().performTouchInput { swipeLeft() }
        composeRule.onNode(hasTestTag(DownloadsTags.SONG) and hasText("Glass Meridian")).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertThat(ringed).containsExactly("Afterglow Index")
        assertThat(opened).containsExactly("Low Sun Club")
        assertThat(removed).containsExactly("Afterglow Index", "Glass Meridian").inOrder()
    }

    @Test
    fun given_storageSettings_when_controlsUsed_then_reportsEachChange() {
        val log = mutableListOf<String>()
        val actions =
            AudioQualityStorageActions(
                onStreaming = { log += "stream:$it" },
                onDownload = { log += "download:$it" },
                onWifiOnly = { log += "wifi:$it" },
                onCacheLimit = { log += "limit:$it" },
                onClear = { log += "clear" },
            )
        composeRule.setContent {
            Shell(chrome = ChromeMode.None) { AudioQualityStorageContent(storage.copy(cacheLimitMb = 512), actions) }
        }

        composeRule.onNodeWithTag(AudioQualityStorageTags.streaming(AudioQuality.Low)).performClick()
        composeRule.onNodeWithTag(AudioQualityStorageTags.download(AudioQuality.Normal)).performClick()
        composeRule.onNodeWithTag(AudioQualityStorageTags.WIFI_ONLY).performClick()
        composeRule.onNodeWithTag(AudioQualityStorageTags.limit(1024)).performClick()
        composeRule.onNodeWithTag(AudioQualityStorageTags.CLEAR).performClick()

        composeRule.onNodeWithTag(AudioQualityStorageTags.LIMIT_HINT).assertExists()
        assertThat(log).containsExactly("stream:Low", "download:Normal", "wifi:false", "limit:1024", "clear").inOrder()
    }

    @Test
    fun given_likedSongsDownloading_when_shown_then_switchIsOnWithProgress() {
        var asked: Boolean? = null
        val state =
            LikedUiState(
                true,
                FixtureCatalog.AfterglowTracks,
                downloading = true,
                download = DownloadSummary(DownloadPhase.Downloading, 0.5f, 6),
            )
        composeRule.setContent { Shell { LikedSongsContent(state, LikedActions(onDownload = { asked = it })) } }

        composeRule.onNodeWithText("Downloading · 50%").assertExists()
        composeRule.onNodeWithTag(LibraryTags.LIKED_DOWNLOAD).performClick()

        assertThat(asked).isFalse()
    }

    private companion object {
        const val SETTLE_MS = 1_500L
    }
}
