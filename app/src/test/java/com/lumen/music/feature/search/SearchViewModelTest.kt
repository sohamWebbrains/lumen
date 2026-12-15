package com.lumen.music.feature.search

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.paging.testing.asSnapshot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.domain.search.TopResult
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.FakeSearchHistoryDao
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val db = inMemoryDatabase(dispatcher)
    private val connectivity = FakeConnectivity()
    private val history = FakeSearchHistoryDao()
    private val clock = MutableClock()
    private val requests = SearchRequests()
    private val exoPlayer: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val mainLooperScope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())

    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks =
                listOf(
                    testTrack(SourceId.AUDIUS, "a1", title = "Mica at Midnight", artist = "Mica Oru").copy(playCount = 900_000),
                    testTrack(SourceId.AUDIUS, "a2", title = "Midnight Filament", artist = "Nella Sora"),
                    testTrack(SourceId.AUDIUS, "a3", title = "Moth Lantern", artist = "Moth Vale"),
                ),
            playlists = listOf(testPlaylist(SourceId.AUDIUS, "p1", title = "Midnight Silicate")),
            filterByQuery = true,
        )
    private val jamendo =
        FakeMusicSource(
            SourceId.JAMENDO,
            tracks =
                listOf(
                    testTrack(SourceId.JAMENDO, "j1", title = "Midnight", artist = "Senn Tavi"),
                    testTrack(SourceId.JAMENDO, "j2", title = "Mica Glass", artist = "Mica Oru"),
                ),
            filterByQuery = true,
        )

    private val search =
        SearchRepository(MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)), history, connectivity, clock)
    private val library =
        LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), MutableClock())
    private val preferences = testPreferences(UserPreferences(onboardingDone = true, selectedGenres = setOf("lofi", "ambient")))

    @After
    fun tearDown() {
        mainLooperScope.cancel()
        exoPlayer.release()
        db.close()
    }

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        SearchViewModel(
            search = search,
            genres = GenreCatalog(),
            library = library,
            preferences = preferences,
            connectivity = connectivity,
            player = PlayerController({ exoPlayer }, mainLooperScope, PlaybackEvents()),
            requests = requests,
            savedState = savedState,
        )

    private fun TestScope.typeAndSettle(
        viewModel: SearchViewModel,
        query: String,
    ) {
        viewModel.onQueryChange(query)
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
        runCurrent()
    }

    @Test
    fun given_searchOpen_when_processDies_then_queryTabAndResultsComeBack() =
        runTest(dispatcher) {
            val savedState = SavedStateHandle()
            val before = viewModel(savedState)
            typeAndSettle(before, "midnight")
            before.selectTab(SearchTab.Playlists)
            runCurrent()

            val restored = viewModel(SavedStateHandle(savedState.keys().associateWith { savedState.get<Any>(it) }))
            advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 1)
            runCurrent()

            val state = restored.state.value
            assertThat(state.query).isEqualTo("midnight")
            assertThat(state.active).isTrue()
            assertThat(state.tab).isEqualTo(SearchTab.Playlists)
            assertThat(state.top).isInstanceOf(TopState.Ready::class.java)
        }

    @Test
    fun given_searchRunning_when_connectionFlapsAndItFails_then_searchesAgainByItself() =
        runTest(dispatcher) {
            val sources = listOf(audius, jamendo)
            sources.forEach {
                it.failure = SourceDownException()
                it.searchDelayMs = SLOW_MS
            }
            val viewModel = viewModel()
            runCurrent()
            typeAndSettle(viewModel, "midnight")
            connectivity.isOnline.value = false
            runCurrent()
            connectivity.isOnline.value = true
            runCurrent()

            advanceTimeBy(SLOW_MS)
            runCurrent()
            sources.forEach { it.failure = null }
            advanceUntilIdle()

            assertThat(viewModel.state.value.top).isInstanceOf(TopState.Ready::class.java)
        }

    @Test
    fun given_typing_when_debounceNotElapsed_then_noSearchYet() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onQueryChange("midnight")
            advanceTimeBy(SearchViewModel.DEBOUNCE_MS - 1)
            runCurrent()

            assertThat(audius.queries).isEmpty()
            assertThat(viewModel.state.value.active).isTrue()
            assertThat(viewModel.state.value.top).isEqualTo(TopState.Idle)

            advanceTimeBy(2)
            runCurrent()

            assertThat(audius.queries).containsExactly("midnight")
            assertThat(viewModel.state.value.top).isInstanceOf(TopState.Ready::class.java)
        }

    @Test
    fun given_fastTyping_when_settled_then_onlyLastQueryIsSearched() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()

            listOf("mi", "mid", "midn", "midnight").forEach { partial ->
                viewModel.onQueryChange(partial)
                advanceTimeBy(KEYSTROKE_MS)
            }
            advanceUntilIdle()

            assertThat(audius.queries).containsExactly("midnight")
            assertThat(jamendo.queries).containsExactly("midnight")
            assertThat(viewModel.state.value.submittedQuery).isEqualTo("midnight")
        }

    @Test
    fun given_slowSearchInFlight_when_queryChanges_then_previousIsCancelledAndNeverShown() =
        runTest(dispatcher) {
            audius.searchDelayMs = SLOW_MS
            jamendo.searchDelayMs = SLOW_MS
            val viewModel = viewModel()
            val readyQueries = mutableListOf<String>()
            backgroundScope.launch {
                viewModel.state.collect { state -> (state.top as? TopState.Ready)?.let { readyQueries += it.results.query } }
            }
            runCurrent()

            typeAndSettle(viewModel, "midnight")
            advanceTimeBy(SLOW_MS / 2)
            assertThat(viewModel.state.value.top).isEqualTo(TopState.Loading)
            typeAndSettle(viewModel, "moth")
            advanceUntilIdle()

            assertThat(audius.queries).containsExactly("midnight", "moth").inOrder()
            assertThat(audius.calls.count { it == "search:0" }).isEqualTo(1)
            assertThat(readyQueries.distinct()).containsExactly("moth")
            val results = (viewModel.state.value.top as TopState.Ready).results
            assertThat(results.songs.map { it.title }).containsExactly("Moth Lantern")
        }

    @Test
    fun given_results_when_ranked_then_exactThenPrefixThenContains() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()

            typeAndSettle(viewModel, "midnight")

            val results = (viewModel.state.value.top as TopState.Ready).results
            assertThat(results.songs.map { it.title }).containsExactly("Midnight", "Midnight Filament", "Mica at Midnight").inOrder()
            assertThat((results.top as TopResult.Song).track.title).isEqualTo("Midnight")
            assertThat(results.playlists.map { it.title }).containsExactly("Midnight Silicate")
        }

    @Test
    fun given_results_when_songTapped_then_itPlaysWithResultsAsQueueAndQuerySaved() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()
            typeAndSettle(viewModel, "midnight")
            assertThat(history.queries).isEmpty()

            viewModel.playTopSong(1)
            runCurrent()
            shadowOf(Looper.getMainLooper()).idle()

            val songs = (viewModel.state.value.top as TopState.Ready).results.songs
            assertThat(exoPlayer.mediaItemCount).isEqualTo(songs.size)
            assertThat(exoPlayer.currentMediaItem?.mediaId).isEqualTo(songs[1].key.value)
            assertThat(history.queries).containsExactly("midnight")
            assertThat(viewModel.state.value.recent).containsExactly("midnight")
        }

    @Test
    fun given_noMatches_when_searched_then_emptyStateWithSuggestions() =
        runTest(dispatcher) {
            search.saveQuery("Iona Veyl")
            val viewModel = viewModel()
            runCurrent()

            typeAndSettle(viewModel, "xyz")
            advanceUntilIdle()

            val empty = viewModel.state.value.top as TopState.Empty
            val genres = GenreCatalog()
            assertThat(empty.query).isEqualTo("xyz")
            assertThat(empty.suggestions)
                .containsExactly(
                    SearchSuggestion.Text("Iona Veyl"),
                    SearchSuggestion.GenrePage(genres.byId("lofi")!!),
                    SearchSuggestion.GenreName(genres.byId("ambient")!!),
                ).inOrder()
            assertThat(viewModel.state.value.showTabs).isFalse()
        }

    @Test
    fun given_offline_when_searching_then_offlineUntilConnectionReturns() =
        runTest(dispatcher) {
            connectivity.isOnline.value = false
            val viewModel = viewModel()
            runCurrent()

            typeAndSettle(viewModel, "midnight")
            assertThat(viewModel.state.value.top).isEqualTo(TopState.Offline)
            assertThat(audius.queries).isEmpty()

            connectivity.isOnline.value = true
            advanceUntilIdle()

            assertThat(viewModel.state.value.top).isInstanceOf(TopState.Ready::class.java)
        }

    @Test
    fun given_bothSourcesDown_when_retried_then_recovers() =
        runTest(dispatcher) {
            audius.failure = SourceDownException()
            jamendo.failure = SourceDownException()
            val viewModel = viewModel()
            runCurrent()

            typeAndSettle(viewModel, "midnight")
            assertThat(viewModel.state.value.top).isEqualTo(TopState.Failed)

            audius.failure = null
            jamendo.failure = null
            viewModel.retry()
            advanceUntilIdle()

            assertThat(viewModel.state.value.top).isInstanceOf(TopState.Ready::class.java)
        }

    @Test
    fun given_results_when_queryCleared_then_browseReturnsImmediately() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()
            typeAndSettle(viewModel, "midnight")
            viewModel.selectTab(SearchTab.Songs)

            viewModel.onQueryChange("")

            val state = viewModel.state.value
            assertThat(state.top).isEqualTo(TopState.Idle)
            assertThat(state.showResults).isFalse()
            assertThat(state.tab).isEqualTo(SearchTab.Top)
        }

    @Test
    fun given_oneCharacter_when_settled_then_noSearchRuns() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onQueryChange("m")
            advanceUntilIdle()

            assertThat(audius.queries).isEmpty()
            assertThat(viewModel.state.value.showResults).isFalse()
        }

    @Test
    fun given_exit_when_tapped_then_collapsesBackToBrowse() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()
            typeAndSettle(viewModel, "midnight")

            viewModel.exitResults()

            assertThat(viewModel.state.value.active).isFalse()
            assertThat(viewModel.state.value.query).isEmpty()
        }

    @Test
    fun given_recentSearch_when_removed_then_disappears() =
        runTest(dispatcher) {
            search.saveQuery("midnight")
            clock.advanceMillis(1)
            search.saveQuery("moth")
            val viewModel = viewModel()
            runCurrent()
            assertThat(viewModel.state.value.recent).containsExactly("moth", "midnight").inOrder()

            viewModel.removeRecent("moth")
            runCurrent()

            assertThat(viewModel.state.value.recent).containsExactly("midnight")
        }

    @Test
    fun given_genreSeeAll_when_requested_then_searchOpensOnThatTab() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()

            requests.submit(SearchRequest("Midnight", SearchTab.Playlists))
            advanceUntilIdle()

            val state = viewModel.state.value
            assertThat(state.query).isEqualTo("Midnight")
            assertThat(state.tab).isEqualTo(SearchTab.Playlists)
            assertThat(state.active).isTrue()
            assertThat(state.submittedQuery).isEqualTo("Midnight")
            assertThat(requests.requests.value).isNull()
        }

    @Test
    fun given_submittedQuery_when_songsPaged_then_bothSourcesInterleave() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            runCurrent()
            typeAndSettle(viewModel, "mi")

            val songs = viewModel.songs.asSnapshot()

            assertThat(songs.map { it.key.rawId }).containsExactly("a1", "j1", "a2", "j2").inOrder()
        }

    private companion object {
        const val KEYSTROKE_MS = 120L
        const val SLOW_MS = 1_000L
    }
}
