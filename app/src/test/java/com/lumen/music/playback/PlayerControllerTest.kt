package com.lumen.music.playback

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
class PlayerControllerTest {
    private val player: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val tracks =
        listOf(
            testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl"),
            testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian", artist = "Maro Venn"),
            testTrack(SourceId.AUDIUS, "c", title = "Silt in Stereo", artist = "Senn Tavi"),
        )
    private val extra = testTrack(SourceId.JAMENDO, "d", title = "Quiet Antenna", artist = "Orris Fern")
    private val context = PlaybackContext(PlaybackContext.TYPE_PLAYLIST, "local:p", "Afterglow Index")

    @After
    fun tearDown() {
        player.release()
    }

    private fun TestScope.controller() = PlayerController({ player }, backgroundScope, PlaybackEvents())

    private fun PlayerController.keys() = state.value.queue.map { it.key.rawId }

    @Test
    fun given_tracks_when_play_then_queueCurrentAndContextAreExposed() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()

            controller.play(tracks, startIndex = 1, context = context)

            val state = controller.state.value
            assertThat(state.connected).isTrue()
            assertThat(controller.keys()).containsExactly("a", "b", "c").inOrder()
            assertThat(state.currentIndex).isEqualTo(1)
            assertThat(state.current).isEqualTo(tracks[1].copy())
            assertThat(state.contextLabel).isEqualTo("Playing from playlist · Afterglow Index")
            assertThat(player.playWhenReady).isTrue()
            assertThat(player.playbackState).isNotEqualTo(Player.STATE_IDLE)
        }

    @Test
    fun given_queue_when_playNextAddMoveRemove_then_orderUpdates() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks, startIndex = 0)

            controller.playNext(extra)
            assertThat(controller.keys()).containsExactly("a", "d", "b", "c").inOrder()

            controller.addToQueue(
                extra.copy(
                    key =
                        com.lumen.music.domain.model.TrackKey
                            .of(SourceId.JAMENDO, "e"),
                ),
            )
            assertThat(controller.keys()).containsExactly("a", "d", "e", "b", "c").inOrder()

            controller.move(2, 1)
            assertThat(controller.keys()).containsExactly("a", "e", "d", "b", "c").inOrder()

            controller.remove(2)
            controller.remove(99)
            assertThat(controller.keys()).containsExactly("a", "e", "b", "c").inOrder()
            assertThat(controller.state.value.currentIndex).isEqualTo(0)
        }

    @Test
    fun given_emptyPlayer_when_playNext_then_startsPlayingThatTrack() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()

            controller.playNext(extra)

            assertThat(controller.keys()).containsExactly("d")
            assertThat(player.playWhenReady).isTrue()
        }

    @Test
    fun given_player_when_togglingShuffleAndRepeat_then_stateCycles() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks)

            controller.toggleShuffle()
            assertThat(controller.state.value.shuffle).isTrue()
            controller.toggleShuffle()
            assertThat(controller.state.value.shuffle).isFalse()

            val modes =
                (1..3).map {
                    controller.cycleRepeat()
                    controller.state.value.repeat
                }
            assertThat(modes).containsExactly(RepeatMode.All, RepeatMode.One, RepeatMode.Off).inOrder()
        }

    @Test
    fun given_queue_when_skipping_then_currentIndexMoves() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks)

            controller.skipNext()
            assertThat(controller.state.value.currentIndex).isEqualTo(1)
            controller.skipToIndex(2)
            assertThat(
                controller.state.value.current
                    ?.title,
            ).isEqualTo("Silt in Stereo")
            assertThat(controller.state.value.hasNext).isFalse()
            controller.cycleRepeat()
            assertThat(controller.state.value.hasNext).isTrue()
        }

    @Test
    fun given_playing_when_pausedAndResumed_then_playWhenReadyFollows() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks)

            controller.pause()
            assertThat(player.playWhenReady).isFalse()
            controller.togglePlayPause()
            assertThat(player.playWhenReady).isTrue()
        }

    @Test
    fun given_queuedTracks_when_refreshing_then_upcomingFlagsUserQueueAheadOfContext() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks, startIndex = 0, context = context)

            controller.addToQueue(extra)

            val upcoming = controller.state.value.upcoming
            assertThat(upcoming.map { it.track.key.rawId }).containsExactly("d", "b", "c").inOrder()
            assertThat(upcoming.map { it.queued }).containsExactly(true, false, false).inOrder()
            assertThat(upcoming.map { it.index }).containsExactly(1, 2, 3).inOrder()
            assertThat(controller.state.value.currentQueued).isFalse()

            controller.skipToIndex(1)
            assertThat(controller.state.value.currentQueued).isTrue()
        }

    @Test
    fun given_hiddenTrack_when_removeTrack_then_dropsEveryOccurrenceAndSkipsCurrent() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks + tracks[1], startIndex = 1)

            controller.removeTrack(tracks[1].key.value)

            assertThat(controller.keys()).containsExactly("a", "c").inOrder()
            assertThat(
                controller.state.value.current
                    ?.key
                    ?.rawId,
            ).isEqualTo("c")
        }

    @Test
    fun given_lastTrack_when_removeTrack_then_pausesInsteadOfSkipping() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(tracks, startIndex = 2)

            controller.removeTrack(tracks[2].key.value)

            assertThat(controller.keys()).containsExactly("a", "b", "c").inOrder()
            assertThat(player.playWhenReady).isFalse()
        }
}
