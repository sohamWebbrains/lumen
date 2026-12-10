package com.lumen.music.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.domain.model.SourceId
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.testutil.testTrack
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class LumenShellTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val track = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl")
    private val playing = PlayerUiState(connected = true, current = track, isPlaying = true, positionMs = 60_000, durationMs = 228_000)

    private fun setShell(
        mode: ChromeMode,
        player: PlayerUiState = playing,
        showSplash: Boolean = false,
        actions: PlayerActions = PlayerActions(),
        onTab: (TopLevelDestination) -> Unit = {},
    ) {
        composeRule.setContent {
            var expanded by remember { mutableStateOf(false) }
            LumenTheme {
                LumenShell(
                    chromeMode = mode,
                    player = player,
                    actions = actions,
                    selectedTab = TopLevelDestination.Home,
                    onTabSelected = onTab,
                    playerExpanded = expanded,
                    onPlayerExpandedChange = { expanded = it },
                    showSplash = showSplash,
                    onSplashBloomFinished = {},
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
    }

    @Test
    fun given_mainTab_when_trackLoaded_then_navBarAndMiniPlayerShown() {
        var tab: TopLevelDestination? = null
        setShell(ChromeMode.Full, onTab = { tab = it })

        composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertIsDisplayed()
        composeRule.onNodeWithText("Apricot Receiver").assertIsDisplayed()
        composeRule.onNodeWithText("Library").performClick()
        assertThat(tab).isEqualTo(TopLevelDestination.Library)
    }

    @Test
    fun given_detailScreen_when_shown_then_onlyMiniPlayer() {
        setShell(ChromeMode.MiniPlayerOnly)

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()
    }

    @Test
    fun given_onboarding_when_shown_then_noChrome() {
        setShell(ChromeMode.None)

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertDoesNotExist()
        composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()
    }

    @Test
    fun given_nothingPlaying_when_mainTab_then_navBarWithoutMiniPlayer() {
        setShell(ChromeMode.Full, player = PlayerUiState())

        composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertDoesNotExist()
    }

    @Test
    fun given_miniPlayer_when_tappedAndNextPressed_then_expandsAndSkips() {
        var nexts = 0
        setShell(ChromeMode.Full, actions = PlayerActions(onNext = { nexts++ }))

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER_NEXT).performClick()
        assertThat(nexts).isEqualTo(1)

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).performClick()
        composeRule.onNodeWithTag(LumenRootTags.EXPANDED_PLAYER).assertIsDisplayed()
    }

    @Test
    fun given_miniPlayer_when_swipedLeft_then_skipsToNext() {
        var nexts = 0
        setShell(ChromeMode.Full, actions = PlayerActions(onNext = { nexts++ }))

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertThat(nexts).isEqualTo(1)
    }

    @Test
    fun given_startup_when_splashVisible_then_wordmarkShown() {
        setShell(ChromeMode.None, showSplash = true)

        composeRule.onNodeWithTag(LumenRootTags.SPLASH).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.TITLE).assertExists()
    }
}
