package com.lumen.music.domain.audio

data class AudioEffectSettings(
    val gains: List<Float> = EqMath.FlatBands,
    val normalize: Boolean = false,
) {
    val equalizing: Boolean get() = gains.any { it != 0f }
    val active: Boolean get() = equalizing || normalize
}
