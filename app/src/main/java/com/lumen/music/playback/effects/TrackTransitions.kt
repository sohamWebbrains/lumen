package com.lumen.music.playback.effects

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.lumen.music.domain.audio.Fade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TransitionSettings(
    val crossfadeSeconds: Int = 0,
    val gapless: Boolean = true,
) {
    val fades: Boolean get() = crossfadeSeconds > 0
    val gaps: Boolean get() = !gapless && !fades
}

@OptIn(UnstableApi::class)
class TrackTransitions(
    private val player: ExoPlayer,
    private val volume: PlaybackVolume,
    private val scope: CoroutineScope,
    private val onSleepAtEnd: () -> Unit,
) : Player.Listener {
    private var settings = TransitionSettings()
    private var fadingIn = false
    private var fadeJob: Job? = null
    private var gapJob: Job? = null

    var sleepAtEnd: Boolean = false
        set(value) {
            field = value
            updatePauses()
        }

    fun update(next: TransitionSettings) {
        settings = next
        player.preloadConfiguration = if (next.gapless || next.fades) EagerPreload else ExoPlayer.PreloadConfiguration.DEFAULT
        updatePauses()
        updateFade()
    }

    fun cancelGap() {
        gapJob?.cancel()
        gapJob = null
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) = updateFade()

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        fadingIn = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        applyFade()
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason != Player.DISCONTINUITY_REASON_SEEK) return
        fadingIn = false
        cancelGap()
        applyFade()
    }

    override fun onPlayWhenReadyChanged(
        playWhenReady: Boolean,
        reason: Int,
    ) {
        if (playWhenReady) cancelGap()
        if (reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) return
        if (sleepAtEnd) onSleepAtEnd() else resumeAfterGap()
    }

    private fun resumeAfterGap() {
        cancelGap()
        if (!hasFollowing()) return
        gapJob =
            scope.launch {
                delay(GAP_MS)
                player.play()
            }
    }

    private fun updatePauses() {
        player.pauseAtEndOfMediaItems = sleepAtEnd || settings.gaps
    }

    private fun updateFade() {
        fadeJob?.cancel()
        fadeJob = null
        applyFade()
        if (!settings.fades || !player.isPlaying) return
        fadeJob =
            scope.launch {
                while (isActive) {
                    applyFade()
                    delay(FADE_TICK_MS)
                }
            }
    }

    private fun applyFade() {
        val known = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
        val duration = known ?: Long.MAX_VALUE
        volume.fade =
            if (settings.fades) {
                Fade.gain(
                    positionMs = player.currentPosition,
                    durationMs = duration,
                    sideMs = Fade.sideMillis(settings.crossfadeSeconds, duration),
                    fadeIn = fadingIn,
                    fadeOut = known != null && hasFollowing(),
                )
            } else {
                1f
            }
    }

    private fun hasFollowing(): Boolean = player.hasNextMediaItem() || player.repeatMode == Player.REPEAT_MODE_ONE

    companion object {
        const val GAP_MS = 700L
        const val FADE_TICK_MS = 50L
        private const val PRELOAD_US = 10_000_000L
        val EagerPreload = ExoPlayer.PreloadConfiguration(PRELOAD_US)
    }
}
