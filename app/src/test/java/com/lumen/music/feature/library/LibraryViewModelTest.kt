package com.lumen.music.feature.library

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.LibraryItemsRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeCoverFiles
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val db = inMemoryDatabase(dispatcher)
    private val clock = MutableClock()
    private var ids = 0
    private val library =
        LibraryRepository(
            trackDao = db.trackDao(),
            likeDao = db.likeDao(),
            playlistDao = db.playlistDao(),
            followDao = db.followDao(),
            hiddenTrackDao = db.hiddenTrackDao(),
            clock = clock,
            newId = { "pl-${++ids}" },
        )
    private val collections = SavedCollectionRepository(db.savedCollectionDao(), clock)
    private val preferences = testPreferences()
    private val repository = LibraryItemsRepository(db.libraryDao(), FakeCoverFiles())
    private val apricot = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver")

    @After
    fun tearDown() {
        db.close()
    }

    private fun TestScope.viewModel(): LibraryViewModel {
        val viewModel = LibraryViewModel(repository, library, preferences)
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun given_emptyLibrary_when_opened_then_emptyStateShows() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            assertThat(viewModel.state.value.isEmpty).isFalse()

            advanceUntilIdle()

            assertThat(viewModel.state.value.isEmpty).isTrue()
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isFalse()
        }

    @Test
    fun given_openLibrary_when_likeFollowAndSave_then_itemsAppearImmediately() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            library.like(apricot)
            advanceUntilIdle()
            assertThat(viewModel.state.value.likedCount).isEqualTo(1)
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isTrue()
            assertThat(viewModel.state.value.isEmpty).isFalse()

            library.follow(testArtist(SourceId.AUDIUS, "iona", name = "Iona Veyl"))
            clock.advanceMillis(1_000)
            collections.save(SavedCollection("jamendo:hp", CollectionKind.Album, "Hollow Prism", "Maro Venn", null, SourceId.JAMENDO))
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Hollow Prism", "Iona Veyl").inOrder()

            library.unlike(apricot.key)
            advanceUntilIdle()
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isFalse()
        }

    @Test
    fun given_filters_when_selected_then_toggleAndHideLikedOutsidePlaylists() =
        runTest(dispatcher) {
            library.like(apricot)
            library.createPlaylist("Afterglow Index")
            library.follow(testArtist(SourceId.AUDIUS, "iona", name = "Iona Veyl"))
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.selectFilter(LibraryFilter.Artists)
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Iona Veyl")
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isFalse()

            viewModel.selectFilter(LibraryFilter.Playlists)
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Afterglow Index")
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isTrue()

            viewModel.selectFilter(LibraryFilter.Playlists)
            advanceUntilIdle()
            assertThat(viewModel.state.value.filter).isNull()
            assertThat(viewModel.state.value.items).hasSize(2)
        }

    @Test
    fun given_query_when_searching_then_listFiltersInPlaceAndClosingClears() =
        runTest(dispatcher) {
            library.like(apricot)
            library.createPlaylist("Afterglow Index")
            library.createPlaylist("Low Sun Club")
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.setSearching(true)
            viewModel.setQuery("sun")
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Low Sun Club")
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isFalse()

            viewModel.setQuery("liked")
            advanceUntilIdle()
            assertThat(viewModel.state.value.items).isEmpty()
            assertThat(viewModel.state.value.showLiked("Liked Songs")).isTrue()
            assertThat(viewModel.state.value.isEmpty).isFalse()

            viewModel.setSearching(false)
            advanceUntilIdle()
            assertThat(viewModel.state.value.query).isEmpty()
            assertThat(viewModel.state.value.items).hasSize(2)
        }

    @Test
    fun given_sortAndGrid_when_changed_then_persistedInPreferences() =
        runTest(dispatcher) {
            library.createPlaylist("Low Sun Club")
            clock.advanceMillis(1_000)
            library.createPlaylist("Afterglow Index")
            val viewModel = viewModel()
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Afterglow Index", "Low Sun Club").inOrder()

            viewModel.setSort(LibrarySort.Alphabetical)
            viewModel.toggleGrid()
            advanceUntilIdle()

            assertThat(viewModel.state.value.sort).isEqualTo(LibrarySort.Alphabetical)
            assertThat(viewModel.state.value.grid).isTrue()
            assertThat(preferences.current().librarySort).isEqualTo(LibrarySort.Alphabetical)
            assertThat(preferences.current().libraryGrid).isTrue()
        }

    @Test
    fun given_item_when_pinnedThenRemoved_then_orderAndContentsFollow() =
        runTest(dispatcher) {
            library.createPlaylist("Afterglow Index")
            clock.advanceMillis(1_000)
            library.createPlaylist("Low Sun Club")
            val viewModel = viewModel()
            advanceUntilIdle()
            val afterglow =
                viewModel.state.value.items
                    .first { it.title == "Afterglow Index" }

            viewModel.togglePin(afterglow)
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .first()
                    .title,
            ).isEqualTo("Afterglow Index")
            assertThat(
                viewModel.state.value.items
                    .first()
                    .pinned,
            ).isTrue()

            viewModel.remove(
                viewModel.state.value.items
                    .first(),
            )
            advanceUntilIdle()
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Low Sun Club")
        }

    @Test
    fun given_name_when_playlistCreated_then_keyOfNewLocalPlaylistReturned() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            var created: String? = null

            viewModel.createPlaylist("Aperture Hours") { created = it }
            advanceUntilIdle()

            assertThat(created).isEqualTo("local:pl-1")
            assertThat(library.playlists.first().map { it.title }).containsExactly("Aperture Hours")
            assertThat(
                viewModel.state.value.items
                    .map { it.title },
            ).containsExactly("Aperture Hours")
        }
}
