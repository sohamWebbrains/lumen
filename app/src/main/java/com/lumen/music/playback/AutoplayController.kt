package com.lumen.music.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.SimilarMusic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AutoplayController(
    private val player: Player,
    private val similar: SimilarMusic,
    private val scope: CoroutineScope,
) : Player.Listener {
    private var job: Job? = null
    private var pendingFor: String? = null

    var enabled: Boolean = false
        set(value) {
            field = value
            if (value) consider() else cancel()
        }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (events.containsAny(*Triggers)) consider()
    }

    private fun consider() {
        val seed = MediaItemFactory.track(player.currentMediaItem)
        val needed = enabled && seed != null && player.playWhenReady && isLast()
        if (!needed) {
            cancel()
            return
        }
        if (pendingFor == seed.key.value) return
        cancel()
        pendingFor = seed.key.value
        job =
            scope.launch {
                delay(SETTLE_MS)
                append(seed, similar.after(seed, queue()))
            }
    }

    private fun append(
        seed: Track,
        tracks: List<Track>,
    ) {
        if (tracks.isEmpty() || player.currentMediaItem?.mediaId != seed.key.value || !isLast()) return
        val context = PlaybackContext(PlaybackContext.TYPE_RADIO, seed.key.value, seed.title)
        val ended = player.playbackState == Player.STATE_ENDED
        player.addMediaItems(tracks.map { MediaItemFactory.withPlaybackUri(MediaItemFactory.build(it, context)) })
        if (ended) player.seekToNextMediaItem()
    }

    private fun queue(): List<Track> =
        (0 until player.mediaItemCount).mapNotNull { index: Int ->
            val item: MediaItem = player.getMediaItemAt(index)
            MediaItemFactory.track(item)
        }

    private fun isLast(): Boolean = player.mediaItemCount > 0 && !player.hasNextMediaItem() && player.repeatMode == Player.REPEAT_MODE_OFF

    private fun cancel() {
        job?.cancel()
        job = null
        pendingFor = null
    }

    companion object {
        const val SETTLE_MS = 1_500L
        private val Triggers =
            intArrayOf(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
            )
    }
}
