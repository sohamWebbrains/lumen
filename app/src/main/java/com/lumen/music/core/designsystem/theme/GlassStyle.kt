package com.lumen.music.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

enum class GlassTone(
    val tintAlpha: Float,
) {
    Thin(0.30f),
    Regular(0.45f),
    Thick(0.60f),
    Accent(0.55f),
}

@Immutable
data class GlassStyle(
    val intensity: Float = DEFAULT_INTENSITY,
    val blurEnabled: Boolean = true,
) {
    val blurRadius: Dp
        get() = lerp(MIN_BLUR, MAX_BLUR, intensity.coerceIn(0f, 1f))

    fun tintFor(
        tone: GlassTone,
        colors: LumenColors,
        minimumAlpha: Float = 0f,
    ): Color {
        val base = if (tone == GlassTone.Accent) colors.accentFillEnd else colors.glassTint
        val intensityScale = INTENSITY_FLOOR + INTENSITY_RANGE * intensity.coerceIn(0f, 1f)
        val toneAlpha = if (colors.isDark || tone == GlassTone.Accent) tone.tintAlpha else tone.tintAlpha + LIGHT_EXTRA
        val alpha = toneAlpha * intensityScale + if (blurEnabled) 0f else FALLBACK_BOOST
        val floor = if (tone == GlassTone.Accent) 0f else minimumAlpha
        return base.copy(alpha = maxOf(alpha, floor).coerceIn(0f, 1f))
    }

    companion object {
        const val DEFAULT_INTENSITY = 0.6f
        const val NOISE_FACTOR = 0.06f
        const val FALLBACK_BOOST = 0.20f
        private const val INTENSITY_FLOOR = 0.7f
        private const val INTENSITY_RANGE = 0.5f
        private const val LIGHT_EXTRA = 0.25f
        private val MIN_BLUR = 8.dp
        private val MAX_BLUR = 48.dp
    }
}
