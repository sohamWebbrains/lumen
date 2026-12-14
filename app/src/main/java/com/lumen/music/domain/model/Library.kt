package com.lumen.music.domain.model

data class LocalPlaylistSummary(
    val id: String,
    val title: String,
    val description: String?,
    val coverUri: String?,
    val artwork: Artwork,
    val trackCount: Int,
    val pinned: Boolean,
    val updatedAt: Long,
)

data class FollowedArtist(
    val key: String,
    val name: String,
    val avatarUrl: String?,
    val followedAt: Long,
)

data class PlayedTrack(
    val track: Track,
    val lastPlayedAt: Long,
)

data class RecentContext(
    val type: String,
    val key: String,
    val lastPlayedAt: Long,
)

data class TrackPlayStat(
    val track: Track,
    val plays: Int,
    val listenedMs: Long,
)

data class ArtistPlayStat(
    val artistKey: String,
    val artistName: String,
    val plays: Int,
    val listenedMs: Long,
)

data class GenrePlayStat(
    val genre: String,
    val plays: Int,
)

data class CatalogResult<T>(
    val items: List<T>,
    val failedSources: Set<SourceId> = emptySet(),
    val offline: Boolean = false,
    val failures: Map<SourceId, SourceFailure> = emptyMap(),
) {
    val isComplete: Boolean get() = failedSources.isEmpty() && !offline

    val allFailed: Boolean get() = items.isEmpty() && (offline || failedSources.isNotEmpty())

    companion object {
        fun <T> offline(): CatalogResult<T> = CatalogResult(emptyList(), offline = true)
    }
}

enum class LibraryItemKind {
    Playlist,
    Album,
    Artist,
}

enum class LibraryFilter(
    val kind: LibraryItemKind,
) {
    Playlists(LibraryItemKind.Playlist),
    Artists(LibraryItemKind.Artist),
    Albums(LibraryItemKind.Album),
}

enum class LibrarySort(
    val sqlKey: String,
) {
    Recents("recents"),
    RecentlyAdded("added"),
    Alphabetical("alpha"),
    Creator("creator"),
}

data class LibraryItem(
    val kind: LibraryItemKind,
    val key: String,
    val title: String,
    val creator: String?,
    val artwork: String?,
    val trackCount: Int?,
    val pinned: Boolean,
    val local: Boolean,
    val addedAt: Long,
    val lastPlayedAt: Long?,
)

data class HistoryEntry(
    val track: Track,
    val playedAt: Long,
    val contextType: String?,
    val contextKey: String?,
)
