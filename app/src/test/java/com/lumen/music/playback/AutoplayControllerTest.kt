package com.lumen.music.playback

import android.os.Handler
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class AutoplayControllerTest {
    private val scope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    private val player = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext()).build()
    private val asked = mutableListOf<Pair<Track, List<Track>>>()
    private val suggestions = listOf(testTrack(SourceId.AUDIUS, "next1"), testTrack(SourceId.AUDIUS, "next2"))
    private val controller =
        AutoplayController(
            player,
            { seed, queue ->
                asked += seed to queue
                suggestions
            },
            scope,
        )

    @After
    fun tearDown() {
        scope.cancel()
        player.release()
    }

    private fun settle(millis: Long = AutoplayController.SETTLE_MS + 100) {
        repeat(PLAYER_TURNS) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(PLAYER_TURN_MS)
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
    }

    private fun play(
        count: Int,
        enabled: Boolean = true,
    ) {
        player.addListener(controller)
        controller.enabled = enabled
        player.setMediaItems(List(count) { MediaItemFactory.build(testTrack(SourceId.AUDIUS, "$it")) })
        player.playWhenReady = true
        settle()
    }

    private fun ids() = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }

    @Test
    fun given_lastSongPlaying_when_autoplayOn_then_similarSongsAreAddedOnce() {
        play(1)
        settle()

        assertThat(ids()).containsExactly("audius:0", "audius:next1", "audius:next2").inOrder()
        assertThat(asked).hasSize(1)
        assertThat(
            asked
                .single()
                .first.key.value,
        ).isEqualTo("audius:0")
        assertThat(MediaItemFactory.context(player.getMediaItemAt(1))?.type).isEqualTo(PlaybackContext.TYPE_RADIO)
        assertThat(player.getMediaItemAt(1).localConfiguration).isNotNull()
    }

    @Test
    fun given_moreSongsWaiting_when_playing_then_nothingIsAddedUntilTheLastOne() {
        play(2)
        assertThat(asked).isEmpty()

        player.seekToNextMediaItem()
        settle()

        assertThat(
            asked
                .single()
                .first.key.value,
        ).isEqualTo("audius:1")
        assertThat(asked.single().second.map { it.key.value }).containsExactly("audius:0", "audius:1")
    }

    @Test
    fun given_autoplayOff_when_lastSongPlays_then_queueStays() {
        play(1, enabled = false)
        assertThat(ids()).containsExactly("audius:0")

        controller.enabled = true
        settle()

        assertThat(ids()).hasSize(3)
    }

    @Test
    fun given_repeatOnOrPaused_when_lastSong_then_queueStays() {
        player.repeatMode = Player.REPEAT_MODE_ALL
        play(1)
        assertThat(asked).isEmpty()

        player.playWhenReady = false
        player.repeatMode = Player.REPEAT_MODE_OFF
        settle()

        assertThat(asked).isEmpty()
    }

    @Test
    fun given_searchRunning_when_userPicksAnotherQueue_then_oldResultIsDropped() {
        play(0)
        player.setMediaItems(listOf(MediaItemFactory.build(testTrack(SourceId.AUDIUS, "a"))))
        settle(500)
        player.setMediaItems(List(3) { MediaItemFactory.build(testTrack(SourceId.AUDIUS, "b$it")) })
        settle()

        assertThat(asked).isEmpty()
        assertThat(ids()).hasSize(3)
    }

    private companion object {
        const val PLAYER_TURNS = 10
        const val PLAYER_TURN_MS = 5L
    }
}
