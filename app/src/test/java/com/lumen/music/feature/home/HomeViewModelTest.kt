package com.lumen.music.feature.home

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.ChartsRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.HomeSnapshot
import com.lumen.music.data.repository.HomeSnapshotStore
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.PlayContext
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.BuildMixesUseCase
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Instant

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val db = inMemoryDatabase()
    private val clock = MutableClock(Instant.parse("2026-12-10T19:30:00Z"))
    private val connectivity = FakeConnectivity()
    private val player: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()

    private fun tracks(
        source: SourceId,
        genre: String,
        count: Int,
    ): List<Track> = List(count) { testTrack(source, "$genre-$it", title = "$genre $it", artist = "$genre artist $it", genre = genre) }

    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks = tracks(SourceId.AUDIUS, "Lo-fi", 12) + tracks(SourceId.AUDIUS, "Ambient", 12),
            artists = List(3) { testArtist(SourceId.AUDIUS, "artist-Lo-fi artist $it", "Lo-fi artist $it") },
            fresh = tracks(SourceId.AUDIUS, "Jazz", 6),
        )
    private val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = tracks(SourceId.JAMENDO, "Jazz", 10))
    private val registry = MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false))
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), connectivity, clock)
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)
    private val library = LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    private val mixRepository = MixRepository(db.mixCacheDao(), db.trackDao(), clock)
    private val preferences = testPreferences(UserPreferences(onboardingDone = true, selectedGenres = setOf("lofi", "ambient", "jazz")))
    private val genres = GenreCatalog()
    private val buildMixes = BuildMixesUseCase(catalog, history, library, mixRepository, preferences, genres, connectivity, clock)

    private val mainLooperScope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())

    @After
    fun tearDown() {
        mainLooperScope.cancel()
        player.release()
        db.close()
    }

    private fun viewModel(snapshots: HomeSnapshotStore = HomeSnapshotStore.None): HomeViewModel =
        HomeViewModel(
            buildMixes = buildMixes,
            catalog = catalog,
            charts = ChartsRepository(catalog, db.chartCacheDao(), clock) { "US" },
            history = history,
            library = library,
            preferences = preferences,
            genres = genres,
            notifications = db.notificationDao(),
            connectivity = connectivity,
            player = PlayerController({ player }, mainLooperScope, PlaybackEvents()),
            clock = clock,
            avatars = ArtistAvatars(catalog, connectivity),
            snapshots = snapshots,
        )

    private suspend fun HomeViewModel.awaitState(predicate: (HomeUiState) -> Boolean): HomeUiState =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    private fun HomeUiState.settled() =
        mixes is SectionState.Ready && trending !is SectionState.Loading && fresh !is SectionState.Loading &&
            shortcuts is SectionState.Ready

    @Test
    fun given_evening_when_opened_then_everySectionLoadsAndGreetingMatchesClock() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val state = viewModel().awaitState { it.settled() }

            assertThat(state.greeting).isEqualTo(Greeting.Evening)
            assertThat(state.trending.items).hasSize(HomeViewModel.TRENDING_LIMIT)
            assertThat(
                state.trending.items
                    .first()
                    .title,
            ).isEqualTo("Lo-fi 0")
            assertThat(state.fresh.items).hasSize(6)
            assertThat(state.mixes.items.map { it.id }).contains("daily-1")
            assertThat(state.shortcuts.items).hasSize(minOf(HomeViewModel.SHORTCUT_COUNT, state.mixes.items.size))
            assertThat(state.shortcuts.items.all { it.kind == ShortcutKind.Mix }).isTrue()
            assertThat(state.visibleSections)
                .containsExactly(HomeSection.Shortcuts, HomeSection.MadeForYou, HomeSection.Trending, HomeSection.FreshReleases)
                .inOrder()
        }

    @Test
    fun given_trendingDownOnBothSources_when_opened_then_onlyTrendingFails() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            audius.failingCalls = setOf("trending:")
            jamendo.failingCalls = setOf("trending:")

            val state = viewModel().awaitState { it.settled() }

            assertThat(state.trending).isEqualTo(SectionState.Failed)
            assertThat(state.fresh.items).isNotEmpty()
            assertThat(state.mixes.items).isNotEmpty()
            assertThat(state.isVisible(HomeSection.Trending)).isTrue()
        }

    @Test
    fun given_failedSection_when_retried_then_recovers() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            audius.failingCalls = setOf("trending:")
            jamendo.failingCalls = setOf("trending:")
            val viewModel = viewModel()
            viewModel.awaitState { it.trending == SectionState.Failed }
            audius.failingCalls = emptySet()

            viewModel.retry(HomeSection.Trending)

            assertThat(viewModel.awaitState { it.trending is SectionState.Ready }.trending.items).isNotEmpty()
        }

    @Test
    fun given_filters_when_selected_then_matchingSectionsOnly() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val viewModel = viewModel()
            viewModel.awaitState { it.settled() }

            viewModel.setFilter(HomeFilter.Music)
            assertThat(viewModel.state.value.visibleSections).containsExactly(HomeSection.Trending, HomeSection.FreshReleases).inOrder()
            viewModel.setFilter(HomeFilter.Mixes)
            assertThat(viewModel.state.value.visibleSections).containsExactly(HomeSection.MadeForYou)
            viewModel.setFilter(HomeFilter.New)
            assertThat(viewModel.state.value.visibleSections).containsExactly(HomeSection.FreshReleases, HomeSection.NewForYou).inOrder()
        }

    @Test
    fun given_offlineWithCachedMixes_when_opened_then_bannerAndCatalogSectionsHidden() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            buildMixes()
            connectivity.isOnline.value = false

            val state = viewModel().awaitState { it.settled() }

            assertThat(state.offline).isTrue()
            assertThat(state.mixes.items).isNotEmpty()
            assertThat(state.visibleSections).containsExactly(HomeSection.Shortcuts, HomeSection.MadeForYou).inOrder()
        }

    @Test
    fun given_offline_when_connectionReturns_then_missingSectionsReload() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            connectivity.isOnline.value = false
            val viewModel = viewModel()
            viewModel.awaitState { it.settled() }

            connectivity.isOnline.value = true

            val state = viewModel.awaitState { it.trending.items.isNotEmpty() && it.fresh.items.isNotEmpty() }
            assertThat(state.offline).isFalse()
        }

    @Test
    fun given_history_when_opened_then_recentContextsAndArtistsComeFirst() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val played = audius.tracks.take(2)
            played.forEachIndexed { index, track ->
                history.recordPlay(track, clock.millis() - 10_000 + index, 30_000, true, PlayContext(PlaybackContext.TYPE_LIKED, "liked"))
            }

            val state =
                viewModel().awaitState {
                    it.settled() && it.recentArtists.items.size == 2 &&
                        it.shortcuts.items
                            .firstOrNull()
                            ?.kind == ShortcutKind.Liked
                }

            assertThat(
                state.shortcuts.items
                    .first()
                    .target,
            ).isEqualTo(ContentTarget.Liked)
            assertThat(state.recentArtists.items.map { it.name }).containsExactly("Lo-fi artist 1", "Lo-fi artist 0").inOrder()
            assertThat(state.visibleSections).contains(HomeSection.RecentlyPlayed)
        }

    @Test
    fun given_trendingLoaded_when_cardTapped_then_playsFromTrendingContext() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val viewModel = viewModel()
            val trending = viewModel.awaitState { it.trending.items.isNotEmpty() }.trending.items

            viewModel.playTrending(2)
            shadowOf(Looper.getMainLooper()).idle()

            assertThat(player.mediaItemCount).isEqualTo(trending.size)
            assertThat(player.currentMediaItemIndex).isEqualTo(2)
            assertThat(player.currentMediaItem?.mediaId).isEqualTo(trending[2].key.value)
        }

    private class MemorySnapshots(
        var saved: HomeSnapshot?,
    ) : HomeSnapshotStore {
        override suspend fun load(): HomeSnapshot? = saved

        override suspend fun save(snapshot: HomeSnapshot) {
            saved = snapshot
        }
    }

    @Test
    fun given_savedHome_when_openedOffline_then_savedContentShowsAndIsReplacedOnline() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val saved = testTrack(SourceId.AUDIUS, "saved", title = "Saved song", artist = "Saved artist")
            connectivity.isOnline.value = false
            val viewModel = viewModel(MemorySnapshots(HomeSnapshot(trending = listOf(saved))))

            assertThat(viewModel.awaitState { it.trending.items.isNotEmpty() }.trending.items).containsExactly(saved)

            connectivity.isOnline.value = true
            val fresh = viewModel.awaitState { state -> state.trending.items.any { it.title == "Lo-fi 0" } }
            assertThat(fresh.trending.items).doesNotContain(saved)
        }

    @Test
    fun given_homeLoaded_when_settled_then_itIsSavedForNextTime() =
        runTest(StandardTestDispatcher(mainRule.dispatcher.scheduler)) {
            val snapshots = MemorySnapshots(null)

            viewModel(snapshots).awaitState { it.settled() }

            withContext(Dispatchers.Default) {
                withTimeout(TIMEOUT_MS) { while (snapshots.saved?.trending.isNullOrEmpty()) kotlinx.coroutines.delay(20) }
            }
            assertThat(snapshots.saved?.trending).hasSize(HomeViewModel.TRENDING_LIMIT)
        }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
