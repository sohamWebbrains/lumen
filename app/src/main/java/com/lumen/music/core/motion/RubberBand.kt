package com.lumen.music.core.motion

import kotlin.math.abs
import kotlin.math.sign

fun rubberBand(
    offset: Float,
    dimension: Float,
    coefficient: Float = 0.55f,
): Float {
    if (dimension <= 0f || offset == 0f) return 0f
    return (1f - 1f / (abs(offset) * coefficient / dimension + 1f)) * dimension * sign(offset)
}

fun stretchScale(
    distance: Float,
    dimension: Float,
    maxStretch: Float = 0.06f,
): Float {
    if (dimension <= 0f) return 1f
    return 1f + (abs(distance) / dimension).coerceIn(0f, 1f) * maxStretch
}

fun inverseRubberBand(
    visual: Float,
    dimension: Float,
    coefficient: Float = 0.55f,
): Float {
    if (dimension <= 0f || visual == 0f) return 0f
    val fraction = (abs(visual) / dimension).coerceAtMost(MAX_FRACTION)
    return dimension / coefficient * (1f / (1f - fraction) - 1f) * sign(visual)
}

private const val MAX_FRACTION = 0.999f
