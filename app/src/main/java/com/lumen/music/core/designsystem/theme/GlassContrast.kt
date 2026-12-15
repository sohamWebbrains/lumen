package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette

object GlassContrast {
    fun ratio(
        text: Color,
        background: Color,
    ): Float {
        val first = text.compositeOver(background).luminance() + FLARE
        val second = background.luminance() + FLARE
        return maxOf(first, second) / minOf(first, second)
    }

    fun readableWash(
        wash: Color,
        alpha: Float,
        colors: LumenColors,
    ): Float = steps(alpha, 0f).first { it <= 0f || isReadable(wash.copy(alpha = it).compositeOver(colors.bgBase), colors) }

    fun minimumTint(
        palette: ArtworkPalette,
        colors: LumenColors,
    ): Float {
        val washes = with(palette) { listOf(vibrant, darkVibrant, muted, lightVibrant) }
        val alpha = if (colors.isDark) DARK_COVER else LIGHT_COVER
        return washes.maxOf { wash ->
            val behind = wash.copy(alpha = alpha).compositeOver(colors.bgBase)
            steps(0f, MAX_TINT).first { it >= MAX_TINT || isReadable(colors.glassTint.copy(alpha = it).compositeOver(behind), colors) }
        }
    }

    private fun isReadable(
        background: Color,
        colors: LumenColors,
    ): Boolean = ratio(colors.textSecondary, background) >= AA

    private fun steps(
        from: Float,
        to: Float,
    ): Sequence<Float> = (0..STEPS).asSequence().map { from + (to - from) * it / STEPS }

    const val AA = 4.5f
    const val MAX_TINT = 0.9f
    private const val FLARE = 0.05f
    private const val STEPS = 40
    private const val DARK_COVER = 0.5f
    private const val LIGHT_COVER = 0.4f
}

val LocalMinimumTint = staticCompositionLocalOf { 0f }
