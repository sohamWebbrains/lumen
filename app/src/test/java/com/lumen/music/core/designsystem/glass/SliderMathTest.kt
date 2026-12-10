package com.lumen.music.core.designsystem.glass

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SliderMathTest {
    @Test
    fun given_continuousSlider_when_snapToStep_then_onlyClamps() {
        assertThat(snapToStep(0.37f, 0f..1f, 0)).isEqualTo(0.37f)
        assertThat(snapToStep(-2f, 0f..1f, 0)).isEqualTo(0f)
        assertThat(snapToStep(9f, 0f..1f, 0)).isEqualTo(1f)
    }

    @Test
    fun given_steps_when_snapToStep_then_roundsToNearestStop() {
        assertThat(snapToStep(4.4f, 0f..12f, 11)).isWithin(EPSILON).of(4f)
        assertThat(snapToStep(4.6f, 0f..12f, 11)).isWithin(EPSILON).of(5f)
        assertThat(snapToStep(0.4f, 0f..1f, 3)).isWithin(EPSILON).of(0.5f)
    }

    @Test
    fun given_emptyRange_when_math_then_noDivisionByZero() {
        assertThat(snapToStep(3f, 2f..2f, 4)).isEqualTo(2f)
        assertThat(fractionIn(3f, 2f..2f)).isEqualTo(0f)
    }

    @Test
    fun given_value_when_fractionIn_then_normalisedAndClamped() {
        assertThat(fractionIn(6f, 0f..12f)).isWithin(EPSILON).of(0.5f)
        assertThat(fractionIn(20f, 0f..12f)).isEqualTo(1f)
        assertThat(fractionIn(-1f, 0f..12f)).isEqualTo(0f)
    }

    @Test
    fun given_fraction_when_tickIndex_then_stepsOrTenths() {
        assertThat(tickIndex(0.5f, 3)).isEqualTo(2)
        assertThat(tickIndex(0.55f, 0)).isEqualTo(5)
        assertThat(tickIndex(1f, 0)).isEqualTo(10)
    }

    @Test
    fun given_ticker_when_tickChanges_then_firesOnlyOnCrossing() {
        val ticker = StepTicker()

        assertThat(ticker.advance(3)).isFalse()
        assertThat(ticker.advance(3)).isFalse()
        assertThat(ticker.advance(4)).isTrue()

        ticker.reset()

        assertThat(ticker.advance(1)).isFalse()
    }

    private companion object {
        const val EPSILON = 1e-4f
    }
}
