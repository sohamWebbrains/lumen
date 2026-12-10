package com.lumen.music.domain.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DurationFormatTest {
    @Test
    fun given_longPlaylist_when_total_then_splitsHoursAndMinutes() {
        assertThat(DurationFormat.total(8_040_000)).isEqualTo(DurationParts(hours = 2, minutes = 14))
    }

    @Test
    fun given_seconds_when_total_then_roundsToNearestMinute() {
        assertThat(DurationFormat.total(89_000)).isEqualTo(DurationParts(0, 1))
        assertThat(DurationFormat.total(90_000)).isEqualTo(DurationParts(0, 2))
        assertThat(DurationFormat.total(3_599_000)).isEqualTo(DurationParts(1, 0))
    }

    @Test
    fun given_negative_when_total_then_zero() {
        assertThat(DurationFormat.total(-5)).isEqualTo(DurationParts(0, 0))
    }

    @Test
    fun given_counts_when_compact_then_usesSuffixes() {
        assertThat(CompactCount.format(999)).isEqualTo("999")
        assertThat(CompactCount.format(1_000)).isEqualTo("1K")
        assertThat(CompactCount.format(1_250)).isEqualTo("1.2K")
        assertThat(CompactCount.format(1_200_000)).isEqualTo("1.2M")
        assertThat(CompactCount.format(150_400_000)).isEqualTo("150M")
        assertThat(CompactCount.format(2_000_000_000)).isEqualTo("2B")
        assertThat(CompactCount.format(-3)).isEqualTo("0")
    }
}
