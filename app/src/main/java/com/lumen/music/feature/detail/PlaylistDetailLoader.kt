package com.lumen.music.feature.detail

import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.usecase.BuildMixesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PlaylistDetailLoader
    @Inject
    constructor(
        private val catalog: CatalogRepository,
        private val library: LibraryRepository,
        private val mixes: BuildMixesUseCase,
    ) {
        fun load(key: String): Flow<DetailLoad<PlaylistDetail>> =
            when (originOf(key)) {
                PlaylistOrigin.Local -> local(key)
                PlaylistOrigin.Mix -> mix(key)
                PlaylistOrigin.Remote -> remote(key)
            }

        private fun local(key: String): Flow<DetailLoad<PlaylistDetail>> =
            library.playlist(ContentKey.rawIdOf(key)).map { playlist ->
                playlist?.let { DetailLoad.Ready(it.toDetail(PlaylistOrigin.Local)) } ?: DetailLoad.NotFound
            }

        private fun mix(key: String): Flow<DetailLoad<PlaylistDetail>> =
            flow {
                val id = Mix.idFromPlaylistKey(key)
                val load =
                    catching { mixes().firstOrNull { it.id == id } }.fold(
                        onSuccess = { mix -> mix?.let { DetailLoad.Ready(it.toDetail()) } ?: DetailLoad.NotFound },
                        onFailure = ::failureOf,
                    )
                emit(load)
            }

        private fun remote(key: String): Flow<DetailLoad<PlaylistDetail>> =
            flow {
                val load =
                    catching { catalog.playlist(key) }.fold(
                        onSuccess = { playlist ->
                            playlist?.let { DetailLoad.Ready(it.toDetail(PlaylistOrigin.Remote)) }
                                ?: DetailLoad.NotFound
                        },
                        onFailure = ::failureOf,
                    )
                emit(load)
                load.content?.let { catalog.remember(it.tracks) }
            }

        companion object {
            fun originOf(key: String): PlaylistOrigin =
                when {
                    Mix.idFromPlaylistKey(key) != null -> PlaylistOrigin.Mix
                    ContentKey.sourceOf(key) == SourceId.LOCAL -> PlaylistOrigin.Local
                    else -> PlaylistOrigin.Remote
                }
        }
    }

private fun Playlist.toDetail(origin: PlaylistOrigin) =
    PlaylistDetail(
        key = key,
        origin = origin,
        title = title,
        owner = owner,
        ownerAvatar = ownerAvatar.thumbnail,
        artwork = artwork.best,
        source = source,
        tracks = tracks,
        trackCount = maxOf(trackCount, tracks.size),
        shareUrl = shareUrl,
    )

private fun Mix.toDetail() =
    PlaylistDetail(
        key = playlistKey,
        origin = PlaylistOrigin.Mix,
        title = englishTitle,
        owner = null,
        ownerAvatar = null,
        artwork = null,
        source = SourceId.LOCAL,
        tracks = tracks,
        trackCount = tracks.size,
        mix = this,
    )
