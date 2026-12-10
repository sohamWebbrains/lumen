package com.lumen.music.feature.player

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.glass.SNACKBAR_ACTION_TAG
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.shell.LumenRootTags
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
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class PlayerExperienceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val track = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl")
    private val queued = testTrack(SourceId.JAMENDO, "d", title = "Quiet Antenna", artist = "Orris Fern")
    private val next = testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian", artist = "Maro Venn")
    private val playing =
        PlayerUiState(
            connected = true,
            current = track,
            isPlaying = true,
            positionMs = 60_000,
            durationMs = 228_000,
            context = PlaybackContext(PlaybackContext.TYPE_PLAYLIST, "local:p", "Afterglow Index"),
            upcoming = listOf(QueueEntry(1, queued, queued = true), QueueEntry(2, next, queued = false)),
        )
    private val headphones = OutputDevice(3, "Nimbus Buds", OutputKind.Bluetooth, active = false)
    private val outputs =
        OutputState(listOf(OutputDevice(1, "This phone", OutputKind.Phone, active = true), headphones), volume = 0.5f)

    private class RecordingActions : TrackActions {
        val calls = mutableListOf<String>()

        override fun isLiked(track: Track): Flow<Boolean> = flowOf(false)

        override fun toggleLike(track: Track) {
            calls += "like:${track.title}"
        }

        override fun playNext(track: Track) {
            calls += "next:${track.title}"
        }

        override fun addToQueue(track: Track) {
            calls += "queue:${track.title}"
        }

        override fun hide(track: Track) {
            calls += "hide:${track.title}"
        }

        override fun unhide(track: Track) {
            calls += "unhide:${track.title}"
        }
    }

    private val trackActions = RecordingActions()
    private val sleepStarts = mutableListOf<SleepOption>()
    private val selectedOutputs = mutableListOf<OutputDevice>()
    private var expandedState = false

    private fun setPlayer(
        expanded: Boolean = true,
        actions: PlayerActions = PlayerActions(),
        extras: NowPlayingExtras = NowPlayingExtras(output = outputs),
        player: PlayerUiState = playing,
    ) {
        composeRule.setContent {
            var isExpanded by remember { mutableStateOf(expanded) }
            expandedState = isExpanded
            val overlays = remember { OverlayController() }
            val sheets =
                remember {
                    PlayerSheets(
                        overlays = overlays,
                        actions = trackActions,
                        sleep = SleepControls(MutableStateFlow(SleepTimerState()), { sleepStarts += it }, {}),
                        outputs = OutputControls(flowOf(outputs), { selectedOutputs += it }, {}, {}),
                        text = context::getString,
                    )
                }
            LumenTheme {
                LumenShell(
                    chromeMode = ChromeMode.Full,
                    player = player,
                    actions = actions,
                    selectedTab = TopLevelDestination.Home,
                    onTabSelected = {},
                    playerExpanded = isExpanded,
                    onPlayerExpandedChange = { isExpanded = it },
                    showSplash = false,
                    onSplashBloomFinished = {},
                    overlayController = overlays,
                    extras = extras,
                    sheets = sheets,
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun given_miniPlayer_when_swipedUp_then_expandsAndCollapseButtonReturns() {
        setPlayer(expanded = false)

        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).performTouchInput { swipeUp(durationMillis = 200) }
        composeRule.waitForIdle()
        assertThat(expandedState).isTrue()
        composeRule.onNodeWithTag(NowPlayingTags.SCREEN).assertIsDisplayed()
        composeRule.onNodeWithTag(NowPlayingTags.TITLE).assertIsDisplayed()

        composeRule.onNodeWithTag(NowPlayingTags.COLLAPSE).performClick()
        composeRule.waitForIdle()
        assertThat(expandedState).isFalse()
        composeRule.onNodeWithTag(NowPlayingTags.SCREEN).assertDoesNotExist()
        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertIsDisplayed()
    }

    @Test
    fun given_expandedPlayer_when_draggedDownPastThreshold_then_collapses() {
        setPlayer()

        composeRule.onNodeWithTag(LumenRootTags.EXPANDED_PLAYER).performTouchInput {
            swipeDown(startY = height * 0.12f, endY = height * 0.8f, durationMillis = 300)
        }
        composeRule.waitForIdle()

        assertThat(expandedState).isFalse()
        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertIsDisplayed()
    }

    @Test
    fun given_expandedPlayer_when_draggedSlightlyAndSlowly_then_springsBackOpen() {
        setPlayer()

        composeRule.onNodeWithTag(LumenRootTags.EXPANDED_PLAYER).performTouchInput {
            swipeDown(startY = height * 0.12f, endY = height * 0.2f, durationMillis = 1_500)
        }
        composeRule.waitForIdle()

        assertThat(expandedState).isTrue()
        composeRule.onNodeWithTag(NowPlayingTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun given_nowPlaying_when_tappingControls_then_actionsFire() {
        val calls = mutableListOf<String>()
        setPlayer(
            actions =
                PlayerActions(
                    onTogglePlay = { calls += "play" },
                    onToggleShuffle = { calls += "shuffle" },
                    onCycleRepeat = { calls += "repeat" },
                    onToggleLike = { calls += "like" },
                    onNext = { calls += "next" },
                ),
        )

        composeRule.onNodeWithTag(NowPlayingTags.SHUFFLE).performClick()
        composeRule.onNodeWithTag(NowPlayingTags.REPEAT).performClick()
        composeRule.onNodeWithTag(NowPlayingTags.LIKE).performClick()
        composeRule.onNodeWithTag(NowPlayingTags.ARTWORK).performTouchInput { swipeLeft(durationMillis = 150) }
        composeRule.waitForIdle()

        assertThat(calls).containsExactly("shuffle", "repeat", "like", "next").inOrder()
        composeRule.onNodeWithText("Playing from playlist".uppercase(), substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun given_queueButton_when_opened_then_sectionsShownAndRowsSkipOrNavigateBack() {
        val skipped = mutableListOf<Int>()
        setPlayer(actions = PlayerActions(onSkipTo = { skipped += it }))

        composeRule.onNodeWithTag(NowPlayingTags.QUEUE).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(QueueTags.PAGE).assertIsDisplayed()
        composeRule.onNodeWithTag(QueueTags.QUEUED_HEADER).assertIsDisplayed()
        composeRule.onNodeWithText("Next from: Afterglow Index").assertIsDisplayed()
        composeRule.onNodeWithTag(QueueTags.row(2)).performClick()
        assertThat(skipped).containsExactly(2)

        composeRule.onNodeWithContentDescription(context.getString(com.lumen.music.R.string.cd_back)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(QueueTags.PAGE).assertDoesNotExist()
        composeRule.onNodeWithTag(NowPlayingTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun given_queueRow_when_swipedLeft_then_removedFromPlayer() {
        val removed = mutableListOf<Int>()
        setPlayer(actions = PlayerActions(onRemove = { removed += it }))
        composeRule.onNodeWithTag(NowPlayingTags.QUEUE).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(QueueTags.row(1)).performTouchInput { swipeLeft(startX = width * 0.6f, endX = 0f, durationMillis = 200) }
        composeRule.waitForIdle()

        assertThat(removed).containsExactly(1)
    }

    @Test
    fun given_moreButton_when_playNextChosen_then_trackQueuedAndToastShown() {
        setPlayer()

        composeRule.onNodeWithTag(NowPlayingTags.MORE).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TrackOptionsTags.SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(TrackOptionsTags.PLAY_NEXT).performClick()
        composeRule.waitForIdle()

        assertThat(trackActions.calls).containsExactly("next:Apricot Receiver")
        composeRule.onNodeWithText(context.getString(com.lumen.music.R.string.track_options_playing_next)).assertIsDisplayed()
    }

    @Test
    fun given_hideSong_when_undoTapped_then_trackRestored() {
        setPlayer()
        composeRule.onNodeWithTag(NowPlayingTags.MORE).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TrackOptionsTags.HIDE).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SNACKBAR_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertThat(trackActions.calls).containsExactly("hide:Apricot Receiver", "unhide:Apricot Receiver").inOrder()
    }

    @Test
    fun given_sleepTimerOption_when_chosen_then_timerStarts() {
        setPlayer()
        composeRule.onNodeWithTag(NowPlayingTags.MORE).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TrackOptionsTags.SLEEP_TIMER).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SleepTimerTags.SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(SleepTimerTags.option(SleepOption.Thirty)).performClick()
        composeRule.waitForIdle()

        assertThat(sleepStarts).containsExactly(SleepOption.Thirty)
    }

    @Test
    fun given_outputChip_when_deviceChosen_then_routeSelected() {
        setPlayer()

        composeRule.onNodeWithTag(NowPlayingTags.OUTPUT).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(OutputTags.SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(OutputTags.device(3)).performClick()
        composeRule.waitForIdle()

        assertThat(selectedOutputs).containsExactly(headphones)
    }

    @Test
    fun given_syncedLyrics_when_lineTapped_then_seeksToLine() {
        val seeks = mutableListOf<Long>()
        val lines = listOf(LyricLine(10_000, "First light"), LyricLine(62_000, "Second wave"), LyricLine(90_000, "Third"))
        val extras = NowPlayingExtras(output = outputs, lyrics = LyricsUiState.Ready(Lyrics(lines, synced = true)))
        setPlayer(actions = PlayerActions(onSeek = { seeks += it }), extras = extras)

        composeRule.onNodeWithTag(NowPlayingTags.LYRICS).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LyricsTags.PAGE).assertIsDisplayed()
        composeRule.onNodeWithTag(LyricsTags.line(2)).performClick()

        assertThat(seeks).containsExactly(90_000L)
    }

    @Test
    fun given_missingLyrics_when_opened_then_emptyStateShown() {
        setPlayer(extras = NowPlayingExtras(output = outputs, lyrics = LyricsUiState.Unavailable))

        composeRule.onNodeWithTag(NowPlayingTags.LYRICS).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LyricsTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun given_lyricsTurnedOff_when_shown_then_noLyricsPeek() {
        setPlayer(extras = NowPlayingExtras(output = outputs, showLyrics = false))

        composeRule.onNodeWithTag(NowPlayingTags.LYRICS).assertDoesNotExist()
    }
}
