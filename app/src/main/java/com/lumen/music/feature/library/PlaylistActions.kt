package com.lumen.music.feature.library

import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

interface PlaylistActions {
    val playlists: Flow<List<LocalPlaylistSummary>>

    fun playlistsContaining(track: Track): Flow<Set<String>>

    suspend fun addToPlaylists(
        track: Track,
        ids: Set<String>,
    ): Int

    suspend fun create(
        name: String,
        tracks: List<Track>,
    ): String

    companion object {
        val Inert: PlaylistActions =
            object : PlaylistActions {
                override val playlists: Flow<List<LocalPlaylistSummary>> = flowOf(emptyList())

                override fun playlistsContaining(track: Track): Flow<Set<String>> = flowOf(emptySet())

                override suspend fun addToPlaylists(
                    track: Track,
                    ids: Set<String>,
                ): Int = 0

                override suspend fun create(
                    name: String,
                    tracks: List<Track>,
                ): String = ""
            }
    }
}

class PlaylistActionsHandler
    @Inject
    constructor(
        private val library: LibraryRepository,
    ) : PlaylistActions {
        override val playlists: Flow<List<LocalPlaylistSummary>> = library.playlists

        override fun playlistsContaining(track: Track): Flow<Set<String>> = library.playlistsContaining(track.key)

        override suspend fun addToPlaylists(
            track: Track,
            ids: Set<String>,
        ): Int = ids.count { id -> library.addToPlaylist(id, listOf(track)) > 0 }

        override suspend fun create(
            name: String,
            tracks: List<Track>,
        ): String = library.createPlaylist(name, tracks = tracks)
    }
