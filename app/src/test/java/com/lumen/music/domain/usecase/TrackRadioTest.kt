package com.lumen.music.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class TrackRadioTest {
    private val seed = testTrack(SourceId.AUDIUS, "seed", title = "Believer", artist = "Imagine Dragons feat. Guest")
    private val first = testTrack(SourceId.YTMUSIC, "a", title = "Radioactive", artist = "Imagine Dragons")
    private val second = testTrack(SourceId.YTMUSIC, "b", title = "Counting Stars", artist = "OneRepublic")
    private val catalog = listOf(first, second)
    private val similar =
        listOf(
            MatchTarget("Radioactive", listOf("Imagine Dragons")),
            MatchTarget("Not In Any Source", listOf("Nobody")),
            MatchTarget("Counting Stars", listOf("OneRepublic")),
        )
    private val asked = mutableListOf<Pair<String, String>>()

    private fun radio(
        own: suspend (Track) -> List<Track> = { emptyList() },
        hidden: Set<Track> = emptySet(),
        provider: SimilarTracksProvider =
            SimilarTracksProvider { artist, title ->
                asked += artist to title
                similar
            },
    ) = TrackRadio(
        sourceRadio = own,
        similarTracks = provider,
        matcher = TrackMatcher(search = { _, _ -> catalog }, sources = { listOf(SourceId.YTMUSIC) }),
        withoutHidden = { tracks -> tracks.filterNot { it in hidden } },
    )

    @Test
    fun given_sourceHasRadio_when_from_then_usesItWithoutAskingLastFm() =
        runTest {
            assertThat(radio(own = { listOf(second) }).from(seed)).containsExactly(second)
            assertThat(asked).isEmpty()
        }

    @Test
    fun given_sourceWithoutRadio_when_from_then_matchesSimilarTracksInOrder() =
        runTest {
            assertThat(radio().from(seed)).containsExactly(first, second).inOrder()
            assertThat(asked).containsExactly("Imagine Dragons" to "Believer")
        }

    @Test
    fun given_sourceRadioFails_when_from_then_fallsBackToSimilarTracks() =
        runTest {
            assertThat(radio(own = { throw IOException("down") }).from(seed)).containsExactly(first, second).inOrder()
        }

    @Test
    fun given_hiddenTrack_when_from_then_leavesItOut() =
        runTest {
            assertThat(radio(hidden = setOf(first)).from(seed)).containsExactly(second)
        }

    @Test
    fun given_lastFmFailsOrHasNoKey_when_from_then_returnsNothing() =
        runTest {
            assertThat(radio(provider = { _, _ -> throw IOException("offline") }).from(seed)).isEmpty()
            assertThat(radio(provider = { _, _ -> emptyList() }).from(seed)).isEmpty()
        }
}
