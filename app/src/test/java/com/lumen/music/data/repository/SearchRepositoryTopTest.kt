package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.search.TopResult
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.FakeSearchHistoryDao
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.testAlbum
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SearchRepositoryTopTest {
    private val connectivity = FakeConnectivity()

    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks =
                listOf(
                    testTrack(SourceId.AUDIUS, "a1", title = "Midnight Filament", artist = "Nella Sora"),
                    testTrack(SourceId.AUDIUS, "a2", title = "Mica at Midnight", artist = "Mica Oru"),
                ),
            artists = listOf(testArtist(SourceId.AUDIUS, "mo", name = "Midnight Orchestra")),
            playlists = listOf(testPlaylist(SourceId.AUDIUS, "p1", title = "Midnight Silicate")),
            filterByQuery = true,
        )
    private val jamendo =
        FakeMusicSource(
            SourceId.JAMENDO,
            tracks =
                listOf(
                    testTrack(SourceId.JAMENDO, "j1", title = "Midnight in Silt", artist = "Senn Tavi"),
                    testTrack(SourceId.JAMENDO, "j2", title = "Mica at Midnight", artist = "Mica Oru"),
                ),
            albums = listOf(testAlbum(SourceId.JAMENDO, "al", title = "Midnight Atlas")),
            filterByQuery = true,
        )

    private fun repository() =
        SearchRepository(
            MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)),
            FakeSearchHistoryDao(),
            connectivity,
            MutableClock(),
        )

    @Test
    fun given_bothSources_when_top_then_typesMergeDedupAndRank() =
        runTest {
            val results = repository().top("  midnight ")

            assertThat(results.query).isEqualTo("midnight")
            assertThat(
                results.songs.map { it.title },
            ).containsExactly("Midnight Filament", "Midnight in Silt", "Mica at Midnight").inOrder()
            assertThat(results.artists.map { it.name }).containsExactly("Midnight Orchestra")
            assertThat(results.albums.map { it.title }).containsExactly("Midnight Atlas")
            assertThat(results.playlists.map { it.title }).containsExactly("Midnight Silicate")
            assertThat((results.top as TopResult.Song).track.title).isEqualTo("Midnight Filament")
            assertThat(results.failedSources).isEmpty()
            assertThat(audius.queries).containsExactly("midnight")
        }

    @Test
    fun given_oneSourceDown_when_top_then_otherSourceAnswersAndFailureIsReported() =
        runTest {
            jamendo.failure = SourceDownException()

            val results = repository().top("midnight")

            assertThat(results.allFailed).isFalse()
            assertThat(results.failedSources).containsExactly(SourceId.JAMENDO)
            assertThat(results.songs.map { it.key.rawId }).containsExactly("a1", "a2")
        }

    @Test
    fun given_oneEndpointFails_when_top_then_restOfThatSourceStillCounts() =
        runTest {
            jamendo.failingCalls = setOf("searchAlbums")

            val results = repository().top("midnight")

            assertThat(results.failedSources).containsExactly(SourceId.JAMENDO)
            assertThat(results.albums).isEmpty()
            assertThat(results.songs.map { it.key.rawId }).contains("j1")
        }

    @Test
    fun given_everySourceDown_when_top_then_allFailed() =
        runTest {
            audius.failure = SourceDownException()
            jamendo.failure = SourceDownException()

            val results = repository().top("midnight")

            assertThat(results.allFailed).isTrue()
            assertThat(results.isEmpty).isTrue()
        }

    @Test
    fun given_offline_when_top_then_offlineWithoutNetworkCalls() =
        runTest {
            connectivity.isOnline.value = false

            val results = repository().top("midnight")

            assertThat(results.offline).isTrue()
            assertThat(audius.calls + jamendo.calls).isEmpty()
        }

    @Test
    fun given_noMatches_when_top_then_emptyButNotFailed() =
        runTest {
            val results = repository().top("xyz")

            assertThat(results.isEmpty).isTrue()
            assertThat(results.allFailed).isFalse()
            assertThat(results.top).isNull()
        }
}
