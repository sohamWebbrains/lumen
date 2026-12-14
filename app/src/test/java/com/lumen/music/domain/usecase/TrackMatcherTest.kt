package com.lumen.music.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TrackMatcherTest {
    private val target = MatchTarget("Believer", listOf("Imagine Dragons"), 204_000)

    private fun candidate(
        title: String,
        artist: String = "Imagine Dragons",
        durationMs: Long = 204_000,
        id: String = title,
    ) = testTrack(SourceId.YTMUSIC, id, title = title, artist = artist, durationMs = durationMs)

    private fun matches(
        target: MatchTarget,
        title: String,
        artist: String = "Imagine Dragons",
        durationMs: Long = 204_000,
    ): Boolean = TrackMatchScorer.score(target, candidate(title, artist, durationMs)) >= TrackMatchScorer.THRESHOLD

    @Test
    fun given_matchTable_when_scoring_then_acceptsAndRejectsAsExpected() {
        data class Row(
            val title: String,
            val artist: String,
            val durationMs: Long,
            val expected: Boolean,
        )
        val rows =
            listOf(
                Row("Believer", "Imagine Dragons", 204_000, true),
                Row("Believer (Official Audio)", "Imagine Dragons", 205_000, true),
                Row("Believer - 2017 Remaster", "Imagine Dragons", 202_000, true),
                Row("Believer", "Imagine Dragons, Lil Wayne", 204_000, true),
                Row("Believer", "Imagine Dragons", 210_000, true),
                Row("Believer", "Imagine Dragons", 0, true),
                Row("Believer (Live)", "Imagine Dragons", 204_000, false),
                Row("Believer (Kaskade Remix)", "Imagine Dragons", 204_000, false),
                Row("Believer", "Cover Band", 204_000, false),
                Row("Believer", "Imagine Dragons", 290_000, false),
                Row("Thunder", "Imagine Dragons", 204_000, false),
                Row("Believer (Karaoke Version)", "Sing King", 204_000, false),
            )

        rows.forEach { row ->
            assertWithMessage(
                "${row.title} / ${row.artist} / ${row.durationMs}",
            ).that(matches(target, row.title, row.artist, row.durationMs)).isEqualTo(row.expected)
        }
    }

    @Test
    fun given_liveTarget_when_scoringLiveCandidate_then_noVersionPenalty() {
        val live = MatchTarget("Believer (Live)", listOf("Imagine Dragons"), 204_000)

        assertThat(matches(live, "Believer (Live)")).isTrue()
    }

    @Test
    fun given_featuringInTitle_when_cleaning_then_dropsTheFeaturedPart() {
        assertThat(TrackMatchScorer.cleanTitle("Old Town Road feat. Billy Ray Cyrus")).isEqualTo("old town road")
        assertThat(TrackMatchScorer.cleanTitle("Song [Remastered 2011]")).isEqualTo("song")
    }

    @Test
    fun given_artistString_when_split_then_returnsEachName() {
        assertThat(TrackMatchScorer.splitArtists("A, B & C feat. D")).containsExactly("A", "B", "C", "D").inOrder()
    }

    @Test
    fun given_durations_when_scored_then_followStrongAndWeakWindows() {
        assertThat(TrackMatchScorer.durationScore(200_000, 203_000)).isEqualTo(1.0)
        assertThat(TrackMatchScorer.durationScore(200_000, 207_000)).isEqualTo(0.6)
        assertThat(TrackMatchScorer.durationScore(200_000, 220_000)).isEqualTo(0.0)
        assertThat(TrackMatchScorer.durationScore(0, 220_000)).isEqualTo(0.5)
    }

    @Test
    fun given_candidates_when_best_then_picksHighestAboveThreshold() {
        val best =
            TrackMatchScorer.best(
                target,
                listOf(candidate("Believer (Live)", id = "live"), candidate("Believer", id = "studio"), candidate("Thunder", id = "other")),
            )

        assertThat(best?.track?.key?.rawId).isEqualTo("studio")
        assertThat(TrackMatchScorer.best(target, listOf(candidate("Thunder")))).isNull()
    }

    @Test
    fun given_sourcesInPriority_when_matching_then_stopsAtFirstSourceWithAMatch() =
        runTest {
            val asked = mutableListOf<SourceId>()
            val matcher =
                TrackMatcher(
                    search = { query, sources ->
                        asked += sources
                        assertThat(query).isEqualTo("Believer Imagine Dragons")
                        when (sources.single()) {
                            SourceId.SAAVN -> listOf(candidate("Something Else"))
                            SourceId.YTMUSIC -> listOf(candidate("Believer", id = "yt"))
                            else -> listOf(candidate("Believer", id = "late"))
                        }
                    },
                    sources = { listOf(SourceId.JAMENDO, SourceId.SAAVN, SourceId.YTMUSIC, SourceId.AUDIUS) },
                )

            val match = matcher.match(target.copy(title = "Believer (Official Video)"), exclude = setOf(SourceId.JAMENDO))

            assertThat(match?.track?.key?.rawId).isEqualTo("yt")
            assertThat(asked).containsExactly(SourceId.SAAVN, SourceId.YTMUSIC).inOrder()
        }

    @Test
    fun given_blankTitle_when_matching_then_returnsNullWithoutSearching() =
        runTest {
            var searched = false
            val matcher =
                TrackMatcher({ _, _ ->
                    searched = true
                    emptyList()
                }, { listOf(SourceId.SAAVN) })

            assertThat(matcher.match(MatchTarget(" ", listOf("x"), 0))).isNull()
            assertThat(searched).isFalse()
        }
}
