package com.lumen.music.feature.equalizer

import java.util.Locale
import kotlin.math.abs

fun formatGain(gain: Float): String {
    val sign =
        when {
            gain > 0f -> "+"
            gain < 0f -> MINUS
            else -> ""
        }
    return sign + shortNumber(abs(gain))
}

fun formatHertz(hertz: Int): String = if (hertz >= KILO) "${shortNumber(hertz / KILO.toFloat())}k" else hertz.toString()

private fun shortNumber(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.getDefault(), "%.1f", value)

private const val KILO = 1_000
internal const val MINUS = "−"
