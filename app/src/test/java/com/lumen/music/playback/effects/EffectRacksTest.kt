package com.lumen.music.playback.effects

import android.media.audiofx.Equalizer
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.audio.AudioEffectSettings
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioEffect

@RunWith(AndroidJUnit4::class)
class EffectRacksTest {
    private val settings = AudioEffectSettings(listOf(6f, 4f, 1f, 0f, -2f, -5f), normalize = true)

    @Test
    fun given_currentAndroid_when_effectsApplied_then_bothChannelsGetTheGainsAndTheCompressor() {
        val rack = DeviceEffectRacks.create(SESSION) as DynamicsRack
        rack.update(settings)

        val effect = rack.effect
        assertThat(effect.enabled).isTrue()
        listOf(0, 1).forEach { channel ->
            assertThat(settings.gains.indices.map { effect.getPreEqBandByChannelIndex(channel, it).gain }).isEqualTo(settings.gains)
        }
        assertThat(effect.getMbcBandByChannelIndex(0, 0).ratio).isGreaterThan(1f)

        rack.update(settings.copy(normalize = false))

        assertThat(effect.getMbcBandByChannelIndex(0, 0).ratio).isEqualTo(1f)
        assertThat(effect.getMbcBandByChannelIndex(0, 0).postGain).isEqualTo(0f)
        rack.release()
    }

    @Test
    @Config(sdk = [27])
    fun given_olderAndroid_when_effectsApplied_then_systemEqualizerRunsOnThePlayersSession() {
        assertThat(isNormalizeSupported()).isFalse()
        val rack = DeviceEffectRacks.create(SESSION)
        rack.update(settings)

        val effect = ShadowAudioEffect.getAudioEffects().single() as Equalizer
        assertThat(shadowOf(effect).audioSession).isEqualTo(SESSION)
        assertThat(effect.enabled).isTrue()
        rack.release()
        assertThat(ShadowAudioEffect.getAudioEffects()).isEmpty()
    }

    private companion object {
        const val SESSION = 42
    }
}
