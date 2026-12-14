package com.lumen.music.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.component.OfflineTags
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.feature.mix.MadeForYouContent
import com.lumen.music.feature.mix.MadeForYouUiState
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
class Phase6ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val player =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 82_000,
            durationMs = 228_000,
        )

    @Composable
    private fun Shell(
        mode: ChromeMode = ChromeMode.Full,
        offline: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        LumenTheme {
            LumenShell(
                chromeMode = mode,
                player = player,
                actions = PlayerActions(),
                selectedTab = TopLevelDestination.Home,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                offline = offline,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
    }

    @Test
    fun given_fixtureData_when_home_then_matchesScreenshot() {
        composeRule.setContent { Shell { HomeContent(HomeFixtures.Ready, HomeActions()) } }

        composeRule.onRoot().captureRoboImage(path("04-home"))
    }

    @Test
    fun given_sectionsLoading_when_home_then_shimmersShow() {
        composeRule.setContent { Shell { HomeContent(HomeUiState(greeting = Greeting.Morning), HomeActions()) } }

        composeRule.onRoot().captureRoboImage(path("04-home-loading"))
    }

    @Test
    fun given_offline_when_home_then_bannerAndCachedMixesOnly() {
        val offline =
            HomeUiState(
                greeting = Greeting.Night,
                offline = true,
                shortcuts = SectionState.Ready(HomeFixtures.Shortcuts.takeLast(3)),
                mixes = SectionState.Ready(HomeFixtures.Mixes),
                trending = SectionState.Ready(emptyList()),
                fresh = SectionState.Ready(emptyList()),
                recentArtists = SectionState.Ready(HomeFixtures.RecentArtists),
            )
        composeRule.setContent { Shell(offline = true) { HomeContent(offline, HomeActions()) } }
        composeRule.mainClock.advanceTimeBy(BANNER_MS)
        composeRule.onNodeWithTag(OfflineTags.BANNER).assertIsDisplayed()

        composeRule.onRoot().captureRoboImage(path("04-home-offline"))
    }

    @Test
    fun given_mixes_when_madeForYou_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(ChromeMode.Full) { MadeForYouContent(MadeForYouUiState(SectionState.Ready(HomeFixtures.Mixes)), {}, {}, {}, {}) }
        }

        composeRule.onRoot().captureRoboImage(path("23-made-for-you"))
    }

    private fun path(name: String) = "src/test/screenshots/screens/$name.png"

    private companion object {
        const val BANNER_MS = 1_500L
    }
}
