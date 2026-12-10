package com.lumen.music.core.designsystem.glass

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormatDurationTest {
    @Test
    fun given_millis_when_formatDuration_then_minutesAndSeconds() {
        assertThat(formatDuration(0L)).isEqualTo("0:00")
        assertThat(formatDuration(83_000L)).isEqualTo("1:23")
        assertThat(formatDuration(228_999L)).isEqualTo("3:48")
    }

    @Test
    fun given_overAnHour_when_formatDuration_then_includesHours() {
        assertThat(formatDuration(3_723_000L)).isEqualTo("1:02:03")
    }

    @Test
    fun given_negative_when_formatDuration_then_zero() {
        assertThat(formatDuration(-5_000L)).isEqualTo("0:00")
    }
}
