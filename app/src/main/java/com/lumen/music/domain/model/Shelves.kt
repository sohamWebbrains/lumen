package com.lumen.music.domain.model

sealed interface ShelfItem {
    val key: String

    data class TrackItem(
        val track: Track,
    ) : ShelfItem {
        override val key: String get() = track.key.value
    }

    data class PlaylistItem(
        val playlist: Playlist,
    ) : ShelfItem {
        override val key: String get() = playlist.key
    }

    data class AlbumItem(
        val album: Album,
    ) : ShelfItem {
        override val key: String get() = album.key
    }

    data class ArtistItem(
        val artist: Artist,
    ) : ShelfItem {
        override val key: String get() = artist.key
    }
}

data class HomeShelf(
    val id: String,
    val source: SourceId,
    val title: String,
    val items: List<ShelfItem>,
) {
    val tracks: List<Track> get() = items.filterIsInstance<ShelfItem.TrackItem>().map { it.track }
}

enum class SourceFailure {
    Network,
    Api,
    Parse,
    RegionBlocked,
    Disabled,
}
