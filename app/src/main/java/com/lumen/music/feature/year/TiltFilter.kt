package com.lumen.music.feature.year

import androidx.compose.ui.geometry.Offset

class TiltFilter {
    private var rest: Offset? = null
    private var smoothed = Offset.Zero

    fun next(
        x: Float,
        y: Float,
    ): Offset {
        val raw = Offset(x, y)
        val base = rest ?: raw
        rest = base + (raw - base) * REST_FOLLOW
        val target = Offset(scaled(raw.x - base.x), scaled(raw.y - base.y))
        smoothed += (target - smoothed) * SMOOTHING
        return smoothed
    }

    private fun scaled(delta: Float): Float = (delta / FULL_TILT).coerceIn(-1f, 1f)

    private companion object {
        const val REST_FOLLOW = 0.01f
        const val SMOOTHING = 0.15f
        const val FULL_TILT = 0.35f
    }
}
