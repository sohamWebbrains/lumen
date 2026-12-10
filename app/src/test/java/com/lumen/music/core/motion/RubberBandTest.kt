package com.lumen.music.core.motion

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RubberBandTest {
    private val dimension = 1000f

    @Test
    fun given_zeroOffset_when_rubberBand_then_zero() {
        assertThat(rubberBand(0f, dimension)).isEqualTo(0f)
    }

    @Test
    fun given_nonPositiveDimension_when_rubberBand_then_zero() {
        assertThat(rubberBand(200f, 0f)).isEqualTo(0f)
        assertThat(rubberBand(200f, -10f)).isEqualTo(0f)
    }

    @Test
    fun given_increasingOffsets_when_rubberBand_then_monotonicAndDamped() {
        val offsets = (1..200).map { it * 25f }
        val visuals = offsets.map { rubberBand(it, dimension) }
        visuals.zipWithNext().forEach { (a, b) -> assertThat(b).isGreaterThan(a) }
        offsets.zip(visuals).forEach { (offset, visual) -> assertThat(visual).isLessThan(offset) }
    }

    @Test
    fun given_hugeOffset_when_rubberBand_then_boundedByDimension() {
        assertThat(rubberBand(1_000_000f, dimension)).isLessThan(dimension)
    }

    @Test
    fun given_negativeOffset_when_rubberBand_then_symmetric() {
        listOf(10f, 120f, 900f, 5000f).forEach { offset ->
            assertThat(rubberBand(-offset, dimension)).isWithin(EPSILON).of(-rubberBand(offset, dimension))
        }
    }

    @Test
    fun given_visualDistance_when_inverseRubberBand_then_roundTrips() {
        listOf(-800f, -50f, 30f, 400f, 2400f).forEach { offset ->
            val visual = rubberBand(offset, dimension)
            assertThat(inverseRubberBand(visual, dimension)).isWithin(ROUND_TRIP_EPSILON).of(offset)
        }
    }

    @Test
    fun given_anyDistance_when_stretchScale_then_clampedToMax() {
        assertThat(stretchScale(0f, dimension)).isEqualTo(1f)
        assertThat(stretchScale(dimension / 2f, dimension)).isWithin(EPSILON).of(1.03f)
        assertThat(stretchScale(dimension * 10f, dimension)).isWithin(EPSILON).of(1.06f)
        assertThat(stretchScale(-dimension * 10f, dimension)).isWithin(EPSILON).of(1.06f)
        assertThat(stretchScale(100f, 0f)).isEqualTo(1f)
    }

    @Test
    fun given_customMax_when_stretchScale_then_usesIt() {
        assertThat(stretchScale(dimension, dimension, maxStretch = 0.04f)).isWithin(EPSILON).of(1.04f)
    }

    @Test
    fun given_velocity_when_jellyStretch_then_clampedBetweenOneAndQuarter() {
        assertThat(jellyStretch(0f)).isEqualTo(1f)
        assertThat(jellyStretch(800f)).isWithin(EPSILON).of(1.2f)
        assertThat(jellyStretch(2000f)).isWithin(EPSILON).of(1.25f)
        assertThat(jellyStretch(-100_000f)).isWithin(EPSILON).of(1.25f)
    }

    private companion object {
        const val EPSILON = 1e-4f
        const val ROUND_TRIP_EPSILON = 0.5f
    }
}
