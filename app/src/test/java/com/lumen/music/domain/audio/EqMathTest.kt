package com.lumen.music.domain.audio

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EqMathTest {
    @Test
    fun given_everySelectablePreset_when_read_then_hasOneGainPerBandWithinTheSliders() {
        EqPreset.Selectable.forEach { preset ->
            val bands = EqMath.bandsOf(preset)!!
            assertThat(bands).hasSize(EqMath.BandFrequencies.size)
            bands.forEach {
                assertThat(it).isIn(
                    com.google.common.collect.Range
                        .closed(-EqMath.BAND_LIMIT_DB, EqMath.BAND_LIMIT_DB),
                )
            }
        }
    }

    @Test
    fun given_presets_when_compared_then_eachSoundsDifferent() {
        assertThat(EqPreset.Selectable.map(EqMath::bandsOf).toSet()).hasSize(EqPreset.Selectable.size)
        assertThat(EqMath.bandsOf(EqPreset.Flat)).isEqualTo(EqMath.FlatBands)
        assertThat(EqMath.bandsOf(EqPreset.Custom)).isNull()
    }

    @Test
    fun given_flatBands_when_bassRaised_then_onlyTheLowTwoBandsRise() {
        val gains = EqMath.gains(EqMath.FlatBands, bassDb = 5f, trebleDb = 0f)

        assertThat(gains[0]).isEqualTo(5f)
        assertThat(gains[1]).isWithin(EPSILON).of(3f)
        assertThat(gains.drop(2)).containsExactly(0f, 0f, 0f, 0f)
    }

    @Test
    fun given_flatBands_when_trebleLowered_then_onlyTheHighTwoBandsDrop() {
        val gains = EqMath.gains(EqMath.FlatBands, bassDb = 0f, trebleDb = -5f)

        assertThat(gains.take(4)).containsExactly(0f, 0f, 0f, 0f)
        assertThat(gains[4]).isWithin(EPSILON).of(-3f)
        assertThat(gains[5]).isEqualTo(-5f)
    }

    @Test
    fun given_extremeInput_when_folded_then_clampedToTwelveDecibels() {
        val loud = EqMath.gains(List(6) { 11f }, bassDb = 9f, trebleDb = 9f)
        val quiet = EqMath.gains(List(6) { -11f }, bassDb = -9f, trebleDb = -9f)

        assertThat(loud).containsExactly(12f, 12f, 11f, 11f, 12f, 12f).inOrder()
        assertThat(quiet).containsExactly(-12f, -12f, -11f, -11f, -12f, -12f).inOrder()
    }

    @Test
    fun given_bandDrag_when_outOfRange_then_thatBandIsClampedAndOthersStay() {
        val bands = EqMath.withBand(listOf(1f, 2f, 3f, 4f, 5f, 6f), index = 2, gainDb = 40f)

        assertThat(bands).containsExactly(1f, 2f, 6f, 4f, 5f, 6f).inOrder()
    }

    @Test
    fun given_fiveBandDevice_when_mapped_then_usesNearestFrequencyAndRespectsTheRange() {
        val gains = listOf(6f, 5f, 4f, 3f, 2f, 12f)

        val levels = EqMath.deviceLevels(gains, listOf(60f, 230f, 910f, 3_600f, 14_000f), -1_000..1_000)

        assertThat(levels).containsExactly(600, 500, 300, 200, 1_000).inOrder()
    }

    @Test
    fun given_points_when_curveSampled_then_passesThroughThemAndStaysInBounds() {
        val points = listOf(6f, -6f, 6f, 5.5f, -6f, 0f)

        points.forEachIndexed { index, gain -> assertThat(EqCurve.valueAt(points, index.toFloat())).isEqualTo(gain) }
        for (step in 0..500) {
            val position = step / 100f
            val value = EqCurve.valueAt(points, position)
            val left = points[position.toInt()]
            val right = points[(position.toInt() + 1).coerceAtMost(5)]
            assertThat(value).isAtLeast(minOf(left, right) - EPSILON)
            assertThat(value).isAtMost(maxOf(left, right) + EPSILON)
        }
    }

    @Test
    fun given_positionOutsideTheCurve_when_sampled_then_holdsTheEnds() {
        assertThat(EqCurve.valueAt(listOf(1f, 2f), -3f)).isEqualTo(1f)
        assertThat(EqCurve.valueAt(listOf(1f, 2f), 9f)).isEqualTo(2f)
        assertThat(EqCurve.valueAt(emptyList(), 0f)).isEqualTo(0f)
    }

    private companion object {
        const val EPSILON = 1e-4f
    }
}
