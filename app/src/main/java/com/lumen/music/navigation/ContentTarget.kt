package com.lumen.music.navigation

sealed interface ContentTarget {
    data class Playlist(
        val key: String,
        val downloaded: Boolean = false,
    ) : ContentTarget

    data class Album(
        val key: String,
    ) : ContentTarget

    data class Artist(
        val key: String,
    ) : ContentTarget

    data object Liked : ContentTarget

    val route: Any
        get() =
            when (this) {
                is Playlist -> PlaylistRoute(key, downloaded)
                is Album -> AlbumRoute(key)
                is Artist -> ArtistRoute(key)
                Liked -> LikedRoute
            }
}
