package com.lumen.music.domain.audio

import kotlin.math.PI
import kotlin.math.sin

object Fade {
    private const val MILLIS_PER_SECOND = 1_000L
    private const val SIDES = 2
    private const val MAX_TRACK_SHARE = 4

    fun sideMillis(
        seconds: Int,
        durationMs: Long,
    ): Long = minOf(seconds * MILLIS_PER_SECOND / SIDES, durationMs / MAX_TRACK_SHARE).coerceAtLeast(0L)

    fun gain(
        positionMs: Long,
        durationMs: Long,
        sideMs: Long,
        fadeIn: Boolean,
        fadeOut: Boolean,
    ): Float {
        if (sideMs <= 0L) return 1f
        val rising = if (fadeIn) curve(positionMs.toFloat() / sideMs) else 1f
        val falling = if (fadeOut) curve((durationMs - positionMs).toFloat() / sideMs) else 1f
        return minOf(rising, falling)
    }

    private fun curve(fraction: Float): Float = sin(fraction.coerceIn(0f, 1f) * PI.toFloat() / 2f)
}
