package com.lumen.music.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ShelfItem {
    val key: String

    @Serializable
    @SerialName("TrackItem")
    data class TrackItem(
        val track: Track,
    ) : ShelfItem {
        override val key: String get() = track.key.value
    }

    @Serializable
    @SerialName("PlaylistItem")
    data class PlaylistItem(
        val playlist: Playlist,
    ) : ShelfItem {
        override val key: String get() = playlist.key
    }

    @Serializable
    @SerialName("AlbumItem")
    data class AlbumItem(
        val album: Album,
    ) : ShelfItem {
        override val key: String get() = album.key
    }

    @Serializable
    @SerialName("ArtistItem")
    data class ArtistItem(
        val artist: Artist,
    ) : ShelfItem {
        override val key: String get() = artist.key
    }
}

@Serializable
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
