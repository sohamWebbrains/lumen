package com.lumen.music.feature.detail

import com.lumen.music.data.network.OfflineException
import com.lumen.music.domain.model.Album
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track

sealed interface DetailLoad<out T> {
    data object Loading : DetailLoad<Nothing>

    data class Ready<T>(
        val content: T,
    ) : DetailLoad<T>

    data class Failed(
        val offline: Boolean,
    ) : DetailLoad<Nothing>

    data object NotFound : DetailLoad<Nothing>
}

val <T> DetailLoad<T>.content: T? get() = (this as? DetailLoad.Ready<T>)?.content

fun failureOf(error: Throwable): DetailLoad.Failed = DetailLoad.Failed(offline = error is OfflineException)

enum class PlaylistOrigin {
    Remote,
    Local,
    Mix,
}

data class PlaylistDetail(
    val key: String,
    val origin: PlaylistOrigin,
    val title: String,
    val owner: String?,
    val ownerAvatar: String?,
    val artwork: String?,
    val source: SourceId,
    val tracks: List<Track>,
    val trackCount: Int,
    val shareUrl: String? = null,
    val mix: Mix? = null,
    val knownDurationMs: Long? = null,
) {
    val durationMs: Long?
        get() = knownDurationMs ?: if (tracks.size >= trackCount && tracks.isNotEmpty()) tracks.sumOf { it.durationMs } else null

    val canSave: Boolean get() = origin == PlaylistOrigin.Remote
}

data class PlaylistDetailUiState(
    val load: DetailLoad<PlaylistDetail> = DetailLoad.Loading,
    val saved: Boolean = false,
    val download: DownloadSummary = DownloadSummary.None,
)

data class AlbumDetail(
    val album: Album,
    val artistAvatar: String?,
    val moreByArtist: List<Album>,
) {
    val durationMs: Long get() = album.tracks.sumOf { it.durationMs }
}

data class AlbumDetailUiState(
    val load: DetailLoad<AlbumDetail> = DetailLoad.Loading,
    val saved: Boolean = false,
    val download: DownloadSummary = DownloadSummary.None,
)

enum class DiscographyTab {
    Albums,
    Singles,
}

data class ArtistDetail(
    val artist: Artist,
    val popular: List<Track>,
    val albums: List<Album>,
    val singles: List<Track>,
    val related: List<Artist>,
)

data class ArtistUiState(
    val load: DetailLoad<ArtistDetail> = DetailLoad.Loading,
    val following: Boolean = false,
    val discography: DiscographyTab = DiscographyTab.Albums,
)
