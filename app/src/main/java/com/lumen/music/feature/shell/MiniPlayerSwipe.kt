package com.lumen.music.feature.shell

import kotlin.math.abs
import kotlin.math.sign

enum class MiniPlayerSwipe {
    None,
    Next,
    Previous,
    Expand,
}

object MiniPlayerSwipeRules {
    const val HORIZONTAL_FRACTION = 0.25f
    const val EXPAND_FRACTION = 0.6f
    const val FLING_VELOCITY_DP = 600f

    fun resolve(
        dx: Float,
        dy: Float,
        velocityX: Float,
        velocityY: Float,
        widthPx: Float,
        heightPx: Float,
        flingVelocityPx: Float,
    ): MiniPlayerSwipe {
        if (dx == 0f && dy == 0f) return MiniPlayerSwipe.None
        return if (abs(dx) >=
            abs(dy)
        ) {
            horizontal(dx, velocityX, widthPx, flingVelocityPx)
        } else {
            vertical(dy, velocityY, heightPx, flingVelocityPx)
        }
    }

    private fun horizontal(
        dx: Float,
        velocityX: Float,
        widthPx: Float,
        flingVelocityPx: Float,
    ): MiniPlayerSwipe {
        val far = widthPx > 0f && abs(dx) > widthPx * HORIZONTAL_FRACTION
        val fling = abs(velocityX) > flingVelocityPx && sign(velocityX) == sign(dx)
        return when {
            !far && !fling -> MiniPlayerSwipe.None
            dx < 0f -> MiniPlayerSwipe.Next
            else -> MiniPlayerSwipe.Previous
        }
    }

    private fun vertical(
        dy: Float,
        velocityY: Float,
        heightPx: Float,
        flingVelocityPx: Float,
    ): MiniPlayerSwipe {
        if (dy >= 0f) return MiniPlayerSwipe.None
        val far = heightPx > 0f && -dy > heightPx * EXPAND_FRACTION
        val fling = -velocityY > flingVelocityPx
        return if (far || fling) MiniPlayerSwipe.Expand else MiniPlayerSwipe.None
    }
}
