package com.lumen.music.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.lumen.music.domain.model.TrackKey

class PlaybackErrorRecovery(
    private val player: Player,
    private val invalidate: (TrackKey) -> Unit,
    private val events: PlaybackEvents,
) : Player.Listener {
    private val retried = mutableSetOf<String>()

    override fun onPlayerError(error: PlaybackException) {
        val item = player.currentMediaItem ?: return
        if (isNetworkError(error) && retried.add(item.mediaId)) {
            invalidate(TrackKey(item.mediaId))
            player.seekTo(player.currentMediaItemIndex, player.currentPosition.coerceAtLeast(0))
            player.prepare()
            return
        }
        val hasNext = player.hasNextMediaItem()
        events.emit(
            PlaybackEvent.TrackFailed(
                item.mediaMetadata.title
                    ?.toString()
                    .orEmpty(),
                skipped = hasNext,
            ),
        )
        if (hasNext) {
            player.seekToNextMediaItem()
            player.prepare()
        }
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) retried.clear()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) player.currentMediaItem?.let { retried.remove(it.mediaId) }
    }

    companion object {
        private const val IO_ERROR_MIN = 2000
        private const val IO_ERROR_MAX = 2999

        fun isNetworkError(error: PlaybackException): Boolean = error.errorCode in IO_ERROR_MIN..IO_ERROR_MAX
    }
}
