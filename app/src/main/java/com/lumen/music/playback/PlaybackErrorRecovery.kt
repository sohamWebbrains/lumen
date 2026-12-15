package com.lumen.music.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.lumen.music.domain.model.TrackKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OfflineQueue(
    val online: StateFlow<Boolean>,
    val isDownloaded: (String) -> Boolean,
)

class PlaybackErrorRecovery(
    private val player: Player,
    private val invalidate: (TrackKey) -> Unit,
    private val events: PlaybackEvents,
    private val scope: CoroutineScope? = null,
    private val replace: (suspend (TrackKey) -> Boolean)? = null,
    private val offlineQueue: OfflineQueue? = null,
) : Player.Listener {
    private val retried = mutableSetOf<String>()
    private val replaced = mutableSetOf<String>()
    private var reconnect: Job? = null

    override fun onPlayerError(error: PlaybackException) {
        val item = player.currentMediaItem ?: return
        if (isNetworkError(error) && (keepPlaceWhileOffline(item) || retryOnce(item))) return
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

    private fun retryOnce(item: MediaItem): Boolean {
        val first = retried.add(item.mediaId)
        if (first) retry(item.mediaId, player.currentPosition.coerceAtLeast(0))
        return first
    }

    private fun keepPlaceWhileOffline(item: MediaItem): Boolean {
        val queue = offlineQueue?.takeIf { !it.online.value }
        val launcher = scope
        if (queue == null || launcher == null) return false
        val downloaded = nextDownloaded(queue)
        if (downloaded != null) {
            events.emit(PlaybackEvent.TrackFailed(titleOf(item), skipped = true))
            player.seekTo(downloaded, 0L)
            player.prepare()
            return true
        }
        reconnect?.cancel()
        reconnect =
            launcher.launch {
                queue.online.first { it }
                if (player.currentMediaItem?.mediaId != item.mediaId || player.playbackState != Player.STATE_IDLE) return@launch
                retried.remove(item.mediaId)
                retry(item.mediaId, player.currentPosition.coerceAtLeast(0))
            }
        return true
    }

    private fun nextDownloaded(queue: OfflineQueue): Int? {
        val timeline = player.currentTimeline
        val following = { index: Int ->
            timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled).takeIf { it != C.INDEX_UNSET }
        }
        return generateSequence(following(player.currentMediaItemIndex), following)
            .firstOrNull { queue.isDownloaded(player.getMediaItemAt(it).mediaId) }
    }

    private fun titleOf(item: MediaItem): String =
        item.mediaMetadata.title
            ?.toString()
            .orEmpty()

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
            PlaybackEvent.TrackFailed(titleOf(item), skipped = hasNext),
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
        reconnect?.cancel()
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
