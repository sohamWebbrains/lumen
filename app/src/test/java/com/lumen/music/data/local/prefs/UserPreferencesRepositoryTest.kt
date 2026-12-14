package com.lumen.music.data.local.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.audio.EqPreset
import com.lumen.music.domain.model.AudioQuality
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.store() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.newFile("prefs.preferences_pb").also { it.delete() } }

    @Test
    fun given_emptyStore_when_reading_then_returnsDefaults() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = UserPreferencesRepository(store())

            val prefs = repository.current()

            assertThat(prefs).isEqualTo(UserPreferences())
            assertThat(prefs.themeMode).isEqualTo(ThemeMode.Dark)
            assertThat(prefs.eqBands).hasSize(EqMath.BandFrequencies.size)
        }

    @Test
    fun given_updates_when_reading_then_everyFieldRoundTrips() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = UserPreferencesRepository(store())
            val expected =
                UserPreferences(
                    onboardingDone = true,
                    selectedGenres = setOf("lofi", "jazz"),
                    selectedArtistKeys = setOf("audius:x"),
                    profileName = "Nova",
                    profileAvatarUri = "content://avatar",
                    themeMode = ThemeMode.Light,
                    glassIntensity = 0.25f,
                    dynamicColor = false,
                    reduceMotion = true,
                    crossfadeEnabled = true,
                    crossfadeSeconds = 9,
                    gapless = false,
                    normalizeVolume = true,
                    autoplaySimilar = false,
                    showLyrics = false,
                    monoAudio = true,
                    streamQuality = AudioQuality.Low,
                    downloadQuality = AudioQuality.VeryHigh,
                    cacheLimitMb = 512,
                    eqEnabled = true,
                    eqPreset = EqPreset.Custom,
                    eqBands = listOf(1f, -2f, 0.5f, 3f, -1f, 2.5f),
                    bassDb = 4f,
                    trebleDb = -3f,
                    notifyNewReleases = false,
                )

            repository.update { expected }

            assertThat(repository.current()).isEqualTo(expected)
            repository.update { it.copy(profileAvatarUri = null) }
            assertThat(repository.current().profileAvatarUri).isNull()
        }

    @Test
    fun given_outOfRangeValues_when_written_then_clamped() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = UserPreferencesRepository(store())

            repository.update { it.copy(glassIntensity = 3f, crossfadeSeconds = 40, eqBands = listOf(1f)) }

            val prefs = repository.current()
            assertThat(prefs.glassIntensity).isEqualTo(1f)
            assertThat(prefs.crossfadeSeconds).isEqualTo(UserPreferences.MAX_CROSSFADE_SECONDS)
            assertThat(prefs.eqBands).isEqualTo(EqMath.FlatBands)
        }

    @Test
    fun given_unknownEnumName_when_reading_then_fallsBackToDefault() =
        runTest(UnconfinedTestDispatcher()) {
            val store = store()
            store.edit { it[stringPreferencesKey("themeMode")] = "Neon" }

            assertThat(UserPreferencesRepository(store).current().themeMode).isEqualTo(ThemeMode.Dark)
        }

    @Test
    fun given_onboarding_when_completed_then_flowEmitsSavedChoices() =
        runTest(UnconfinedTestDispatcher()) {
            val repository = UserPreferencesRepository(store())

            repository.preferences.test {
                assertThat(awaitItem().onboardingDone).isFalse()
                repository.completeOnboarding(setOf("ambient"), setOf("jamendo:1"))
                val saved = awaitItem()
                assertThat(saved.onboardingDone).isTrue()
                assertThat(saved.selectedGenres).containsExactly("ambient")
                assertThat(saved.selectedArtistKeys).containsExactly("jamendo:1")
                cancelAndIgnoreRemainingEvents()
            }
        }
}
