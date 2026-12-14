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

data class LibraryItemRow(
    val kind: String,
    val itemKey: String,
    val title: String,
    val creator: String?,
    val artwork: String?,
    val trackCount: Int?,
    val pinned: Boolean,
    val local: Boolean,
    val addedAt: Long,
    val lastPlayedAt: Long?,
)

data class HistoryRow(
    @Embedded val track: TrackEntity,
    val playedAt: Long,
    val contextType: String?,
    val contextKey: String?,
)

data class StatPlayRow(
    val trackKey: String,
    val title: String,
    val artistKey: String,
    val artistName: String,
    val genre: String?,
    val startedAt: Long,
    val listenedMs: Long,
)
