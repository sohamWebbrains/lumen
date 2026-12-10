package com.lumen.music.feature.player

import com.lumen.music.playback.SleepOption

object NowPlayingTags {
    const val SCREEN = "now_playing"
    const val ARTWORK = "now_playing_artwork"
    const val TITLE = "now_playing_title"
    const val ARTIST = "now_playing_artist"
    const val MORE = "now_playing_more"
    const val COLLAPSE = "now_playing_collapse"
    const val SHUFFLE = "now_playing_shuffle"
    const val REPEAT = "now_playing_repeat"
    const val OUTPUT = "now_playing_output"
    const val SHARE = "now_playing_share"
    const val QUEUE = "now_playing_queue"
    const val LYRICS = "now_playing_lyrics"
    const val TIMER = "now_playing_timer"
    const val LIKE = "now_playing_like"
}

object LyricsTags {
    const val PAGE = "lyrics_page"
    const val LIST = "lyrics_list"
    const val EMPTY = "lyrics_empty"
    const val CONTROLS = "lyrics_controls"

    fun line(index: Int) = "lyrics_line_$index"
}

object QueueTags {
    const val PAGE = "queue_page"
    const val NOW = "queue_now"
    const val QUEUED_HEADER = "queue_queued_header"
    const val CONTEXT_HEADER = "queue_context_header"
    const val SHUFFLE = "queue_shuffle"
    const val REPEAT = "queue_repeat"
    const val SLEEP = "queue_sleep"

    fun row(index: Int) = "queue_row_$index"

    fun handle(index: Int) = "queue_handle_$index"
}

object ShareTags {
    const val SHEET = "share_sheet"
    const val CARD = "share_card"

    fun target(target: ShareTarget) = "share_target_${target.name}"
}

object SleepTimerTags {
    const val SHEET = "sleep_timer_sheet"
    const val DIAL = "sleep_timer_dial"
    const val TURN_OFF = "sleep_timer_turn_off"

    fun option(option: SleepOption) = "sleep_timer_option_${option.name}"
}

object OutputTags {
    const val SHEET = "output_sheet"
    const val VOLUME = "output_volume"
    const val MORE = "output_more"

    fun device(id: Int) = "output_device_$id"
}
