package com.lumen.music.domain.search

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPlaylist
import com.lumen.music.testutil.testTrack
import org.junit.Test

class SearchRankingTest {
    private fun track(
        id: String,
        title: String,
        artist: String = "Someone",
        plays: Long? = null,
    ) = testTrack(SourceId.AUDIUS, id, title = title, artist = artist).copy(playCount = plays)

    @Test
    fun given_fields_when_level_then_exactBeatsPrefixBeatsContains() {
        assertThat(SearchRanking.level("Midnight", listOf("midnight"))).isEqualTo(MatchLevel.Exact)
        assertThat(SearchRanking.level("midn", listOf("Midnight Filament"))).isEqualTo(MatchLevel.Prefix)
        assertThat(SearchRanking.level("night", listOf("Mica at Midnight"))).isEqualTo(MatchLevel.Contains)
        assertThat(SearchRanking.level("xyz", listOf("Mica at Midnight"))).isEqualTo(MatchLevel.None)
        assertThat(SearchRanking.level("  ", listOf("anything"))).isEqualTo(MatchLevel.None)
    }

    @Test
    fun given_accentsAndPunctuation_when_level_then_normalizedBeforeComparing() {
        assertThat(SearchRanking.level("lo fi", listOf("Lo-Fi"))).isEqualTo(MatchLevel.Exact)
        assertThat(SearchRanking.level("beyonce", listOf("Beyoncé"))).isEqualTo(MatchLevel.Exact)
    }

    @Test
    fun given_tracks_when_ranked_then_orderedByMatchThenPlayCount() {
        val contains = track("a", "Mica at Midnight", plays = 900_000)
        val prefixLow = track("b", "Midnight Filament", plays = 10)
        val prefixHigh = track("c", "Midnight in Silt", plays = 5_000)
        val exact = track("d", "Midnight", plays = 1)
        val artistExact = track("e", "Something else", artist = "Midnight")
        val unrelated = track("f", "Paper Boats", plays = 9_999_999)

        val ranked = SearchRanking.rankTracks(listOf(unrelated, contains, prefixLow, prefixHigh, exact, artistExact), "midnight")

        assertThat(ranked.map { it.key.rawId }).containsExactly("d", "e", "c", "b", "a", "f").inOrder()
    }

    @Test
    fun given_equalScores_when_ranked_then_sourceOrderIsKept() {
        val first = track("1", "Glow One")
        val second = track("2", "Glow Two")
        val third = track("3", "Glow Three")

        assertThat(SearchRanking.rankTracks(listOf(first, second, third), "glow")).containsExactly(first, second, third).inOrder()
    }

    @Test
    fun given_artistNameQuery_when_results_then_artistIsTopResult() {
        val songByArtist = track("1", "Apricot Receiver", artist = "Iona Veyl", plays = 1_000_000)
        val artist = testArtist(SourceId.JAMENDO, "iona", name = "Iona Veyl")

        val results = SearchRanking.results("iona veyl", listOf(songByArtist), listOf(artist), emptyList(), emptyList())

        assertThat(results.top).isInstanceOf(TopResult.ArtistResult::class.java)
        assertThat(results.songs).containsExactly(songByArtist)
    }

    @Test
    fun given_songAndPlaylistWithSameMatch_when_results_then_songWinsTheTie() {
        val song = track("1", "Midnight Filament")
        val playlist = testPlaylist(SourceId.AUDIUS, "p", title = "Midnight Silicate")

        val top = SearchRanking.results("midnight", listOf(song), emptyList(), emptyList(), listOf(playlist)).top

        assertThat((top as TopResult.Song).track).isEqualTo(song)
    }

    @Test
    fun given_betterPlaylistMatch_when_results_then_playlistIsTopResult() {
        val song = track("1", "Mica at Midnight", plays = 900_000)
        val playlist = testPlaylist(SourceId.AUDIUS, "p", title = "Midnight")

        val top = SearchRanking.results("midnight", listOf(song), emptyList(), emptyList(), listOf(playlist)).top

        assertThat((top as TopResult.PlaylistResult).playlist).isEqualTo(playlist)
    }

    @Test
    fun given_nothing_when_results_then_emptyWithoutTop() {
        val results = SearchRanking.results("xyz", emptyList(), emptyList(), emptyList(), emptyList())

        assertThat(results.isEmpty).isTrue()
        assertThat(results.top).isNull()
    }
}
