package com.lumen.music.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class PlaybackErrorRecovery(
    private val player: Player,
    private val invalidate: (TrackKey) -> Unit,
    private val events: PlaybackEvents,
    private val scope: CoroutineScope? = null,
    private val replace: (suspend (TrackKey) -> Boolean)? = null,
) : Player.Listener {
    private val retried = mutableSetOf<String>()
    private val replaced = mutableSetOf<String>()

    override fun onPlayerError(error: PlaybackException) {
        val item = player.currentMediaItem ?: return
        if (isNetworkError(error) && retried.add(item.mediaId)) {
            retry(item.mediaId, player.currentPosition.coerceAtLeast(0))
            return
        }
        val replacer = replace
        val launcher = scope
        if (replacer != null && launcher != null && replaced.add(item.mediaId)) {
            val index = player.currentMediaItemIndex
            launcher.launch {
                val swapped = runCatching { replacer(TrackKey(item.mediaId)) }.getOrDefault(false)
                if (player.currentMediaItemIndex != index || player.currentMediaItem?.mediaId != item.mediaId) return@launch
                if (swapped) retry(item.mediaId, 0) else giveUp(item)
            }
            return
        }
        giveUp(item)
    }

    private fun retry(
        mediaId: String,
        positionMs: Long,
    ) {
        invalidate(TrackKey(mediaId))
        player.seekTo(player.currentMediaItemIndex, positionMs)
        player.prepare()
    }

    private fun giveUp(item: MediaItem) {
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
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
            retried.clear()
            replaced.clear()
        }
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
