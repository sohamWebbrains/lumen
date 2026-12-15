package com.lumen.music.feature.genre

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.search.SearchRequest
import com.lumen.music.feature.search.SearchRequests
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class GenreViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val db = inMemoryDatabase(dispatcher)
    private val connectivity = FakeConnectivity()
    private val requests = SearchRequests()
    private val exoPlayer: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val mainLooperScope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())

    private fun lofi(
        source: SourceId,
        id: String,
        artist: String,
    ): Track = testTrack(source, id, title = "Lo-fi $id", artist = artist, genre = "Lo-fi")

    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks =
                List(8) { lofi(SourceId.AUDIUS, "a$it", artist = "Audius artist ${it % 3}") } +
                    testTrack(SourceId.AUDIUS, "jazz", genre = "Jazz"),
            artists = List(3) { testArtist(SourceId.AUDIUS, "artist-Audius artist $it", name = "Audius artist $it") },
            playlists =
                listOf(
                    testPlaylist(SourceId.AUDIUS, "p1", title = "Low Sun Club", trackCount = 32),
                    testPlaylist(SourceId.AUDIUS, "empty", title = "Empty one", trackCount = 0),
                ),
        )
    private val jamendo =
        FakeMusicSource(
            SourceId.JAMENDO,
            tracks = List(6) { lofi(SourceId.JAMENDO, "j$it", artist = "Jamendo artist $it") },
            playlists = listOf(testPlaylist(SourceId.JAMENDO, "p2", title = "Dune Register", trackCount = 0)),
        )

    private val catalog =
        CatalogRepository(
            MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)),
            db.trackDao(),
            db.hiddenTrackDao(),
            connectivity,
            MutableClock(),
        )
    private val library =
        LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), MutableClock())

    @After
    fun tearDown() {
        mainLooperScope.cancel()
        exoPlayer.release()
        db.close()
    }

    private fun viewModel(id: String = "lofi") =
        GenreViewModel(
            savedStateHandle = SavedStateHandle(mapOf("id" to id)),
            genres = GenreCatalog(),
            catalog = catalog,
            library = library,
            connectivity = connectivity,
            player = PlayerController({ exoPlayer }, mainLooperScope, PlaybackEvents()),
            requests = requests,
        )

    private fun TestScope.flap() {
        repeat(3) {
            connectivity.isOnline.value = false
            runCurrent()
            connectivity.isOnline.value = true
            runCurrent()
        }
    }

    private fun trackRequests(): Int = audius.calls.count { it == "trendingByGenre:lofi" }

    @Test
    fun given_loadRunning_when_connectionFlaps_then_noDuplicateRequests() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            listOf(audius, jamendo).forEach { it.genreGate = gate }
            val viewModel = viewModel()
            runCurrent()

            flap()
            gate.complete(Unit)
            advanceUntilIdle()

            assertThat(trackRequests()).isEqualTo(1)
            assertThat(viewModel.state.value.tracks.items).isNotEmpty()
        }

    @Test
    fun given_loadThatFailsAfterAFlap_when_backOnline_then_reloadsOnceWithoutATap() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            listOf(audius, jamendo).forEach {
                it.genreGate = gate
                it.failingCalls = setOf("trendingByGenre:")
            }
            val viewModel = viewModel()
            runCurrent()

            flap()
            listOf(audius, jamendo).forEach { it.failingCalls = emptySet() }
            gate.complete(Unit)
            advanceUntilIdle()

            assertThat(trackRequests()).isEqualTo(2)
            assertThat(viewModel.state.value.tracks.items).isNotEmpty()
        }

    @Test
    fun given_lofi_when_opened_then_sectionsLoadFromBothSources() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertThat(state.genre?.id).isEqualTo("lofi")
            assertThat(state.tracks.items).hasSize(GenreViewModel.TOP_TRACKS)
            assertThat(state.tracks.items.all { it.genre == "Lo-fi" }).isTrue()
            assertThat(
                state.tracks.items
                    .map { it.source }
                    .toSet(),
            ).containsExactly(SourceId.AUDIUS, SourceId.JAMENDO)
            assertThat(state.playlists.items.map { it.title }).containsExactly("Low Sun Club", "Dune Register").inOrder()
            assertThat(audius.calls).contains("trendingByGenre:lofi")
            assertThat(audius.calls).contains("searchPlaylists:0")
        }

    @Test
    fun given_topTracks_when_loaded_then_artistsAreUniqueWithFetchedAvatars() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            val artists = viewModel.state.value.artists.items
            assertThat(artists.map { it.key }).containsNoDuplicates()
            assertThat(artists.size).isAtMost(GenreViewModel.ARTISTS)
            val fetched = artists.first { it.name == "Audius artist 0" }
            assertThat(fetched.avatarUrl).isEqualTo("https://img/artist-Audius artist 0")
            val fallback = artists.first { it.name.startsWith("Jamendo") }
            assertThat(fallback.avatarUrl).isEqualTo("https://img/j0/s")
        }

    @Test
    fun given_oneSourceDown_when_opened_then_otherSourceStillFills() =
        runTest(dispatcher) {
            jamendo.failure = SourceDownException()
            val viewModel = viewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertThat(
                state.tracks.items
                    .map { it.source }
                    .toSet(),
            ).containsExactly(SourceId.AUDIUS)
            assertThat(state.playlists.items.map { it.title }).containsExactly("Low Sun Club")
        }

    @Test
    fun given_everySourceDown_when_retried_then_sectionsRecover() =
        runTest(dispatcher) {
            audius.failure = SourceDownException()
            jamendo.failure = SourceDownException()
            val viewModel = viewModel()
            advanceUntilIdle()
            assertThat(viewModel.state.value.tracks).isEqualTo(SectionState.Failed)
            assertThat(viewModel.state.value.artists).isEqualTo(SectionState.Failed)
            assertThat(viewModel.state.value.playlists).isEqualTo(SectionState.Failed)

            audius.failure = null
            jamendo.failure = null
            viewModel.retry(GenreSection.Tracks)
            viewModel.retry(GenreSection.Playlists)
            advanceUntilIdle()

            assertThat(viewModel.state.value.tracks.items).isNotEmpty()
            assertThat(viewModel.state.value.artists.items).isNotEmpty()
            assertThat(viewModel.state.value.playlists.items).isNotEmpty()
        }

    @Test
    fun given_artist_when_followToggled_then_followsAndUnfollows() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()
            val artist =
                viewModel.state.value.artists.items
                    .first()

            viewModel.toggleFollow(artist)
            advanceUntilIdle()
            assertThat(viewModel.state.value.following).containsExactly(artist.key)

            viewModel.toggleFollow(artist)
            advanceUntilIdle()
            assertThat(viewModel.state.value.following).isEmpty()
        }

    @Test
    fun given_topTracks_when_trackTapped_then_playsTheListFromThatTrack() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()
            val tracks = viewModel.state.value.tracks.items

            viewModel.playTrack(3)
            shadowOf(Looper.getMainLooper()).idle()

            assertThat(exoPlayer.mediaItemCount).isEqualTo(tracks.size)
            assertThat(exoPlayer.currentMediaItem?.mediaId).isEqualTo(tracks[3].key.value)
        }

    @Test
    fun given_seeAll_when_tapped_then_searchRequestCarriesGenreAndTab() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.seeAll(SearchTab.Artists)

            assertThat(requests.requests.value).isEqualTo(SearchRequest("Lo-fi", SearchTab.Artists))
        }

    @Test
    fun given_unknownGenre_when_opened_then_noNetworkCalls() =
        runTest(dispatcher) {
            val viewModel = viewModel("polka")
            advanceUntilIdle()

            assertThat(viewModel.state.value.genre).isNull()
            assertThat(audius.calls + jamendo.calls).isEmpty()
        }

    @Test
    fun given_offline_when_opened_then_emptyUntilReconnectReloads() =
        runTest(dispatcher) {
            connectivity.isOnline.value = false
            val viewModel = viewModel()
            advanceUntilIdle()
            assertThat(viewModel.state.value.offline).isTrue()
            assertThat(viewModel.state.value.isEmpty).isTrue()

            connectivity.isOnline.value = true
            advanceUntilIdle()

            assertThat(viewModel.state.value.offline).isFalse()
            assertThat(viewModel.state.value.tracks.items).isNotEmpty()
            assertThat(viewModel.state.value.playlists.items).isNotEmpty()
        }
}
