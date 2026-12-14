package com.lumen.music.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.account.ConnectedServices
import com.lumen.music.data.importer.ImportReadiness
import com.lumen.music.data.source.SourceState
import com.lumen.music.data.source.SourceStatus
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.data.source.lrclib.LyricsCandidate
import com.lumen.music.domain.model.ExternalPlaylistSummary
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.UnmatchedTrack
import com.lumen.music.feature.home.HomeActions
import com.lumen.music.feature.home.HomeContent
import com.lumen.music.feature.home.HomeFilter
import com.lumen.music.feature.home.HomeFixtures
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.importer.ImportContent
import com.lumen.music.feature.importer.ImportUiState
import com.lumen.music.feature.player.LyricsOptionsSheet
import com.lumen.music.feature.player.LyricsSearchSheet
import com.lumen.music.feature.player.LyricsTools
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase11ScreenshotTest {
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

    private val tools =
        LyricsTools(
            search = {
                listOf(
                    LyricsCandidate(1, "Apricot Receiver", "Iona Veyl", "Afterglow Index", 228_000, synced = true, instrumental = false),
                    LyricsCandidate(2, "Apricot Receiver (Live)", "Iona Veyl", "Live Tapes", 260_000, synced = true, instrumental = false),
                    LyricsCandidate(3, "Apricot Receiver", "Cover Band", null, 230_000, synced = false, instrumental = false),
                )
            },
            choose = { _, _ -> },
            adjustOffset = { _, _ -> },
            offset = { flowOf(500L) },
        )

    @Composable
    private fun Shell(
        tab: TopLevelDestination = TopLevelDestination.Library,
        open: (OverlayController) -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        val overlays = remember { OverlayController() }
        LumenTheme {
            LumenShell(
                chromeMode = ChromeMode.Full,
                player = playing,
                actions = PlayerActions(),
                selectedTab = tab,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                overlayController = overlays,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
        LaunchedEffect(Unit) { open(overlays) }
    }

    private fun capture(name: String) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    }

    @Test
    fun given_mixedSourceHealth_when_sourcesSettings_then_matchesScreenshot() {
        val state =
            SourcesSettingsState(
                sources =
                    listOf(
                        SourceRow(SourceId.YTMUSIC, true, SourceStatus(SourceState.Working)),
                        SourceRow(SourceId.SAAVN, true, SourceStatus(SourceState.RegionBlocked)),
                        SourceRow(SourceId.AUDIUS, true, SourceStatus(SourceState.Failing)),
                        SourceRow(SourceId.JAMENDO, false, SourceStatus()),
                    ),
                defaultSearchSource = SourceId.YTMUSIC,
                ytCountry = "IN",
                services = ConnectedServices(spotifyUser = "Test Listener", spotifyConnected = true),
                spotifyConfigured = true,
                lastFmConfigured = false,
            )
        composeRule.setContent { Shell { SourcesSettingsContent(state, SourcesSettingsActions()) } }

        capture("40-sources-settings")
    }

    @Test
    fun given_lastFmConnectedWithQueue_when_sourcesSettings_then_showsWaitingScrobbles() {
        val state =
            SourcesSettingsState(
                services = ConnectedServices(lastFmUser = "testlistener"),
                queuedScrobbles = 3,
                lastFmConfigured = true,
            )
        composeRule.setContent { Shell { SourcesSettingsContent(state, SourcesSettingsActions()) } }

        composeRule.onNodeWithTag("sources_settings").performScrollToNode(hasText("testlistener • 3 scrobbles waiting to send"))
        composeRule.onNodeWithText("testlistener • 3 scrobbles waiting to send").assertExists()
    }

    @Test
    fun given_importRunning_when_importSheet_then_matchesScreenshot() {
        val progress =
            ImportProgress(
                id = "job",
                title = "Evening Drive",
                state = ImportState.Done,
                total = 42,
                processed = 42,
                matched = 39,
                playlistId = "p1",
                unmatched =
                    listOf(
                        UnmatchedTrack("Glass Harbour (Demo)", "Moth Vale"),
                        UnmatchedTrack("Static Bloom", "Iona Veyl"),
                        UnmatchedTrack("Paper Lanterns", "Senn Tavi"),
                    ),
                error = null,
            )
        composeRule.setContent {
            Shell(open = { overlays ->
                overlays.showSheet {
                    ImportContent(
                        ImportUiState(
                            link = "https://open.spotify.com/playlist/x",
                            readiness = ImportReadiness.Ready,
                            progress = progress,
                        ),
                        {
                        },
                        {},
                        {},
                        {},
                        {},
                    )
                }
            }) {}
        }

        capture("41-import-summary")
    }

    @Test
    fun given_spotifyNotConnected_when_importSheet_then_offersConnect() {
        composeRule.setContent {
            Shell(open = { overlays ->
                overlays.showSheet {
                    ImportContent(
                        ImportUiState(
                            link = "https://open.spotify.com/playlist/x",
                            readiness = ImportReadiness.SpotifyNeedsConnect,
                        ),
                        {
                        },
                        {},
                        {},
                        {},
                        {},
                    )
                }
            }) {}
        }

        capture("42-import-connect")
    }

    @Test
    fun given_spotifyConnected_when_importSheet_then_listsTheirPlaylists() {
        val mine =
            listOf(
                ExternalPlaylistSummary("a", "Evening Drive", 42, null, "https://open.spotify.com/playlist/a"),
                ExternalPlaylistSummary("b", "Gym", 1, null, "https://open.spotify.com/playlist/b"),
                ExternalPlaylistSummary("c", "Rainy Day", 7, null, "https://open.spotify.com/playlist/c"),
            )
        composeRule.setContent {
            Shell(open = { overlays ->
                overlays.showSheet {
                    ImportContent(ImportUiState(spotifyPlaylists = mine), {}, {}, {}, {}, {})
                }
            }) {}
        }

        capture("47-import-my-playlists")
    }

    @Test
    fun given_syncedLyrics_when_lyricsOptions_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(open = { overlays ->
                overlays.showSheet { LyricsOptionsSheet(FixtureCatalog.ApricotReceiver, tools, synced = true, onSearch = {}, onMore = {}) }
            }) {}
        }

        capture("43-lyrics-options")
    }

    @Test
    fun given_candidates_when_lyricsSearch_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(open = { overlays ->
                overlays.showSheet { LyricsSearchSheet(FixtureCatalog.ApricotReceiver, tools, onChosen = {}) }
            }) {}
        }

        capture("44-lyrics-search")
    }

    @Test
    fun given_chartsAndSourceShelves_when_homeMusicFilter_then_matchesScreenshot() {
        val charts = FixtureCatalog.Playlists.take(4)
        val shelf =
            HomeShelf(
                "ytmusic:shelf",
                SourceId.YTMUSIC,
                "Late night picks",
                FixtureCatalog.Trending.take(6).map { ShelfItem.TrackItem(it) },
            )
        val state =
            HomeFixtures.Ready.copy(
                filter = HomeFilter.Music,
                charts = SectionState.Ready(charts),
                sourceShelves = listOf(shelf),
            )
        composeRule.setContent { Shell(tab = TopLevelDestination.Home) { HomeContent(state, HomeActions()) } }

        capture("45-home-charts")
    }

    private companion object {
        const val SETTLE_MS = 1_200L
    }
}
