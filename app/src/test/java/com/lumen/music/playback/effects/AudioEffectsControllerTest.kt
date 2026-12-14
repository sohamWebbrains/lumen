package com.lumen.music.playback.effects

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.audio.AudioEffectSettings
import com.lumen.music.domain.audio.EqMath
import org.junit.Test

class AudioEffectsControllerTest {
    private class FakeRack(
        val session: Int,
        private val failing: Boolean = false,
    ) : AudioEffectRack {
        val applied = mutableListOf<AudioEffectSettings>()
        var released = false

        override fun update(settings: AudioEffectSettings) {
            if (failing) error("effect died")
            applied += settings
        }

        override fun release() {
            released = true
        }
    }

    private val racks = mutableListOf<FakeRack>()
    private var failing = false
    private val controller = AudioEffectsController { session -> FakeRack(session, failing).also { racks += it } }
    private val boosted = AudioEffectSettings(listOf(6f, 4f, 1f, 0f, 0f, 0f))

    @Test
    fun given_nothingEnabled_when_sessionStarts_then_noEffectIsCreated() {
        controller.onSession(7)
        controller.onSettings(AudioEffectSettings())

        assertThat(racks).isEmpty()
    }

    @Test
    fun given_equalizerOn_when_sessionChanges_then_effectIsRebuiltWithTheSameSettings() {
        controller.onSettings(boosted)
        controller.onSession(7)
        controller.onSession(7)
        controller.onSession(9)

        assertThat(racks.map { it.session }).containsExactly(7, 9).inOrder()
        assertThat(racks.map { it.released }).containsExactly(true, false).inOrder()
        assertThat(racks.map { it.applied.single() }).containsExactly(boosted, boosted)
    }

    @Test
    fun given_runningEffect_when_settingsChange_then_updatesInPlaceAndReleasesWhenOff() {
        controller.onSession(7)
        controller.onSettings(boosted)
        controller.onSettings(boosted.copy(normalize = true))
        controller.onSettings(AudioEffectSettings())

        assertThat(racks).hasSize(1)
        assertThat(racks.single().applied).hasSize(2)
        assertThat(racks.single().released).isTrue()
    }

    @Test
    fun given_deviceRefusesTheEffect_when_applied_then_releasesItAndRetriesOnTheNextChange() {
        failing = true
        controller.onSession(7)
        controller.onSettings(boosted)
        failing = false
        controller.onSettings(boosted.copy(normalize = true))

        assertThat(racks.map { it.released }).containsExactly(true, false).inOrder()
        assertThat(racks.last().applied).hasSize(1)
    }

    @Test
    fun given_preferences_when_turnedIntoEffects_then_masterSwitchAndSupportAreRespected() {
        val prefs = UserPreferences(eqBands = List(6) { 2f }, bassDb = 3f, normalizeVolume = true)

        val off = prefs.audioEffects(normalizeSupported = false)
        val on = prefs.copy(eqEnabled = true).audioEffects(normalizeSupported = true)

        assertThat(off.active).isFalse()
        assertThat(on.gains).isEqualTo(EqMath.gains(prefs.eqBands, 3f, 0f))
        assertThat(on.normalize).isTrue()
    }
}
