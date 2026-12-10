package com.lumen.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface PlayerConnector {
    suspend fun connect(): Player
}

class MediaControllerConnector(
    private val context: Context,
) : PlayerConnector {
    override suspend fun connect(): Player {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        return MediaController.Builder(context, token).buildAsync().await()
    }
}

@Suppress("TooManyFunctions")
class PlayerController(
    private val connector: PlayerConnector,
    private val scope: CoroutineScope,
    playbackEvents: PlaybackEvents,
    private val tickMs: Long = DEFAULT_TICK_MS,
) {
    private val mutableState = MutableStateFlow(PlayerUiState())
    private val playing = MutableStateFlow(false)
    private val connectMutex = Mutex()
    private var player: Player? = null

    val state: StateFlow<PlayerUiState> = mutableState.asStateFlow()
    val events: SharedFlow<PlaybackEvent> = playbackEvents.events

    private val listener =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) = refresh(player)
        }

    init {
        scope.launch {
            combine(mutableState.subscriptionCount, playing) { observers, isPlaying -> observers > 0 && isPlaying }
                .distinctUntilChanged()
                .collectLatest { active ->
                    while (active) {
                        player?.let(::refreshPosition)
                        delay(tickMs)
                    }
                }
        }
    }

    suspend fun connect(): Player =
        connectMutex.withLock {
            player ?: connector.connect().also { connected ->
                player = connected
                connected.addListener(listener)
                refresh(connected)
            }
        }

    fun connectInBackground(): Job = command {}

    fun play(
        tracks: List<Track>,
        startIndex: Int = 0,
        context: PlaybackContext? = null,
        shuffle: Boolean? = null,
    ): Job =
        command { player ->
            if (tracks.isEmpty()) return@command
            val items = tracks.map { MediaItemFactory.build(it, context) }
            if (shuffle != null) player.shuffleModeEnabled = shuffle
            player.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
            player.prepare()
            player.play()
        }

    fun restore(
        tracks: List<Track>,
        startIndex: Int,
        positionMs: Long,
        context: PlaybackContext? = null,
    ): Job =
        command { player ->
            if (tracks.isEmpty() || player.mediaItemCount > 0) return@command
            val items = tracks.map { MediaItemFactory.build(it, context) }
            player.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), positionMs.coerceAtLeast(0))
        }

    fun playNext(
        track: Track,
        context: PlaybackContext? = null,
    ): Job =
        command { player ->
            val item = MediaItemFactory.build(track, context, queued = true)
            if (player.mediaItemCount == 0) {
                player.setMediaItem(item)
                player.prepare()
                player.play()
            } else {
                player.addMediaItem(player.currentMediaItemIndex + 1, item)
            }
        }

    fun addToQueue(
        track: Track,
        context: PlaybackContext? = null,
    ): Job =
        command { player ->
            val item = MediaItemFactory.build(track, context, queued = true)
            if (player.mediaItemCount == 0) {
                player.setMediaItem(item)
                player.prepare()
                return@command
            }
            player.addMediaItem(QueueOrder.queuedInsertIndex(player.currentMediaItemIndex, queuedFlags(player)), item)
        }

    fun removeTrack(key: String): Job =
        command { player ->
            val current = player.currentMediaItemIndex
            for (index in player.mediaItemCount - 1 downTo 0) {
                if (index != current && player.getMediaItemAt(index).mediaId == key) player.removeMediaItem(index)
            }
            if (player.currentMediaItem?.mediaId == key) {
                val playing = player.currentMediaItemIndex
                if (player.hasNextMediaItem()) player.seekToNextMediaItem() else player.pause()
                if (player.currentMediaItemIndex != playing) player.removeMediaItem(playing)
            }
        }

    fun move(
        from: Int,
        to: Int,
    ): Job =
        command { player ->
            if (from in 0 until player.mediaItemCount && to in 0 until player.mediaItemCount) player.moveMediaItem(from, to)
        }

    fun remove(index: Int): Job = command { player -> if (index in 0 until player.mediaItemCount) player.removeMediaItem(index) }

    fun seekTo(positionMs: Long): Job = command { it.seekTo(positionMs.coerceAtLeast(0)) }

    fun skipToIndex(index: Int): Job = command { player -> if (index in 0 until player.mediaItemCount) player.seekTo(index, 0L) }

    fun skipNext(): Job = command { it.seekToNext() }

    fun skipPrevious(): Job = command { it.seekToPrevious() }

    fun togglePlayPause(): Job =
        command { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            }
        }

    fun pause(): Job = command { it.pause() }

    fun toggleShuffle(): Job = command { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    fun cycleRepeat(): Job = command { it.repeatMode = toPlayerRepeat(fromPlayerRepeat(it.repeatMode).next()) }

    private fun command(block: (Player) -> Unit): Job =
        scope.launch {
            val connected = connect()
            block(connected)
            refresh(connected)
        }

    private fun queuedFlags(player: Player): List<Boolean> =
        (0 until player.mediaItemCount).map { MediaItemFactory.isQueued(player.getMediaItemAt(it)) }

    private fun upcoming(player: Player): List<QueueEntry> {
        val timeline = player.currentTimeline
        if (timeline.isEmpty || player.mediaItemCount == 0) return emptyList()
        val next = { index: Int ->
            timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled).takeIf { it != C.INDEX_UNSET }
        }
        return generateSequence(next(player.currentMediaItemIndex), next)
            .mapNotNull { index ->
                val item = player.getMediaItemAt(index)
                MediaItemFactory.track(item)?.let { QueueEntry(index, it, MediaItemFactory.isQueued(item)) }
            }.take(MAX_UPCOMING)
            .toList()
    }

    private fun refreshPosition(player: Player) {
        mutableState.value =
            mutableState.value.copy(
                positionMs = player.currentPosition.coerceAtLeast(0),
                bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0),
            )
    }

    private fun refresh(player: Player) {
        val count = player.mediaItemCount
        val currentItem = player.currentMediaItem
        val current = MediaItemFactory.track(currentItem)
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: current?.durationMs ?: 0L
        mutableState.value =
            PlayerUiState(
                connected = true,
                current = current,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0),
                durationMs = duration,
                bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0),
                shuffle = player.shuffleModeEnabled,
                repeat = fromPlayerRepeat(player.repeatMode),
                queue = (0 until count).mapNotNull { MediaItemFactory.track(player.getMediaItemAt(it)) },
                currentIndex = if (count == 0) -1 else player.currentMediaItemIndex,
                context = MediaItemFactory.context(currentItem),
                upcoming = upcoming(player),
                currentQueued = MediaItemFactory.isQueued(currentItem),
            )
        playing.value = player.isPlaying
    }

    companion object {
        const val DEFAULT_TICK_MS = 250L
        const val MAX_UPCOMING = 150

        fun fromPlayerRepeat(mode: Int): RepeatMode =
            when (mode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.All
                Player.REPEAT_MODE_ONE -> RepeatMode.One
                else -> RepeatMode.Off
            }

        fun toPlayerRepeat(mode: RepeatMode): Int =
            when (mode) {
                RepeatMode.Off -> Player.REPEAT_MODE_OFF
                RepeatMode.All -> Player.REPEAT_MODE_ALL
                RepeatMode.One -> Player.REPEAT_MODE_ONE
            }
    }
}
