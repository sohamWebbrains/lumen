package com.lumen.music.feature.downloads

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.StorageReader
import com.lumen.music.data.local.StorageUsage
import com.lumen.music.data.network.OfflineException
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.AlbumDetailViewModel
import com.lumen.music.feature.detail.DetailHarness
import com.lumen.music.feature.detail.DetailLoad
import com.lumen.music.feature.detail.PlaylistDetailViewModel
import com.lumen.music.feature.detail.content
import com.lumen.music.feature.library.LikedSongsViewModel
import com.lumen.music.feature.settings.AudioQualityStorageViewModel
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testAlbum
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DownloadViewModelsTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val harness = DetailHarness(dispatcher)
    private val engine = harness.downloadEngine
    private val preferences = testPreferences()
    private val tracks = List(3) { testTrack(SourceId.AUDIUS, "t$it") }
    private val storage =
        object : StorageReader {
            var cache = 640L
            var measured = 0

            override suspend fun downloads(): StorageUsage = StorageUsage(2_400L + measured++, 64_000L)

            override suspend fun cacheBytes(): Long = cache

            override suspend fun clearCache() {
                cache = 0
            }

            override suspend fun activeCacheLimitMb(): Int = 1024
        }

    @After
    fun tearDown() = harness.close()

    private fun playlistViewModel() =
        PlaylistDetailViewModel(
            harness.route("audius:p1"),
            harness.playlistLoader,
            harness.collections,
            harness.connectivity,
            harness.player,
            harness.libraryItems,
            harness.downloads,
        )

    private fun downloadsViewModel() = DownloadsViewModel(harness.downloads, storage, preferences, harness.player)

    private fun TestScope.settle() {
        advanceTimeBy(3_000)
    }

    @Test
    fun given_downloadedPlaylist_when_openedOffline_then_savedCopyShowsWithItsSongs() =
        runTest(dispatcher) {
            harness.audius.playlists = listOf(testPlaylist(SourceId.AUDIUS, "p1", title = "Afterglow Index").copy(tracks = tracks))
            val online = playlistViewModel()
            advanceUntilIdle()
            var waiting: Boolean? = null
            online.downloads.start { waiting = it }
            advanceUntilIdle()
            assertThat(waiting).isFalse()
            assertThat(online.state.value.download.phase).isEqualTo(DownloadPhase.Downloading)

            tracks.forEach { engine.set(it.key.value, DownloadState.Completed) }
            harness.audius.failure = OfflineException()
            harness.connectivity.isOnline.value = false
            val offline = playlistViewModel()
            advanceUntilIdle()

            val detail = offline.state.value.load.content!!
            assertThat(detail.title).isEqualTo("Afterglow Index")
            assertThat(detail.tracks.map { it.key }).isEqualTo(tracks.map { it.key })
            assertThat(offline.state.value.download.phase).isEqualTo(DownloadPhase.Complete)
        }

    @Test
    fun given_playlistNotDownloaded_when_openedOffline_then_offlineStateShows() =
        runTest(dispatcher) {
            harness.connectivity.isOnline.value = false

            val viewModel = playlistViewModel()
            advanceUntilIdle()

            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Failed(offline = true))
        }

    @Test
    fun given_downloadedAlbum_when_openedOffline_then_savedCopyShows() =
        runTest(dispatcher) {
            harness.audius.albums =
                listOf(testAlbum(SourceId.AUDIUS, "al", title = "Hollow Prism", artist = "Maro Venn").copy(tracks = tracks))

            fun open() =
                AlbumDetailViewModel(
                    harness.route("audius:al"),
                    harness.catalog,
                    harness.collections,
                    harness.connectivity,
                    harness.player,
                    harness.downloads,
                )
            val online = open()
            advanceUntilIdle()
            online.downloads.start {}
            advanceUntilIdle()
            harness.connectivity.isOnline.value = false

            val offline = open()
            advanceUntilIdle()

            val album =
                offline.state.value.load.content!!
                    .album
            assertThat(album.title).isEqualTo("Hollow Prism")
            assertThat(album.tracks).hasSize(3)
        }

    @Test
    fun given_songs_when_playedPausedAndRemoved_then_stateFollows() =
        runTest(dispatcher) {
            tracks.forEach {
                harness.clock.advanceMillis(1)
                harness.downloads.downloadTrack(it)
            }
            engine.set("audius:t0", DownloadState.Completed)
            engine.set("audius:t2", DownloadState.Completed)
            val viewModel = downloadsViewModel()
            backgroundScope.launch { viewModel.state.collect {} }
            settle()
            val songs = viewModel.state.value.downloads.songs
            assertThat(songs.map { it.track.key.rawId }).containsExactly("t2", "t1", "t0").inOrder()
            assertThat(viewModel.state.value.storage.totalBytes).isEqualTo(64_000L)

            viewModel.play(songs.last())
            harness.idleMain()
            assertThat(harness.queueIds()).containsExactly("audius:t2", "audius:t0").inOrder()

            viewModel.toggle(songs[1])
            settle()
            assertThat(
                viewModel.state.value.downloads.songs[1]
                    .summary.phase,
            ).isEqualTo(DownloadPhase.Paused)
            viewModel.toggle(viewModel.state.value.downloads.songs[1])
            settle()
            assertThat(
                viewModel.state.value.downloads.songs[1]
                    .summary.phase,
            ).isEqualTo(DownloadPhase.Downloading)

            viewModel.remove(songs[1])
            settle()
            assertThat(viewModel.state.value.downloads.songs).hasSize(2)
            assertThat(engine.removed).containsExactly("audius:t1")
        }

    @Test
    fun given_failedSong_when_pulledToRefresh_then_retriedAndStorageMeasuredAgain() =
        runTest(dispatcher) {
            harness.downloads.downloadTrack(tracks[0])
            engine.set("audius:t0", DownloadState.Failed)
            engine.jobs.clear()
            val viewModel = downloadsViewModel()
            backgroundScope.launch { viewModel.state.collect {} }
            settle()
            val before = storage.measured

            viewModel.refresh()
            runCurrentAndCheckRefreshing(viewModel)
            settle()

            assertThat(engine.jobs.map { it.key }).containsExactly(tracks[0].key)
            assertThat(storage.measured).isGreaterThan(before)
            assertThat(viewModel.state.value.refreshing).isFalse()
        }

    private fun TestScope.runCurrentAndCheckRefreshing(viewModel: DownloadsViewModel) {
        advanceTimeBy(100)
        assertThat(viewModel.state.value.refreshing).isTrue()
    }

    @Test
    fun given_likedSongs_when_switchToggled_then_downloadsAndRemoves() =
        runTest(dispatcher) {
            harness.library.toggleLike(tracks[0])
            val viewModel = LikedSongsViewModel(harness.library, harness.player, harness.downloads, preferences)
            backgroundScope.launch { viewModel.state.collect {} }
            advanceUntilIdle()
            assertThat(viewModel.state.value.downloading).isFalse()

            viewModel.download("Liked Songs") {}
            advanceUntilIdle()
            assertThat(viewModel.state.value.downloading).isTrue()
            assertThat(engine.jobs.map { it.key }).containsExactly(tracks[0].key)

            viewModel.removeDownload()
            advanceUntilIdle()
            assertThat(viewModel.state.value.downloading).isFalse()
            assertThat(engine.removed).containsExactly("audius:t0")
        }

    @Test
    fun given_storageSettings_when_changed_then_savedAndLimitWaitsForRestart() =
        runTest(dispatcher) {
            val viewModel = AudioQualityStorageViewModel(preferences, storage)
            backgroundScope.launch { viewModel.state.collect {} }
            advanceUntilIdle()
            assertThat(viewModel.state.value.limitPending).isFalse()

            viewModel.setStreaming(AudioQuality.Low)
            viewModel.setDownload(AudioQuality.VeryHigh)
            viewModel.setWifiOnly(false)
            viewModel.setCacheLimit(2048)
            viewModel.clearCache()
            advanceUntilIdle()

            val saved = preferences.current()
            assertThat(saved.streamQuality).isEqualTo(AudioQuality.Low)
            assertThat(saved.downloadQuality).isEqualTo(AudioQuality.VeryHigh)
            assertThat(saved.downloadWifiOnly).isFalse()
            assertThat(saved.cacheLimitMb).isEqualTo(2048)
            assertThat(viewModel.state.value.limitPending).isTrue()
            assertThat(viewModel.state.value.activeLimitMb).isEqualTo(1024)
            assertThat(viewModel.state.value.cacheBytes).isEqualTo(0)
            assertThat(viewModel.state.value.clearing).isFalse()
        }
}
