package com.lumen.music.feature.detail

import com.lumen.music.domain.model.Track
import com.lumen.music.navigation.ContentTarget

data class PlaylistDetailActions(
    val onBack: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlayFrom: (Int) -> Unit = {},
    val onTrackOptions: (Track) -> Unit = {},
    val onToggleSaved: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

data class AlbumDetailActions(
    val onBack: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlayFrom: (Int) -> Unit = {},
    val onTrackOptions: (Track) -> Unit = {},
    val onToggleSaved: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onOpen: (ContentTarget) -> Unit = {},
    val onRetry: () -> Unit = {},
)

data class ArtistActions(
    val onBack: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlayPopular: (Int) -> Unit = {},
    val onPlaySingle: (Track) -> Unit = {},
    val onTrackOptions: (Track) -> Unit = {},
    val onToggleFollow: () -> Unit = {},
    val onSelectDiscography: (DiscographyTab) -> Unit = {},
    val onOpen: (ContentTarget) -> Unit = {},
    val onRetry: () -> Unit = {},
)
