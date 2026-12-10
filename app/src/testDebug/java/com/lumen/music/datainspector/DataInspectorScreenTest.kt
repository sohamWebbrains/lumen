package com.lumen.music.datainspector

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.SourceId
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class DataInspectorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state =
        DataInspectorState(
            loading = false,
            online = true,
            fixtureMode = false,
            audiusHost = "https://api.audius.co",
            sections =
                listOf(
                    SourceSection(SourceId.AUDIUS, FixtureCatalog.AfterglowTracks.take(3)),
                    SourceSection(SourceId.JAMENDO, FixtureCatalog.MidnightTracks.take(1)),
                ),
            likedCount = 12,
            playlistCount = 3,
            recentCount = 40,
            followCount = 5,
            lastPlaybackEvent = "Couldn't play this track: Hollow Prism (skipped)",
        )

    private val player =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 83_000,
            durationMs = 228_000,
            queue = listOf(FixtureCatalog.ApricotReceiver, FixtureCatalog.MidnightTracks.first()),
            currentIndex = 0,
            context = PlaybackContext(PlaybackContext.TYPE_DEBUG, "debug:back-to-back", "Lumen Data"),
        )

    @Test
    fun given_state_when_shown_then_listsTracksPerSourceAndErrors() {
        var refreshes = 0
        var backToBack = 0
        var skips = 0
        composeRule.setContent {
            LumenTheme {
                DataInspectorScreen(
                    state,
                    onRefresh = { refreshes++ },
                    player = player,
                    onPlayBackToBack = { backToBack++ },
                    onSkip = { skips++ },
                )
            }
        }

        composeRule.onNodeWithText("https://api.audius.co").assertIsDisplayed()
        composeRule.onNodeWithText("Apricot Receiver · Iona Veyl").assertIsDisplayed()
        composeRule.onNodeWithText("Playing from debug · Lumen Data").assertIsDisplayed()
        composeRule.onNodeWithText("Couldn't play this track: Hollow Prism (skipped)").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").performClick()
        composeRule.onNodeWithText("Play Audius → Jamendo").performClick()
        composeRule.onNodeWithText("Next").performClick()
        assertThat(refreshes).isEqualTo(1)
        assertThat(backToBack).isEqualTo(1)
        assertThat(skips).isEqualTo(1)
        assertThat(state.backToBackTracks.map { it.title }).containsExactly("Apricot Receiver", "Mica at Midnight").inOrder()
    }

    @Test
    fun given_state_when_shown_then_matchesScreenshot() {
        composeRule.setContent { LumenTheme { DataInspectorScreen(state, onRefresh = {}, player = player) } }

        composeRule.onRoot().captureRoboImage("src/test/screenshots/debug/data_inspector.png")
    }
}
