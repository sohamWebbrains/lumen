package com.lumen.music.domain.audio

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FadeTest {
    @Test
    fun given_seconds_when_split_then_halfGoesToEachSide() {
        assertThat(Fade.sideMillis(seconds = 6, durationMs = 180_000)).isEqualTo(3_000)
    }

    @Test
    fun given_shortTrack_when_split_then_neverTakesMoreThanAQuarter() {
        assertThat(Fade.sideMillis(seconds = 12, durationMs = 8_000)).isEqualTo(2_000)
    }

    @Test
    fun given_trackEnd_when_fadingOut_then_rampsDownToSilence() {
        fun at(position: Long) = Fade.gain(position, DURATION, SIDE, fadeIn = false, fadeOut = true)

        assertThat(at(0)).isEqualTo(1f)
        assertThat(at(DURATION - SIDE)).isEqualTo(1f)
        assertThat(at(DURATION - SIDE / 2)).isWithin(0.01f).of(0.707f)
        assertThat(at(DURATION)).isEqualTo(0f)
    }

    @Test
    fun given_trackStart_when_fadingIn_then_rampsUpToFull() {
        fun at(position: Long) = Fade.gain(position, DURATION, SIDE, fadeIn = true, fadeOut = false)

        assertThat(at(0)).isEqualTo(0f)
        assertThat(at(SIDE / 2)).isWithin(0.01f).of(0.707f)
        assertThat(at(SIDE)).isEqualTo(1f)
        assertThat(at(DURATION)).isEqualTo(1f)
    }

    @Test
    fun given_noFade_when_asked_then_staysFull() {
        assertThat(Fade.gain(0, DURATION, sideMs = 0, fadeIn = true, fadeOut = true)).isEqualTo(1f)
        assertThat(Fade.gain(DURATION, DURATION, SIDE, fadeIn = false, fadeOut = false)).isEqualTo(1f)
    }

    private companion object {
        const val DURATION = 60_000L
        const val SIDE = 3_000L
    }
}
