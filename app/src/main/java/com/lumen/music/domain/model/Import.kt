package com.lumen.music.domain.model

import com.lumen.music.domain.usecase.MatchTarget

data class ExternalPlaylistSummary(
    val id: String,
    val title: String,
    val trackCount: Int,
    val artworkUrl: String?,
    val url: String,
)

data class ExternalPlaylist(
    val provider: String,
    val title: String,
    val description: String?,
    val artworkUrl: String?,
    val tracks: List<MatchTarget>,
)

enum class ImportState {
    Queued,
    Running,
    Done,
    Failed,
}

data class UnmatchedTrack(
    val title: String,
    val artist: String,
)

data class ImportProgress(
    val id: String,
    val title: String?,
    val state: ImportState,
    val total: Int,
    val processed: Int,
    val matched: Int,
    val playlistId: String?,
    val unmatched: List<UnmatchedTrack>,
    val error: String?,
)
