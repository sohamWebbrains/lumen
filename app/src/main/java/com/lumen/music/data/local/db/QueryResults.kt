package com.lumen.music.data.local.db

import androidx.room.Embedded

data class PlaylistSummaryRow(
    @Embedded val playlist: PlaylistEntity,
    val trackCount: Int,
    val firstTrackArt: String?,
)

data class TrackPlayStatRow(
    @Embedded val track: TrackEntity,
    val plays: Int,
    val listenedMs: Long,
)

data class ArtistPlayStatRow(
    val artistKey: String,
    val artistName: String,
    val plays: Int,
    val listenedMs: Long,
)

data class GenrePlayStatRow(
    val genre: String,
    val plays: Int,
)

data class RecentContextRow(
    val contextType: String,
    val contextKey: String,
    val lastPlayedAt: Long,
)

data class PlayedTrackRow(
    @Embedded val track: TrackEntity,
    val lastPlayedAt: Long,
)
