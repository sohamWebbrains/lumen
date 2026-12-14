package com.lumen.music.feature.player

import com.lumen.music.data.repository.DownloadRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.di.ApplicationScope
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.TrackRadio
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlayerController
import com.lumen.music.playback.SmartReplaceResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface TrackActions {
    fun isLiked(track: Track): Flow<Boolean>

    fun toggleLike(track: Track)

    fun playNext(track: Track)

    fun addToQueue(track: Track)

    fun hide(track: Track)

    fun unhide(track: Track)

    fun startRadio(
        track: Track,
        onResult: (Boolean) -> Unit,
    ) = onResult(false)

    fun hasAlias(track: Track): Flow<Boolean> = flowOf(false)

    fun resetSource(track: Track) = Unit

    fun downloadOf(track: Track): Flow<DownloadSummary> = flowOf(DownloadSummary.None)

    fun download(
        track: Track,
        onStarted: (Boolean) -> Unit,
    ) = Unit

    fun removeDownload(track: Track) = Unit

    companion object {
        val Inert: TrackActions =
            object : TrackActions {
                override fun isLiked(track: Track): Flow<Boolean> = flowOf(false)

                override fun toggleLike(track: Track) = Unit

                override fun playNext(track: Track) = Unit

                override fun addToQueue(track: Track) = Unit

                override fun hide(track: Track) = Unit

                override fun unhide(track: Track) = Unit
            }
    }
}

class TrackActionsHandler
    @Inject
    constructor(
        private val library: LibraryRepository,
        private val player: PlayerController,
        @ApplicationScope private val scope: CoroutineScope,
        private val trackRadio: TrackRadio,
        private val smartReplace: SmartReplaceResolver,
        private val downloads: DownloadRepository,
    ) : TrackActions {
        override fun downloadOf(track: Track): Flow<DownloadSummary> = downloads.songSummary(track.key)

        override fun download(
            track: Track,
            onStarted: (Boolean) -> Unit,
        ) {
            scope.launch {
                downloads.downloadTrack(track)
                withContext(Dispatchers.Main) { onStarted(downloads.waitingForNetwork) }
            }
        }

        override fun removeDownload(track: Track) {
            scope.launch { downloads.removeTrack(track.key) }
        }

        override fun startRadio(
            track: Track,
            onResult: (Boolean) -> Unit,
        ) {
            scope.launch {
                val radio = trackRadio.from(track)
                withContext(Dispatchers.Main) {
                    if (radio.isNotEmpty()) {
                        player.play(listOf(track) + radio, 0, PlaybackContext(PlaybackContext.TYPE_RADIO, track.key.value, track.title))
                    }
                    onResult(radio.isNotEmpty())
                }
            }
        }

        override fun hasAlias(track: Track): Flow<Boolean> = smartReplace.observeAlias(track.key).map { it != null }

        override fun resetSource(track: Track) {
            scope.launch { smartReplace.reset(track.key) }
        }

        override fun isLiked(track: Track): Flow<Boolean> = library.isLiked(track.key)

        override fun toggleLike(track: Track) {
            scope.launch { library.toggleLike(track) }
        }

        override fun playNext(track: Track) {
            player.playNext(track)
        }

        override fun addToQueue(track: Track) {
            player.addToQueue(track)
        }

        override fun hide(track: Track) {
            scope.launch { library.hideTrack(track.key) }
            player.removeTrack(track.key.value)
        }

        override fun unhide(track: Track) {
            scope.launch { library.unhideTrack(track.key) }
        }
    }
