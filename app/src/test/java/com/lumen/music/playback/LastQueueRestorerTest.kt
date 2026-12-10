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
class LastQueueRestorerTest {
    private val player: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val tracks =
        listOf(
            testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver"),
            testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian"),
            testTrack(SourceId.AUDIUS, "c", title = "Silt in Stereo"),
        )

    @After
    fun tearDown() {
        player.release()
    }

    private class MemoryStore(
        var saved: SavedQueue?,
    ) : LastQueueStore {
        override fun save(queue: SavedQueue) {
            saved = queue
        }

        override fun load(): SavedQueue? = saved
    }

    private fun TestScope.restorer(
        saved: SavedQueue?,
        controller: PlayerController,
    ) = LastQueueRestorer(MemoryStore(saved), controller, UnconfinedTestDispatcher(testScheduler)) { keys ->
        keys.mapNotNull { key -> tracks.firstOrNull { it.key.value == key } }
    }

    private fun TestScope.controller() = PlayerController({ player }, backgroundScope, PlaybackEvents())

    @Test
    fun given_savedQueue_when_restored_then_queueIsLoadedPausedAtSavedPosition() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            val saved =
                SavedQueue(
                    trackKeys = tracks.map { it.key.value },
                    index = 1,
                    positionMs = 42_000,
                    contextType = PlaybackContext.TYPE_PLAYLIST,
                    contextKey = "local:p",
                    contextTitle = "Afterglow Index",
                )

            val restored = restorer(saved, controller).restore()

            assertThat(restored).isTrue()
            val state = controller.state.value
            assertThat(state.queue.map { it.key.rawId }).containsExactly("a", "b", "c").inOrder()
            assertThat(state.currentIndex).isEqualTo(1)
            assertThat(state.current?.title).isEqualTo("Glass Meridian")
            assertThat(state.contextLabel).isEqualTo("Playing from playlist · Afterglow Index")
            assertThat(player.currentPosition).isEqualTo(42_000)
            assertThat(player.playWhenReady).isFalse()
            assertThat(player.playbackState).isEqualTo(Player.STATE_IDLE)
        }

    @Test
    fun given_nothingSaved_when_restored_then_playerUntouched() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()

            val restored = restorer(null, controller).restore()

            assertThat(restored).isFalse()
            assertThat(player.mediaItemCount).isEqualTo(0)
        }

    @Test
    fun given_playerAlreadyHasQueue_when_restored_then_existingQueueWins() =
        runTest(UnconfinedTestDispatcher()) {
            val controller = controller()
            controller.play(listOf(tracks[2]))
            val saved = SavedQueue(trackKeys = tracks.map { it.key.value }, index = 0, positionMs = 0)

            restorer(saved, controller).restore()

            assertThat(
                controller.state.value.queue
                    .map { it.key.rawId },
            ).containsExactly("c")
        }

    @Test
    fun given_savedCurrentTrackMissing_when_resolved_then_startsAtFirstAvailableFromZero() {
        val saved = SavedQueue(trackKeys = listOf("audius:gone", tracks[0].key.value), index = 0, positionMs = 90_000)

        val restored = saved.resolve(listOf(tracks[0]))

        assertThat(restored?.index).isEqualTo(0)
        assertThat(restored?.positionMs).isEqualTo(0)
        assertThat(saved.resolve(emptyList())).isNull()
    }
}
