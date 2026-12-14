package com.lumen.music.data.importer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.ExternalPlaylist
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.domain.usecase.TrackMatch
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class PlaylistImportWorkerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db: LumenDatabase = inMemoryDatabase()
    private val clock = MutableClock()
    private val library =
        LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    private val createdPlaylists = mutableListOf<String>()
    private val stoppedAtSong = CompletableDeferred<Unit>()
    private var stopAtTitle: String? = null
    private var offline = false
    private val importer =
        PlaylistImporter(
            jobs = db.importJobDao(),
            library = RealLibrary(),
            external = {
                if (offline) throw IOException("offline")
                ExternalPlaylist("Spotify", "Evening Drive", null, null, targets(SONGS))
            },
            native = { null },
            canImportNative = { false },
            match = ::matchOrStop,
            clock = clock,
        )

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_spotifyPlaylist_when_workerRuns_then_createsPlaylistAndCountsMatches() =
        runBlocking {
            importer.create(JOB, SPOTIFY_URL)

            val result = worker().doWork()

            val progress = progress()
            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(progress.state).isEqualTo(ImportState.Done)
            assertThat(progress.matched).isEqualTo(MATCHED)
            assertThat(progress.unmatched.map { it.title }).containsExactly("Miss 5", "Miss 10", "Miss 15", "Miss 20").inOrder()
            assertThat(playlistKeys()).containsExactlyElementsIn(expectedKeys()).inOrder()
        }

    @Test
    fun given_workerStoppedMidway_when_runAgain_then_finishesSamePlaylistWithoutDuplicates() =
        runBlocking {
            importer.create(JOB, SPOTIFY_URL)
            stopAtTitle = "Song 13"
            val firstRun = launch(Dispatchers.Default) { worker().doWork() }
            stoppedAtSong.await()
            firstRun.cancelAndJoin()

            val interrupted = progress()
            assertThat(interrupted.state).isEqualTo(ImportState.Running)
            assertThat(interrupted.processed).isEqualTo(PlaylistImporter.CHUNK)
            assertThat(playlistKeys()).hasSize(8)

            stopAtTitle = null
            val result = worker().doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(createdPlaylists).hasSize(1)
            assertThat(progress().matched).isEqualTo(MATCHED)
            assertThat(progress().unmatched).hasSize(SONGS - MATCHED)
            assertThat(playlistKeys()).containsExactlyElementsIn(expectedKeys()).inOrder()
        }

    @Test
    fun given_networkFailure_when_workerRuns_then_failsWithoutCreatingPlaylist() =
        runBlocking {
            offline = true
            importer.create(JOB, SPOTIFY_URL)

            val result = worker().doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.failure())
            assertThat(progress().state).isEqualTo(ImportState.Failed)
            assertThat(progress().error).isEqualTo("offline")
            assertThat(createdPlaylists).isEmpty()
        }

    @Test
    fun given_noImportId_when_workerRuns_then_fails() =
        runBlocking {
            assertThat(worker(id = null).doWork()).isEqualTo(ListenableWorker.Result.failure())
        }

    private suspend fun matchOrStop(target: MatchTarget): TrackMatch? {
        if (target.title == stopAtTitle) {
            stoppedAtSong.complete(Unit)
            awaitCancellation()
        }
        return if (target.title.startsWith("Miss")) null else TrackMatch(testTrack(SourceId.YTMUSIC, target.title), 0.9)
    }

    private fun targets(count: Int) = (1..count).map { MatchTarget(if (it % 5 == 0) "Miss $it" else "Song $it", listOf("Artist"), 200_000) }

    private fun expectedKeys() =
        targets(SONGS).filterNot { it.title.startsWith("Miss") }.map { testTrack(SourceId.YTMUSIC, it.title).key.value }

    private suspend fun progress(): ImportProgress = PlaylistImporter.progressOf(checkNotNull(db.importJobDao().get(JOB)))

    private suspend fun playlistKeys(): List<String> = db.playlistDao().entries(createdPlaylists.single()).map { it.trackKey }

    private fun worker(id: String? = JOB): PlaylistImportWorker =
        TestListenableWorkerBuilder<PlaylistImportWorker>(context)
            .setInputData(if (id == null) workDataOf() else workDataOf(PlaylistImportWorker.KEY_ID to id))
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker = PlaylistImportWorker(appContext, workerParameters, importer)
                },
            ).build()

    private inner class RealLibrary : ImportLibrary {
        override suspend fun createPlaylist(
            title: String,
            description: String?,
        ): String = library.createPlaylist(title, description).also { createdPlaylists += it }

        override suspend fun add(
            playlistId: String,
            tracks: List<Track>,
        ) {
            library.addToPlaylist(playlistId, tracks)
        }
    }

    private companion object {
        const val JOB = "job"
        const val SONGS = 23
        const val MATCHED = 19
        const val SPOTIFY_URL = "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"
    }
}
