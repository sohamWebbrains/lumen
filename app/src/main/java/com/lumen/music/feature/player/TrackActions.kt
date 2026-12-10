package com.lumen.music.feature.player

import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.di.ApplicationScope
import com.lumen.music.domain.model.Track
import com.lumen.music.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject

interface TrackActions {
    fun isLiked(track: Track): Flow<Boolean>

    fun toggleLike(track: Track)

    fun playNext(track: Track)

    fun addToQueue(track: Track)

    fun hide(track: Track)

    fun unhide(track: Track)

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
    ) : TrackActions {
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
