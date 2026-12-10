package com.lumen.music.feature.onboarding

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class OnboardingArtistsViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private val connectivity = FakeConnectivity()
    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            artists = listOf(testArtist(SourceId.AUDIUS, "iona", "Iona Veyl"), testArtist(SourceId.AUDIUS, "maro", "Maro Venn")),
        )
    private val jamendo =
        FakeMusicSource(
            SourceId.JAMENDO,
            artists = listOf(testArtist(SourceId.JAMENDO, "iona-j", "Iona Véyl"), testArtist(SourceId.JAMENDO, "orris", "Orris Fern")),
        )
    private val registry = MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false))
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), connectivity, clock)
    private val library =
        LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)

    @After
    fun tearDown() {
        db.close()
    }

    private fun viewModel(preferences: UserPreferencesRepository = testPreferences(UserPreferences(selectedGenres = setOf("lofi")))) =
        OnboardingArtistsViewModel(preferences, catalog, library, GenreCatalog())

    @Test
    fun given_selectedGenres_when_opened_then_mergesSourcesAndDropsDuplicateNames() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel()

            val state = viewModel.state.value
            assertThat(state.loading).isFalse()
            assertThat(state.error).isNull()
            assertThat(state.artists.map { it.name }).containsExactly("Iona Veyl", "Maro Venn", "Orris Fern").inOrder()
            assertThat(audius.calls).containsExactly("popularArtists:lofi")
            assertThat(jamendo.calls).containsExactly("popularArtists:lofi")
        }

    @Test
    fun given_query_when_typing_then_searchWaitsForDebounce() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel()
            audius.calls.clear()

            viewModel.onQueryChange("io")
            viewModel.onQueryChange("iona")
            assertThat(viewModel.state.value.query).isEqualTo("iona")
            advanceTimeBy(OnboardingArtistsViewModel.SEARCH_DEBOUNCE_MS - 1)
            runCurrent()
            assertThat(audius.calls).isEmpty()

            advanceTimeBy(2)
            runCurrent()
            assertThat(audius.calls).containsExactly("searchArtists:0")
            assertThat(
                viewModel.state.value.artists
                    .map { it.name },
            ).containsExactly("Iona Veyl", "Maro Venn", "Orris Fern").inOrder()
        }

    @Test
    fun given_searchCleared_when_queryEmpty_then_popularComesFromCache() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel()
            viewModel.onQueryChange("maro")
            advanceTimeBy(OnboardingArtistsViewModel.SEARCH_DEBOUNCE_MS + 1)
            runCurrent()
            audius.calls.clear()

            viewModel.onQueryChange("")
            runCurrent()

            assertThat(audius.calls).isEmpty()
            assertThat(viewModel.state.value.artists).hasSize(3)
        }

    @Test
    fun given_bothSourcesDown_when_loading_then_errorAndRetryRecovers() =
        runTest(mainRule.dispatcher) {
            audius.failure = SourceDownException()
            jamendo.failure = SourceDownException()
            val viewModel = viewModel()

            assertThat(viewModel.state.value.error).isEqualTo(ArtistsError.Failed)
            assertThat(viewModel.state.value.artists).isEmpty()

            audius.failure = null
            viewModel.retry()

            assertThat(viewModel.state.value.error).isNull()
            assertThat(
                viewModel.state.value.artists
                    .map { it.name },
            ).containsExactly("Iona Veyl", "Maro Venn").inOrder()
        }

    @Test
    fun given_offline_when_loading_then_offlineError() =
        runTest(mainRule.dispatcher) {
            connectivity.isOnline.value = false

            val viewModel = viewModel()

            assertThat(viewModel.state.value.error).isEqualTo(ArtistsError.Offline)
        }

    @Test
    fun given_selection_when_done_then_followsArtistsAndFinishesOnboarding() =
        runTest(mainRule.dispatcher) {
            val preferences = testPreferences(UserPreferences(selectedGenres = setOf("lofi")))
            val viewModel = viewModel(preferences)
            val artists = viewModel.state.value.artists
            viewModel.toggle(artists[0])
            viewModel.toggle(artists[2])
            viewModel.toggle(artists[1])
            viewModel.toggle(artists[1])
            assertThat(viewModel.state.value.selectedCount).isEqualTo(2)

            viewModel.events.test {
                viewModel.onDone()
                assertThat(awaitItem()).isEqualTo(OnboardingEvent.Finished)
            }

            val prefs = preferences.current()
            assertThat(prefs.onboardingDone).isTrue()
            assertThat(prefs.selectedGenres).containsExactly("lofi")
            assertThat(prefs.selectedArtistKeys).containsExactly(artists[0].key, artists[2].key)
            assertThat(library.followedArtists.first().map { it.name }).containsExactly("Iona Veyl", "Orris Fern")
        }

    @Test
    fun given_noSelection_when_skipped_then_onboardingStillCompletes() =
        runTest(mainRule.dispatcher) {
            val preferences = testPreferences(UserPreferences(selectedGenres = setOf("lofi")))
            val viewModel = viewModel(preferences)

            viewModel.events.test {
                viewModel.onDone()
                assertThat(awaitItem()).isEqualTo(OnboardingEvent.Finished)
            }

            assertThat(preferences.current().onboardingDone).isTrue()
            assertThat(library.followedArtists.first()).isEmpty()
        }
}
