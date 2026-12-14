package com.lumen.music.data.importer

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.domain.model.ExternalPlaylist
import com.lumen.music.domain.model.ImportProgress
import com.lumen.music.domain.model.ImportState
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.domain.model.UnmatchedTrack
import com.lumen.music.domain.usecase.MatchTarget
import com.lumen.music.domain.usecase.TrackMatch
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class PlaylistImporterTest {
    private val db: LumenDatabase = inMemoryDatabase()
    private val library = FakeLibrary()
    private val spotifyUrl = "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"
    private val saavnUrl = "https://www.jiosaavn.com/featured/lofi/abc123"
    private var external: ExternalPlaylist? = null
    private var externalError: IOException? = null
    private val nativeTracks = listOf(testTrack(SourceId.SAAVN, "n1"), testTrack(SourceId.SAAVN, "n2"))
    private val importer =
        PlaylistImporter(
            jobs = db.importJobDao(),
            library = library,
            external = { externalError?.let { throw it } ?: external },
            native = { testPlaylist(SourceId.SAAVN, "p1", title = "Lofi").copy(tracks = nativeTracks) },
            canImportNative = { it.contains("jiosaavn.com") },
            match = { target -> if (target.title.startsWith("Miss")) null else TrackMatch(testTrack(SourceId.YTMUSIC, target.title), 0.9) },
            clock = MutableClock(),
        )

    @After
    fun tearDown() {
        db.close()
    }

    private fun targets(count: Int) = (1..count).map { MatchTarget(if (it % 5 == 0) "Miss $it" else "Song $it", listOf("Artist"), 200_000) }

    @Test
    fun given_urls_when_provider_then_detectsSpotifyNativeOrNothing() {
        assertThat(importer.provider(spotifyUrl)).isEqualTo(ImportProvider.Spotify)
        assertThat(importer.provider(saavnUrl)).isEqualTo(ImportProvider.Native)
        assertThat(importer.provider("https://example.com")).isNull()
        assertThrows(ImportUnsupportedException::class.java) { runBlocking { importer.create("x", "https://example.com") } }
    }

    @Test
    fun given_spotifyPlaylist_when_run_then_matchesInChunksAndReportsUnmatched() =
        runTest {
            external = ExternalPlaylist("Spotify", "Evening Drive", "desc", null, targets(23))
            importer.create("job", spotifyUrl)
            val updates = mutableListOf<ImportProgress>()

            val result = importer.run("job") { updates += it }

            assertThat(result.state).isEqualTo(ImportState.Done)
            assertThat(result.total).isEqualTo(23)
            assertThat(result.processed).isEqualTo(23)
            assertThat(result.matched).isEqualTo(19)
            assertThat(result.unmatched)
                .containsExactly(
                    UnmatchedTrack("Miss 5", "Artist"),
                    UnmatchedTrack("Miss 10", "Artist"),
                    UnmatchedTrack("Miss 15", "Artist"),
                    UnmatchedTrack("Miss 20", "Artist"),
                ).inOrder()
            assertThat(updates.map { it.processed }).containsAtLeast(10, 20, 23).inOrder()
            assertThat(library.created).containsExactly("Evening Drive")
            assertThat(library.added.map { it.size }).containsExactly(8, 8, 3).inOrder()
            assertThat(result.playlistId).isEqualTo("playlist-1")
        }

    @Test
    fun given_finishedJob_when_runAgain_then_doesNothingNew() =
        runTest {
            external = ExternalPlaylist("Spotify", "Short", null, null, targets(3))
            importer.create("job", spotifyUrl)
            importer.run("job")

            val again = importer.run("job")

            assertThat(again.state).isEqualTo(ImportState.Done)
            assertThat(library.created).hasSize(1)
        }

    @Test
    fun given_networkFailure_when_run_then_jobFailsWithMessage() =
        runTest {
            externalError = IOException("offline")
            importer.create("job", spotifyUrl)

            val result = importer.run("job")

            assertThat(result.state).isEqualTo(ImportState.Failed)
            assertThat(result.error).isEqualTo("offline")
            assertThat(library.created).isEmpty()
        }

    @Test
    fun given_nativeLink_when_run_then_copiesTracksDirectly() =
        runTest {
            importer.create("job", saavnUrl)

            val result = importer.run("job")

            assertThat(result.state).isEqualTo(ImportState.Done)
            assertThat(result.matched).isEqualTo(2)
            assertThat(library.added.single().map { it.key }).containsExactlyElementsIn(nativeTracks.map { it.key })
        }

    @Test
    fun given_unmatchedList_when_encodedAndDecoded_then_roundTrips() {
        val list = listOf(UnmatchedTrack("A \"quoted\" title", "B, C"))

        assertThat(PlaylistImporter.decode(PlaylistImporter.encode(list))).isEqualTo(list)
        assertThat(PlaylistImporter.decode("not json")).isEmpty()
    }

    private class FakeLibrary : ImportLibrary {
        val created = mutableListOf<String>()
        val added = mutableListOf<List<Track>>()

        override suspend fun createPlaylist(
            title: String,
            description: String?,
        ): String {
            created += title
            return "playlist-${created.size}"
        }

        override suspend fun add(
            playlistId: String,
            tracks: List<Track>,
        ) {
            added += tracks
        }
    }
}
