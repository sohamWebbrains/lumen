package com.lumen.music.feature.player

import androidx.compose.runtime.Immutable

object TrackOptionsTags {
    const val SHEET = "track_options_sheet"
    const val LIKE = "track_options_like"
    const val ADD_TO_PLAYLIST = "track_options_add_to_playlist"
    const val PLAY_NEXT = "track_options_play_next"
    const val ADD_TO_QUEUE = "track_options_add_to_queue"
    const val GO_TO_ALBUM = "track_options_go_to_album"
    const val GO_TO_ARTIST = "track_options_go_to_artist"
    const val SHARE = "track_options_share"
    const val DOWNLOAD = "track_options_download"
    const val CREDITS = "track_options_credits"
    const val SLEEP_TIMER = "track_options_sleep_timer"
    const val EQUALIZER = "track_options_equalizer"
    const val HIDE = "track_options_hide"
    const val START_RADIO = "track_options_start_radio"
    const val RESET_SOURCE = "track_options_reset_source"
}

@Immutable
data class TrackOptionHandlers(
    val onLike: () -> Unit = {},
    val onAddToPlaylist: () -> Unit = {},
    val onPlayNext: () -> Unit = {},
    val onAddToQueue: () -> Unit = {},
    val onGoToAlbum: (() -> Unit)? = null,
    val onGoToArtist: (() -> Unit)? = null,
    val onShare: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onCredits: () -> Unit = {},
    val onSleepTimer: () -> Unit = {},
    val onEqualizer: (() -> Unit)? = null,
    val onHide: () -> Unit = {},
    val onStartRadio: () -> Unit = {},
    val onResetSource: (() -> Unit)? = null,
)
