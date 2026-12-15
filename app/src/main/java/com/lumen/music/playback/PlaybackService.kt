package com.lumen.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.lumen.music.MainActivity
import com.lumen.music.data.account.lastfm.ScrobbleTracker
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.network.ConnectivityObserver
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.di.ApplicationScope
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.domain.usecase.SimilarMusic
import com.lumen.music.playback.effects.AudioEffectsController
import com.lumen.music.playback.effects.DeviceEffectRacks
import com.lumen.music.playback.effects.MonoAudioProcessor
import com.lumen.music.playback.effects.PlaybackVolume
import com.lumen.music.playback.effects.TrackTransitions
import com.lumen.music.playback.effects.TransitionSettings
import com.lumen.music.playback.effects.isNormalizeSupported
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaLibraryService() {
    @Inject lateinit var playerFactory: PlayerFactory

    @Inject lateinit var browseTree: LibraryBrowseTree

    @Inject lateinit var library: LibraryRepository

    @Inject lateinit var history: HistoryRepository

    @Inject lateinit var catalog: CatalogRepository

    @Inject lateinit var queueStore: LastQueueStore

    @Inject lateinit var events: PlaybackEvents

    @Inject lateinit var resolver: CatalogStreamResolver

    @Inject lateinit var smartReplace: SmartReplaceResolver

    @Inject lateinit var scrobbler: ScrobbleTracker

    @Inject lateinit var clock: Clock

    @Inject lateinit var sleepTimer: SleepTimer

    @Inject lateinit var audioOutputs: AudioOutputs

    @Inject lateinit var preferences: UserPreferencesRepository

    @Inject lateinit var similarMusic: SimilarMusic

    @Inject lateinit var connectivity: ConnectivityObserver

    @Inject lateinit var downloads: DownloadCache

    @Inject @ApplicationScope
    lateinit var appScope: CoroutineScope

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val currentKey = MutableStateFlow<String?>(null)
    private val checkpoint = QueueCheckpoint(scope) { saveQueue() }
    private var session: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer
    private lateinit var tracker: PlaybackHistoryTracker
    private var liked = false
    private lateinit var sleepTarget: SleepTarget
    private lateinit var routeTarget: AudioRouteTarget
    private lateinit var volume: PlaybackVolume
    private lateinit var transitions: TrackTransitions
    private lateinit var autoplay: AutoplayController
    private val mono = MonoAudioProcessor()
    private val effects = AudioEffectsController(DeviceEffectRacks)

    override fun onCreate() {
        super.onCreate()
        tracker = PlaybackHistoryTracker(clock)
        player = playerFactory.create(mono)
        player.addListener(
            PlaybackErrorRecovery(
                player = player,
                invalidate = { resolver.invalidate(it) },
                events = events,
                scope = scope,
                replace = { key -> smartReplace.replace(key) != null },
                offlineQueue = OfflineQueue(connectivity.isOnline, downloads::isComplete),
            ),
        )
        player.addListener(sessionListener)
        volume = PlaybackVolume { player.volume = it }
        transitions = TrackTransitions(player, volume, scope, onSleepAtEnd = sleepTimer::onTrackEnded)
        autoplay = AutoplayController(player, similarMusic, scope)
        player.addListener(transitions)
        player.addListener(autoplay)
        session =
            MediaLibrarySession
                .Builder(this, player, LibraryCallback())
                .setSessionActivity(sessionActivity())
                .setMediaButtonPreferences(SessionButtons.buttons(liked = false, shuffle = false))
                .build()
        setMediaNotificationProvider(LumenNotificationProvider(this))
        observeLikeState()
        observePlaybackSettings()
        sleepTarget = ServiceSleepTarget(player, volume, transitions)
        routeTarget = AudioRouteTarget { device -> player.setPreferredAudioDevice(device) }
        sleepTimer.attach(sleepTarget)
        audioOutputs.attach(routeTarget)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!isPlaybackOngoing) pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        sleepTimer.detach(sleepTarget)
        audioOutputs.detach(routeTarget)
        saveQueue()
        recordFinished(tracker.finish())
        scrobbler.onPlayingChanged(false)
        appScope.launch { scrobbler.finish() }
        session?.release()
        session = null
        effects.release()
        player.release()
        scope.cancel()
        super.onDestroy()
    }

    private val sessionListener =
        object : Player.Listener {
            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    tracker.onReachedEnd()
                }
                recordFinished(
                    tracker.onItemStarted(MediaItemFactory.track(mediaItem), MediaItemFactory.context(mediaItem), player.isPlaying),
                )
                currentKey.value = mediaItem?.mediaId
                saveQueue()
                val next = MediaItemFactory.track(mediaItem)
                val playing = player.isPlaying || player.playWhenReady
                scope.launch { scrobbler.onTrackChanged(next, playing) }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                scrobbler.onPlayingChanged(isPlaying)
                if (!isPlaying) scope.launch { scrobbler.checkpoint() }
                tracker.onPlayingChanged(isPlaying)
                checkpoint.onPlayingChanged(isPlaying)
                if (!isPlaying) saveQueue()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    scope.launch { scrobbler.finish() }
                    tracker.onReachedEnd()
                    recordFinished(tracker.finish())
                }
            }

            override fun onTimelineChanged(
                timeline: androidx.media3.common.Timeline,
                reason: Int,
            ) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) rememberQueue()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = updateButtons()

            override fun onAudioSessionIdChanged(audioSessionId: Int) = effects.onSession(audioSessionId)
        }

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLikeState() {
        scope.launch {
            currentKey
                .flatMapLatest { key -> if (key == null) flowOf(false) else library.isLiked(TrackKey(key)) }
                .collectLatest { isLiked ->
                    liked = isLiked
                    updateButtons()
                }
        }
    }

    private fun observePlaybackSettings() {
        effects.onSession(player.audioSessionId)
        observeSetting({ it.audioEffects(isNormalizeSupported()) }, effects::onSettings)
        observeSetting({ TransitionSettings(if (it.crossfadeEnabled) it.crossfadeSeconds else 0, it.gapless) }, transitions::update)
        observeSetting({ it.monoAudio }) { mono.enabled = it }
        observeSetting({ it.autoplaySimilar }) { autoplay.enabled = it }
    }

    private fun <T> observeSetting(
        select: (UserPreferences) -> T,
        apply: (T) -> Unit,
    ) {
        scope.launch {
            preferences.preferences
                .map(select)
                .distinctUntilChanged()
                .collect { apply(it) }
        }
    }

    private fun updateButtons() {
        session?.setMediaButtonPreferences(SessionButtons.buttons(liked, player.shuffleModeEnabled))
    }

    private fun recordFinished(record: PlayRecord?) {
        if (record == null) return
        appScope.launch {
            history.recordPlay(record.track, record.startedAt, record.listenedMs, record.completed, record.context?.toPlayContext())
        }
    }

    private fun queueItems(): List<MediaItem> = (0 until player.mediaItemCount).map { player.getMediaItemAt(it) }

    private fun rememberQueue() {
        val tracks = queueItems().mapNotNull { MediaItemFactory.track(it) }.filter { it.title.isNotBlank() }
        if (tracks.isNotEmpty()) appScope.launch { catalog.remember(tracks) }
    }

    private fun saveQueue() {
        val items = queueItems()
        if (items.isEmpty()) return
        val context = MediaItemFactory.context(player.currentMediaItem)
        queueStore.save(
            SavedQueue(
                trackKeys = items.map { it.mediaId },
                index = player.currentMediaItemIndex,
                positionMs = player.currentPosition.coerceAtLeast(0),
                contextType = context?.type,
                contextKey = context?.key,
                contextTitle = context?.title,
            ),
        )
    }

    private fun toggleLike(): Job? {
        val track = MediaItemFactory.track(player.currentMediaItem) ?: return null
        return appScope.launch { library.toggleLike(track) }
    }

    private fun sessionActivity(): PendingIntent =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private inner class LibraryCallback : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult
                .AcceptedResultBuilder(session, controller)
                .setAvailableSessionCommands(
                    SessionButtons.sessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS),
                ).setMediaButtonPreferences(SessionButtons.buttons(liked, player.shuffleModeEnabled))
                .build()

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                SessionButtons.ACTION_TOGGLE_LIKE -> toggleLike()
                SessionButtons.ACTION_TOGGLE_SHUFFLE -> player.shuffleModeEnabled = !player.shuffleModeEnabled
                else -> return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> =
            scope.future {
                mediaItems
                    .map { item -> if (item.localConfiguration == null) browseTree.item(item.mediaId) ?: item else item }
                    .map(MediaItemFactory::withPlaybackUri)
                    .toMutableList()
            }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> = Futures.immediateFuture(LibraryResult.ofItem(browseTree.root, params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
            scope.future {
                val children = browseTree.children(parentId, page, pageSize)
                if (children == null) {
                    LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                } else {
                    LibraryResult.ofItemList(children, params)
                }
            }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            scope.future {
                browseTree.item(mediaId)?.let { LibraryResult.ofItem(it, null) } ?: LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
            scope.future {
                val saved = queueStore.load()
                val restored = saved?.resolve(browseTree.tracks(saved.trackKeys))
                val items = restored?.tracks.orEmpty().map { MediaItemFactory.build(it, restored?.context) }
                MediaSession.MediaItemsWithStartPosition(items, restored?.index ?: 0, restored?.positionMs ?: 0L)
            }
    }
}

private class ServiceSleepTarget(
    private val player: Player,
    private val output: PlaybackVolume,
    private val transitions: TrackTransitions,
) : SleepTarget {
    override var volume: Float by output::level

    override fun pause() {
        transitions.cancelGap()
        player.pause()
    }

    override fun pauseAtEndOfTrack(enabled: Boolean) {
        transitions.sleepAtEnd = enabled
    }
}
