package com.lumen.music.data.source.youtube

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.AudioQuality
import org.junit.Test

class YouTubeStreamResolverTest {
    private val opusLow = YouTubeAudioFormat("u249", 249, 50_000, AudioCodec.Opus)
    private val opusMid = YouTubeAudioFormat("u250", 250, 70_000, AudioCodec.Opus)
    private val aac = YouTubeAudioFormat("u140", 140, 128_000, AudioCodec.Aac)
    private val opusHigh = YouTubeAudioFormat("u251", 251, 160_000, AudioCodec.Opus)

    @Test
    fun given_highQuality_when_choosing_then_takesTheHighestBitrate() {
        assertThat(YouTubeStreamResolver.choose(listOf(opusLow, aac, opusHigh), AudioQuality.High)).isEqualTo(opusHigh)
        assertThat(YouTubeStreamResolver.choose(listOf(opusLow, aac, opusHigh), AudioQuality.VeryHigh)).isEqualTo(opusHigh)
    }

    @Test
    fun given_tieOnBitrate_when_highQuality_then_prefersOpus() {
        val aacTie = aac.copy(bitrate = 160_000)

        assertThat(YouTubeStreamResolver.choose(listOf(aacTie, opusHigh), AudioQuality.High)).isEqualTo(opusHigh)
    }

    @Test
    fun given_lowOrNormal_when_choosing_then_takesLowestAboveTheFloor() {
        assertThat(YouTubeStreamResolver.choose(listOf(opusLow, opusMid, aac, opusHigh), AudioQuality.Normal)).isEqualTo(opusMid)
        assertThat(YouTubeStreamResolver.choose(listOf(opusLow, aac), AudioQuality.Low)).isEqualTo(aac)
    }

    @Test
    fun given_onlyTinyFormats_when_lowQuality_then_fallsBackToTheBestAvailable() {
        assertThat(YouTubeStreamResolver.choose(listOf(opusLow), AudioQuality.Low)).isEqualTo(opusLow)
    }

    @Test
    fun given_noFormats_when_choosing_then_returnsNull() {
        assertThat(YouTubeStreamResolver.choose(emptyList(), AudioQuality.High)).isNull()
    }
}
