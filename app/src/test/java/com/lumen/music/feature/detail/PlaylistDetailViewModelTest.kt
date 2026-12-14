package com.lumen.music.feature.detail

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.DetailHarness.Companion.lofi
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.testPlaylist
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PlaylistDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val harness = DetailHarness(dispatcher)
    private val tracks = List(6) { lofi(SourceId.AUDIUS, "t$it", durationMs = 1_340_000) }

    @After
    fun tearDown() = harness.close()

    private fun viewModel(key: String) =
        PlaylistDetailViewModel(
            savedStateHandle = harness.route(key),
            loader = harness.playlistLoader,
            collections = harness.collections,
            connectivity = harness.connectivity,
            player = harness.player,
            libraryItems = harness.libraryItems,
            downloadRepository = harness.downloads,
        )

    private fun remote(trackCount: Int = tracks.size) =
        testPlaylist(SourceId.AUDIUS, "p1", title = "Afterglow Index", trackCount = trackCount).copy(tracks = tracks)

    @Test
    fun given_remotePlaylist_when_opened_then_loadingThenReadyWithTotalDuration() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            val viewModel = viewModel("audius:p1")
            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Loading)

            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.origin).isEqualTo(PlaylistOrigin.Remote)
            assertThat(detail.title).isEqualTo("Afterglow Index")
            assertThat(detail.tracks).hasSize(6)
            assertThat(detail.canSave).isTrue()
            assertThat(detail.durationMs).isEqualTo(8_040_000)
            assertThat(harness.audius.calls).contains("playlist:p1")
        }

    @Test
    fun given_partiallyLoadedPlaylist_when_opened_then_durationHidden() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote(trackCount = 36))
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.trackCount).isEqualTo(36)
            assertThat(detail.durationMs).isNull()
        }

    @Test
    fun given_missingPlaylist_when_opened_then_notFound() =
        runTest(dispatcher) {
            val viewModel = viewModel("audius:nope")
            advanceUntilIdle()

            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.NotFound)
        }

    @Test
    fun given_sourceDown_when_retried_then_recovers() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            harness.audius.failure = SourceDownException()
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()
            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Failed(offline = false))

            harness.audius.failure = null
            viewModel.retry()
            advanceUntilIdle()

            assertThat(viewModel.state.value.load.content).isNotNull()
        }

    @Test
    fun given_offline_when_reconnected_then_reloads() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            harness.connectivity.isOnline.value = false
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()
            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Failed(offline = true))

            harness.connectivity.isOnline.value = true
            advanceUntilIdle()

            assertThat(
                viewModel.state.value.load.content
                    ?.title,
            ).isEqualTo("Afterglow Index")
        }

    @Test
    fun given_localPlaylist_when_tracksAdded_then_detailUpdatesLive() =
        runTest(dispatcher) {
            val id = harness.library.createPlaylist("Road", tracks = tracks.take(2))
            val viewModel = viewModel(LibraryRepository.localKey(id))
            advanceUntilIdle()
            val detail = viewModel.state.value.load.content!!
            assertThat(detail.origin).isEqualTo(PlaylistOrigin.Local)
            assertThat(detail.canSave).isFalse()
            assertThat(detail.tracks).hasSize(2)

            harness.library.addToPlaylist(id, tracks.drop(2))
            advanceUntilIdle()

            assertThat(
                viewModel.state.value.load.content!!
                    .tracks,
            ).hasSize(6)
            assertThat(harness.audius.calls).isEmpty()
        }

    @Test
    fun given_deletedLocalPlaylist_when_opened_then_notFound() =
        runTest(dispatcher) {
            val viewModel = viewModel(LibraryRepository.localKey("gone"))
            advanceUntilIdle()

            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.NotFound)
        }

    @Test
    fun given_dailyMix_when_opened_then_mixTracksWithMixContext() =
        runTest(dispatcher) {
            harness.audius.tracks = List(30) { lofi(SourceId.AUDIUS, "m$it", artist = "Artist ${it % 6}") }
            val mix = harness.mixes().first()
            val viewModel = viewModel(mix.playlistKey)
            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.origin).isEqualTo(PlaylistOrigin.Mix)
            assertThat(detail.mix?.id).isEqualTo(mix.id)
            assertThat(detail.tracks.map { it.key }).isEqualTo(mix.tracks.map { it.key })
            assertThat(detail.canSave).isFalse()

            viewModel.play()
            harness.idleMain()
            assertThat(harness.currentContext()?.type).isEqualTo(PlaybackContext.TYPE_MIX)
        }

    @Test
    fun given_ready_when_rowThreeTapped_then_playsWholeListFromIndexThree() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()

            viewModel.playFrom(3)
            harness.idleMain()

            assertThat(harness.queueIds()).isEqualTo(tracks.map { it.key.value })
            assertThat(harness.exoPlayer.currentMediaItemIndex).isEqualTo(3)
            assertThat(harness.exoPlayer.shuffleModeEnabled).isFalse()
            val context = harness.currentContext()!!
            assertThat(context.type).isEqualTo(PlaybackContext.TYPE_PLAYLIST)
            assertThat(context.key).isEqualTo("audius:p1")
        }

    @Test
    fun given_ready_when_shuffled_then_shuffleModeOn() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()

            viewModel.shuffle()
            harness.idleMain()

            assertThat(harness.exoPlayer.shuffleModeEnabled).isTrue()
            assertThat(harness.exoPlayer.mediaItemCount).isEqualTo(tracks.size)
        }

    @Test
    fun given_ready_when_addAllToQueue_then_everyTrackQueued() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()

            viewModel.addAllToQueue()
            harness.idleMain()

            assertThat(harness.queueIds()).isEqualTo(tracks.map { it.key.value })
        }

    @Test
    fun given_remote_when_savedToggled_then_persistsAndReflects() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(remote())
            val viewModel = viewModel("audius:p1")
            advanceUntilIdle()

            viewModel.toggleSaved()
            advanceUntilIdle()
            assertThat(viewModel.state.value.saved).isTrue()
            assertThat(
                harness.collections.saved
                    .first()
                    .single()
                    .title,
            ).isEqualTo("Afterglow Index")

            viewModel.toggleSaved()
            advanceUntilIdle()
            assertThat(viewModel.state.value.saved).isFalse()
            assertThat(harness.collections.saved.first()).isEmpty()
        }
}
