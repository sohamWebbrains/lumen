package com.lumen.music.playback.effects

import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.playback.PlayerFactory
import com.lumen.music.playback.Wav
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class TrackTransitionsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val scope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    private val players = mutableListOf<ExoPlayer>()
    private var output = 1f
    private var slept = 0
    private val volume = PlaybackVolume { output = it }

    @After
    fun tearDown() {
        scope.cancel()
        players.forEach { it.release() }
    }

    private fun songs(
        count: Int,
        channels: Int = 1,
    ): List<MediaItem> =
        List(count) { index ->
            val file = folder.newFile("song$index.wav").apply { writeBytes(Wav.silence(SONG_MS, channels = channels)) }
            MediaItem
                .Builder()
                .setMediaId("song$index")
                .setUri(android.net.Uri.fromFile(file))
                .build()
        }

    private fun player(count: Int = 2): ExoPlayer =
        TestExoPlayerBuilder(context).build().also {
            players += it
            it.setMediaItems(songs(count))
            it.prepare()
            waitUntil(it) { it.playbackState == Player.STATE_READY }
        }

    private fun transitions(player: ExoPlayer) =
        TrackTransitions(player, volume, scope) { slept++ }.also {
            player.addListener(it)
        }

    private fun waitUntil(
        player: ExoPlayer,
        condition: () -> Boolean,
    ) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
        while (!condition()) {
            check(System.nanoTime() < deadline) { "Timed out in state ${player.playbackState}, error ${player.playerError}" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(2)
        }
    }

    private fun idleFor(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun Player.seekAndSettle(position: Long) {
        seekTo(position)
        idleFor(20)
    }

    @Test
    fun given_crossfade_when_nearTheEnd_then_volumeRampsDownOnlyIfSomethingFollows() {
        val player = player()
        transitions(player).update(TransitionSettings(crossfadeSeconds = 4))

        player.seekAndSettle(5_000)
        assertThat(output).isEqualTo(1f)
        player.seekAndSettle(SONG_MS - 1_000L)
        assertThat(output).isWithin(0.02f).of(0.707f)

        player.seekToNextMediaItem()
        player.seekAndSettle(SONG_MS - 1_000L)
        assertThat(output).isEqualTo(1f)
    }

    @Test
    fun given_crossfade_when_trackChangesByItself_then_nextOneFadesInButASkipDoesNot() {
        val player = player(3)
        transitions(player).update(TransitionSettings(crossfadeSeconds = 4))
        val fades = mutableListOf<Float>()
        player.addListener(
            object : Player.Listener {
                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int,
                ) {
                    fades += output
                }
            },
        )
        player.seekTo(SONG_MS - 300L)
        player.play()
        waitUntil(player) { player.currentMediaItemIndex == 1 }
        player.pause()
        player.seekToNextMediaItem()
        idleFor(20)

        assertThat(fades.first()).isLessThan(0.3f)
        assertThat(fades.last()).isEqualTo(1f)
    }

    @Test
    fun given_crossfadeTurnedOff_when_updated_then_volumeReturnsToFull() {
        val player = player()
        val transitions = transitions(player)
        transitions.update(TransitionSettings(crossfadeSeconds = 4))
        player.seekAndSettle(SONG_MS - 500L)
        assertThat(output).isLessThan(1f)

        transitions.update(TransitionSettings())

        assertThat(output).isEqualTo(1f)
    }

    @Test
    fun given_sleepFade_when_crossfadeAlsoRuns_then_bothApply() {
        val player = player()
        transitions(player).update(TransitionSettings(crossfadeSeconds = 4))
        player.seekAndSettle(SONG_MS - 1_000L)

        volume.level = 0.5f

        assertThat(output).isWithin(0.02f).of(0.353f)
        assertThat(volume.level).isEqualTo(0.5f)
    }

    @Test
    fun given_gaplessSetting_when_updated_then_nextTrackPreloadingFollowsIt() {
        val player = player()
        val transitions = transitions(player)

        transitions.update(TransitionSettings(gapless = true))
        assertThat(player.preloadConfiguration.targetPreloadDurationUs).isEqualTo(10_000_000L)
        assertThat(player.pauseAtEndOfMediaItems).isFalse()

        transitions.update(TransitionSettings(gapless = false))
        assertThat(player.preloadConfiguration).isEqualTo(ExoPlayer.PreloadConfiguration.DEFAULT)
        assertThat(player.pauseAtEndOfMediaItems).isTrue()
    }

    @Test
    fun given_gaplessOff_when_trackEnds_then_pausesBrieflyAndCarriesOn() {
        val player = player()
        transitions(player).update(TransitionSettings(gapless = false))
        player.seekTo(SONG_MS - 200L)
        player.play()

        waitUntil(player) { !player.playWhenReady }
        assertThat(player.currentMediaItemIndex).isEqualTo(0)
        idleFor(TrackTransitions.GAP_MS + 50)

        assertThat(player.playWhenReady).isTrue()
        waitUntil(player) { player.currentMediaItemIndex == 1 }
        assertThat(slept).isEqualTo(0)
    }

    @Test
    fun given_gaplessOff_when_sleepTimerEndsWithTheTrack_then_staysPaused() {
        val player = player()
        val transitions = transitions(player)
        transitions.update(TransitionSettings(gapless = false))
        transitions.sleepAtEnd = true
        player.seekTo(SONG_MS - 200L)
        player.play()

        waitUntil(player) { !player.playWhenReady }
        idleFor(TrackTransitions.GAP_MS * 3)

        assertThat(slept).isEqualTo(1)
        assertThat(player.playWhenReady).isFalse()
    }

    @Test
    fun given_gapRunning_when_cancelled_then_doesNotResume() {
        val player = player()
        val transitions = transitions(player)
        transitions.update(TransitionSettings(gapless = false))
        player.seekTo(SONG_MS - 200L)
        player.play()
        waitUntil(player) { !player.playWhenReady }

        transitions.cancelGap()
        idleFor(TrackTransitions.GAP_MS * 3)

        assertThat(player.playWhenReady).isFalse()
    }

    @Test
    fun given_monoEnabled_when_stereoSongPlaysThroughTheRealChain_then_itPlaysWithoutError() {
        val mono = MonoAudioProcessor().apply { enabled = true }
        val player = PlayerFactory(context, DefaultDataSource.Factory(context)).create(mono)
        players += player
        var error: PlaybackException? = null
        player.addListener(
            object : Player.Listener {
                override fun onPlayerError(failure: PlaybackException) {
                    error = failure
                }
            },
        )
        player.setMediaItems(songs(1, channels = 2))
        player.prepare()
        player.play()

        waitUntil(player) {
            idleFor(10)
            mono.isActive || error != null
        }

        assertThat(error).isNull()
        assertThat(mono.isActive).isTrue()
    }

    private companion object {
        const val SONG_MS = 10_000
    }
}
