package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.domain.model.DownloadCollection
import com.lumen.music.domain.model.DownloadKind
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.SourceId
import com.lumen.music.playback.DownloadJob
import com.lumen.music.testutil.FakeDownloadEngine
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testDownloads
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DownloadRepositoryTest {
    private val dispatcher = StandardTestDispatcher()
    private val db = inMemoryDatabase(dispatcher)
    private val clock = MutableClock()
    private val engine = FakeDownloadEngine()
    private val artwork = mutableListOf<String>()
    private val preferences = testPreferences(UserPreferences(downloadQuality = AudioQuality.VeryHigh))
    private val downloads = testDownloads(db, engine, clock, preferences) { artwork += it }
    private val library = LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    private val a = testTrack(SourceId.AUDIUS, "a")
    private val b = testTrack(SourceId.JAMENDO, "b")
    private val c = testTrack(SourceId.SAAVN, "c")
    private val playlist = DownloadCollection("audius:p", DownloadKind.Playlist, "Afterglow", "Iona", "https://img/p", SourceId.AUDIUS)

    @After
    fun tearDown() = db.close()

    @Test
    fun given_playlist_when_downloaded_then_songsQueuedOnceWithMetadataAndChosenQuality() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a, b, a))

            assertThat(engine.jobs)
                .containsExactly(DownloadJob(a.key, AudioQuality.VeryHigh), DownloadJob(b.key, AudioQuality.VeryHigh))
                .inOrder()
            assertThat(downloads.collectionTracks("audius:p").map { it.title }).containsExactly(a.title, b.title).inOrder()
            assertThat(artwork).containsExactly("https://img/p")
            val saved =
                downloads.snapshot
                    .first()
                    .collections
                    .single()
            assertThat(saved.collection).isEqualTo(playlist)
            assertThat(saved.summary.phase).isEqualTo(DownloadPhase.Downloading)
        }

    @Test
    fun given_songInTwoPlaces_when_oneIsRemoved_then_fileStaysUntilTheLastUse() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a, b))
            downloads.downloadTrack(a)

            downloads.removeCollection("audius:p")
            assertThat(engine.removed).containsExactly("jamendo:b")

            downloads.removeTrack(a.key)
            assertThat(engine.removed).containsExactly("jamendo:b", "audius:a").inOrder()
            assertThat(downloads.snapshot.first().isEmpty).isTrue()
        }

    @Test
    fun given_pinnedSongAlsoInPlaylist_when_unpinned_then_playlistKeepsIt() =
        runTest(dispatcher) {
            downloads.downloadTrack(a)
            downloads.downloadCollection(playlist, listOf(a))

            downloads.removeTrack(a.key)

            assertThat(engine.removed).isEmpty()
            assertThat(downloads.songSummary(a.key).first().phase).isEqualTo(DownloadPhase.None)
            assertThat(engine.jobs).hasSize(1)
        }

    @Test
    fun given_progress_when_observed_then_collectionSummaryAveragesSongs() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a, b))
            engine.set("audius:a", DownloadState.Completed)
            engine.set("jamendo:b", DownloadState.Downloading, 0.28f)

            val summary = downloads.summaryFor("audius:p", flowOf(listOf(a, b))).first()

            assertThat(summary.phase).isEqualTo(DownloadPhase.Downloading)
            assertThat(summary.percent).isEqualTo(64)
            engine.waitForNetwork(true)
            assertThat(downloads.summaryFor("audius:p", flowOf(listOf(a, b))).first().phase).isEqualTo(DownloadPhase.Waiting)
        }

    @Test
    fun given_remotePlaylistGainedASong_when_shown_then_offersToDownloadAgain() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a))
            engine.set("audius:a", DownloadState.Completed)

            assertThat(downloads.summaryFor("audius:p", flowOf(listOf(a, b))).first().phase).isEqualTo(DownloadPhase.None)
            downloads.downloadCollection(playlist, listOf(a, b))

            assertThat(engine.jobs.map { it.key }).containsExactly(a.key, b.key).inOrder()
        }

    @Test
    fun given_pausedAndFailed_when_resumed_then_pausedContinueAndFailedAreQueuedAgain() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a, b, c))
            engine.set("audius:a", DownloadState.Completed)
            engine.set("saavn:c", DownloadState.Failed)
            engine.jobs.clear()
            val keys = listOf("audius:a", "jamendo:b", "saavn:c")

            downloads.pause(keys.take(2))
            assertThat(
                engine.state.value.statuses["audius:a"]!!
                    .state,
            ).isEqualTo(DownloadState.Completed)
            assertThat(
                engine.state.value.statuses["jamendo:b"]!!
                    .state,
            ).isEqualTo(DownloadState.Paused)

            downloads.resume(keys)
            assertThat(
                engine.state.value.statuses["jamendo:b"]!!
                    .state,
            ).isEqualTo(DownloadState.Queued)
            assertThat(engine.jobs.map { it.key }).containsExactly(c.key)
        }

    @Test
    fun given_engineLostTrackOfWork_when_reconciled_then_missingQueuedAndStraysRemoved() =
        runTest(dispatcher) {
            downloads.downloadCollection(playlist, listOf(a, b))
            engine.jobs.clear()
            engine.remove(listOf("audius:a"))
            engine.removed.clear()
            engine.set("saavn:stray", DownloadState.Completed)

            downloads.reconcile()

            assertThat(engine.jobs.map { it.key }).containsExactly(a.key)
            assertThat(engine.removed).containsExactly("saavn:stray")
            assertThat(engine.resumes).isEqualTo(1)
        }

    @Test
    fun given_likedSongsDownloaded_when_likesChange_then_downloadsFollow() =
        runTest(dispatcher) {
            library.toggleLike(a)
            val liked = DownloadCollection(DownloadRepository.LIKED_KEY, DownloadKind.Liked, "Liked Songs", null, null, SourceId.LOCAL)
            downloads.downloadCollection(liked, listOf(a))
            DownloadSync(downloads, library, backgroundScope).start()
            advanceTimeBy(1_000)

            library.toggleLike(b)
            advanceTimeBy(1_000)
            assertThat(engine.jobs.map { it.key }).containsExactly(a.key, b.key).inOrder()

            library.toggleLike(a)
            advanceTimeBy(1_000)
            assertThat(engine.removed).containsExactly("audius:a")
        }

    @Test
    fun given_ownPlaylistDownloaded_when_playlistDeleted_then_downloadRemoved() =
        runTest(dispatcher) {
            val id = library.createPlaylist("Mine", tracks = listOf(a))
            val key = ContentKey.of(SourceId.LOCAL, id)
            downloads.downloadCollection(DownloadCollection(key, DownloadKind.Playlist, "Mine", null, null, SourceId.LOCAL), listOf(a))
            DownloadSync(downloads, library, backgroundScope).start()
            advanceTimeBy(1_000)
            assertThat(downloads.collection(key)).isNotNull()

            library.deletePlaylist(id)
            advanceTimeBy(1_000)

            assertThat(downloads.collection(key)).isNull()
            assertThat(engine.removed).containsExactly("audius:a")
        }
}
