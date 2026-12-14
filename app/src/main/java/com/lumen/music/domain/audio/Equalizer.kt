package com.lumen.music.domain.audio

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

enum class EqPreset {
    Flat,
    BassBoost,
    Vocal,
    Acoustic,
    Electronic,
    Night,
    Custom,
    ;

    companion object {
        val Selectable: List<EqPreset> = entries - Custom
    }
}

object EqMath {
    const val BAND_LIMIT_DB = 6f
    const val TONE_LIMIT_DB = 6f
    const val MAX_GAIN_DB = 12f
    const val BAND_STEP_DB = 0.5f
    private const val SHELF_NEIGHBOUR = 0.6f
    private const val MILLIBELS_PER_DB = 100

    val BandFrequencies: List<Int> = listOf(60, 150, 400, 1_000, 2_400, 12_000)
    val BandCutoffs: List<Float> = listOf(95f, 245f, 632f, 1_549f, 5_367f, 20_000f)
    val FlatBands: List<Float> = List(BandFrequencies.size) { 0f }

    private val PresetBands: Map<EqPreset, List<Float>> =
        mapOf(
            EqPreset.Flat to FlatBands,
            EqPreset.BassBoost to listOf(6f, 4f, 1f, 0f, 0f, 0f),
            EqPreset.Vocal to listOf(-2f, -1f, 1.5f, 3.5f, 3f, 0.5f),
            EqPreset.Acoustic to listOf(2f, 1.5f, 0.5f, 1f, 2f, 2.5f),
            EqPreset.Electronic to listOf(3.5f, 1.5f, -1.5f, -0.5f, 2.5f, 4.5f),
            EqPreset.Night to listOf(-4f, -2f, 0f, 1.5f, 0.5f, -2f),
        )

    fun bandsOf(preset: EqPreset): List<Float>? = PresetBands[preset]

    fun withBand(
        bands: List<Float>,
        index: Int,
        gainDb: Float,
    ): List<Float> = bands.mapIndexed { i, value -> if (i == index) gainDb.coerceIn(-BAND_LIMIT_DB, BAND_LIMIT_DB) else value }

    fun gains(
        bands: List<Float>,
        bassDb: Float,
        trebleDb: Float,
    ): List<Float> {
        val last = bands.lastIndex
        return bands.mapIndexed { index, gain ->
            val shelf =
                when (index) {
                    0 -> bassDb
                    1 -> bassDb * SHELF_NEIGHBOUR
                    last - 1 -> trebleDb * SHELF_NEIGHBOUR
                    last -> trebleDb
                    else -> 0f
                }
            (gain + shelf).coerceIn(-MAX_GAIN_DB, MAX_GAIN_DB)
        }
    }

    fun deviceLevels(
        gains: List<Float>,
        deviceCentersHz: List<Float>,
        range: IntRange,
    ): List<Int> =
        deviceCentersHz.map { center ->
            val nearest = BandFrequencies.indices.minBy { abs(ln(BandFrequencies[it].toFloat()) - ln(center.coerceAtLeast(1f))) }
            (gains[nearest] * MILLIBELS_PER_DB).roundToInt().coerceIn(range)
        }
}

object EqCurve {
    private const val EASE_LINEAR = 3f
    private const val EASE_CUBIC = 2f

    fun valueAt(
        points: List<Float>,
        position: Float,
    ): Float {
        if (points.isEmpty()) return 0f
        val clamped = position.coerceIn(0f, points.lastIndex.toFloat())
        val start = clamped.toInt().coerceAtMost(points.lastIndex)
        val end = (start + 1).coerceAtMost(points.lastIndex)
        val t = clamped - start
        val eased = t * t * (EASE_LINEAR - EASE_CUBIC * t)
        return points[start] + (points[end] - points[start]) * eased
    }
}
