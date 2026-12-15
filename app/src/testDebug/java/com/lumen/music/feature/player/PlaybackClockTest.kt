package com.lumen.music.feature.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.feature.shell.MiniPlayerRow
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.testutil.testTrack
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaybackClockTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state = PlayerUiState(current = testTrack(SourceId.AUDIUS, "a"), isPlaying = true, durationMs = 200_000)

    @Test
    fun given_livePosition_when_ticking_then_seekBarFollowsAndParentIsNotRecomposed() {
        val position = mutableLongStateOf(10_000)
        var compositions = 0
        composeRule.setContent {
            LumenTheme(themeMode = ThemeMode.Dark) {
                CompositionLocalProvider(LocalPlaybackClock provides { position.longValue }) {
                    SideEffect { compositions++ }
                    PlaybackSeekBar(state, onSeek = {})
                }
            }
        }
        composeRule.onNode(hasStateDescription("0:10 of 3:20")).assertExists()

        composeRule.runOnIdle { position.longValue = 70_000 }

        composeRule.onNode(hasStateDescription("1:10 of 3:20")).assertExists()
        assertThat(compositions).isEqualTo(1)
    }

    @Test
    fun given_noClock_when_miniPlayerShown_then_statePositionIsUsed() {
        composeRule.setContent {
            LumenTheme(themeMode = ThemeMode.Dark) { MiniPlayerRow(state.copy(positionMs = 50_000), PlayerActions(), onExpand = {}) }
        }

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertIsDisplayed()
        assertThat(state.progressAt(50_000)).isEqualTo(0.25f)
    }

    @Test
    fun given_twoTicks_when_positionRemoved_then_statesAreEqual() {
        val earlier = state.copy(positionMs = 250, bufferedPositionMs = 1_000)
        val later = state.copy(positionMs = 500, bufferedPositionMs = 2_000)

        assertThat(earlier.withoutPosition()).isEqualTo(later.withoutPosition())
        assertThat(PlayerUiState().progressAt(500)).isEqualTo(0f)
    }
}
