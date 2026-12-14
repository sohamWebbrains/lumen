package com.lumen.music.domain.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Locale

class ByteFormatTest {
    private fun short(bytes: Long) = ByteFormat.short(bytes, Locale.US)

    @Test
    fun given_byteCounts_when_formatted_then_usesTheNearestUnit() {
        assertThat(short(0)).isEqualTo("0 KB")
        assertThat(short(640_000_000)).isEqualTo("640 MB")
        assertThat(short(999_900_000)).isEqualTo("1.0 GB")
        assertThat(short(2_400_000_000)).isEqualTo("2.4 GB")
        assertThat(short(64_000_000_000)).isEqualTo("64 GB")
    }

    @Test
    fun given_cacheLimits_when_formatted_then_roundNumbers() {
        assertThat(ByteFormat.limit(512)).isEqualTo("512 MB")
        assertThat(ByteFormat.limit(2_048)).isEqualTo("2 GB")
    }
}
