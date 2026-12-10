package com.lumen.music.feature.onboarding

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class OnboardingGenresViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun given_catalog_when_opened_then_showsTwelveGenresWithNoneSelected() =
        runTest {
            val viewModel = OnboardingGenresViewModel(testPreferences(), GenreCatalog())

            val state = viewModel.state.value
            assertThat(state.genres.map { it.title })
                .containsExactly(
                    "Lo-fi",
                    "Electronic",
                    "Hip-Hop",
                    "Ambient",
                    "Indie",
                    "Jazz",
                    "Acoustic",
                    "House",
                    "R&B",
                    "Cinematic",
                    "World",
                    "Chill",
                ).inOrder()
            assertThat(state.selected).isEmpty()
            assertThat(state.canContinue).isFalse()
        }

    @Test
    fun given_genre_when_toggledTwice_then_selectionFlipsBack() =
        runTest {
            val viewModel = OnboardingGenresViewModel(testPreferences(), GenreCatalog())

            viewModel.toggle("lofi")
            viewModel.toggle("jazz")
            assertThat(viewModel.state.value.selected).containsExactly("lofi", "jazz")
            assertThat(viewModel.state.value.selectedCount).isEqualTo(2)
            assertThat(viewModel.state.value.canContinue).isTrue()

            viewModel.toggle("lofi")
            assertThat(viewModel.state.value.selected).containsExactly("jazz")
        }

    @Test
    fun given_noSelection_when_continuePressed_then_nothingIsSavedOrEmitted() =
        runTest {
            val preferences = testPreferences()
            val viewModel = OnboardingGenresViewModel(preferences, GenreCatalog())

            viewModel.events.test {
                viewModel.onContinue()
                expectNoEvents()
            }
            assertThat(preferences.current().selectedGenres).isEmpty()
        }

    @Test
    fun given_selection_when_continuePressed_then_genresPersistAndNextEmits() =
        runTest {
            val preferences = testPreferences()
            val viewModel = OnboardingGenresViewModel(preferences, GenreCatalog())
            viewModel.toggle("ambient")
            viewModel.toggle("lofi")

            viewModel.events.test {
                viewModel.onContinue()
                assertThat(awaitItem()).isEqualTo(OnboardingEvent.Next)
            }
            assertThat(preferences.current().selectedGenres).containsExactly("ambient", "lofi")
            assertThat(preferences.current().onboardingDone).isFalse()
        }

    @Test
    fun given_savedGenres_when_reopened_then_selectionIsRestoredAndUnknownIdsDropped() =
        runTest {
            val preferences = testPreferences(UserPreferences(selectedGenres = setOf("jazz", "polka")))

            val viewModel = OnboardingGenresViewModel(preferences, GenreCatalog())

            assertThat(viewModel.state.value.selected).containsExactly("jazz")
        }
}
