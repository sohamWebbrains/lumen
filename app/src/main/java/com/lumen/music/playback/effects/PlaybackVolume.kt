package com.lumen.music.playback.effects

class PlaybackVolume(
    private val apply: (Float) -> Unit,
) {
    var level: Float = 1f
        set(value) {
            field = value
            push()
        }

    var fade: Float = 1f
        set(value) {
            if (field == value) return
            field = value
            push()
        }

    private fun push() = apply((level * fade).coerceIn(0f, 1f))
}
