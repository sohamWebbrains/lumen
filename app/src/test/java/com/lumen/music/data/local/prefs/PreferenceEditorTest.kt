package com.lumen.music.data.local.prefs

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.InMemoryPreferencesStore
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PreferenceEditorTest {
    private val repository = UserPreferencesRepository(InMemoryPreferencesStore())

    @Test
    fun given_drag_when_editedManyTimes_then_neverShowsAnOlderValue() =
        runTest(StandardTestDispatcher()) {
            val editor = PreferenceEditor(repository, this)
            editor.preferences.test {
                assertThat(awaitItem().glassIntensity).isEqualTo(UserPreferences().glassIntensity)
                val steps = listOf(0.7f, 0.75f, 0.8f, 0.85f)
                steps.forEach { step -> editor.edit { it.copy(glassIntensity = step) } }
                runCurrent()

                val shown = cancelAndConsumeRemainingEvents().mapNotNull { (it as? app.cash.turbine.Event.Item)?.value?.glassIntensity }
                assertThat(shown).isInOrder()
                assertThat(shown.last()).isEqualTo(0.85f)
            }
            assertThat(repository.current().glassIntensity).isEqualTo(0.85f)
        }

    @Test
    fun given_savedEdit_when_anotherScreenChangesSettings_then_thatChangeShowsToo() =
        runTest(StandardTestDispatcher()) {
            val editor = PreferenceEditor(repository, this)
            editor.preferences.test {
                awaitItem()
                editor.edit { it.copy(dynamicColor = false) }
                runCurrent()
                repository.update { it.copy(profileName = "Orris") }
                runCurrent()

                val last = expectMostRecentItem()
                assertThat(last.profileName).isEqualTo("Orris")
                assertThat(last.dynamicColor).isFalse()
            }
        }

    @Test
    fun given_nobodyIsWatching_when_edited_then_stillSaved() {
        val scope = TestScope(StandardTestDispatcher())
        scope.runTest {
            PreferenceEditor(repository, this).edit { it.copy(monoAudio = true) }
            runCurrent()

            assertThat(repository.current().monoAudio).isTrue()
        }
    }
}
