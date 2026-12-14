package com.lumen.music.domain.stats

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.StatPlay
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ListeningStatsCalculatorTest {
    private fun play(
        title: String,
        artist: String,
        at: String,
        minutes: Int,
        genre: String? = null,
        source: String = "audius",
        zone: ZoneId = ZoneOffset.UTC,
    ) = StatPlay(
        trackKey = "$source:$title",
        title = title,
        artistKey = "$source:$artist",
        artistName = artist,
        genre = genre,
        startedAt =
            LocalDateTime
                .parse(at)
                .atZone(zone)
                .toInstant()
                .toEpochMilli(),
        listenedMs = minutes * 60_000L,
    )

    private fun calculate(vararg plays: StatPlay) = ListeningStatsCalculator.calculate(plays.toList(), ZoneOffset.UTC)

    @Test
    fun given_noPlays_when_calculated_then_everythingIsEmpty() {
        assertThat(calculate()).isEqualTo(ListeningSummary())
        assertThat(calculate().busiestHour).isNull()
    }

    @Test
    fun given_shortPlays_when_calculated_then_minutesComeFromTheTotalNotEachPlay() {
        val plays = List(4) { play("A", "X", "2026-12-01T10:0$it:00", 0).copy(listenedMs = 40_000) }

        val summary = ListeningStatsCalculator.calculate(plays, ZoneOffset.UTC)

        assertThat(summary.minutes).isEqualTo(2)
        assertThat(summary.plays).isEqualTo(4)
    }

    @Test
    fun given_moreThanFiveOfEach_when_calculated_then_topFiveRankedByListeningTime() {
        val plays = (1..7).map { play("Song $it", "Artist $it", "2026-12-01T10:00:00", it) }

        val summary = ListeningStatsCalculator.calculate(plays, ZoneOffset.UTC)

        assertThat(summary.topArtists.map { it.artistName })
            .containsExactly("Artist 7", "Artist 6", "Artist 5", "Artist 4", "Artist 3")
            .inOrder()
        assertThat(summary.topTrackKeys.map { it.key })
            .containsExactly("audius:Song 7", "audius:Song 6", "audius:Song 5", "audius:Song 4", "audius:Song 3")
            .inOrder()
    }

    @Test
    fun given_sameSongOnTwoSources_when_calculated_then_countedOnceUnderTheMostPlayedSource() {
        val summary =
            calculate(
                play("Glass Meridian", "Iona Veyl", "2026-12-01T10:00:00", 3),
                play("Glass Meridian", "iona veyl", "2026-12-01T11:00:00", 9, source = "saavn"),
                play("Silt", "Maro Venn", "2026-12-01T12:00:00", 10),
            )

        assertThat(
            summary.topArtists.map { it.artistKey to it.plays },
        ).containsExactly("saavn:iona veyl" to 2, "audius:Maro Venn" to 1).inOrder()
        assertThat(summary.topTrackKeys.first().key).isEqualTo("saavn:Glass Meridian")
        assertThat(summary.topTrackKeys.first().listenedMs).isEqualTo(720_000)
    }

    @Test
    fun given_untitledScripts_when_calculated_then_unrelatedSongsStaySeparate() {
        val summary = calculate(play("!!!", "???", "2026-12-01T10:00:00", 1), play("...", "---", "2026-12-01T11:00:00", 2))

        assertThat(summary.topTrackKeys).hasSize(2)
        assertThat(summary.topArtists).hasSize(2)
    }

    @Test
    fun given_mixedGenreSpelling_when_calculated_then_groupedAndUnknownIgnored() {
        val summary =
            calculate(
                play("A", "X", "2026-12-01T10:00:00", 4, genre = "Lo-fi"),
                play("B", "X", "2026-12-01T11:00:00", 4, genre = "lo-fi "),
                play("C", "X", "2026-12-01T12:00:00", 6, genre = "Jazz"),
                play("D", "X", "2026-12-01T13:00:00", 50, genre = null),
                play("E", "X", "2026-12-01T14:00:00", 50, genre = " "),
            )

        assertThat(summary.topGenre?.name).isEqualTo("Lo-fi")
        assertThat(summary.topGenre?.listenedMs).isEqualTo(480_000)
    }

    @Test
    fun given_daysWithGaps_when_streakMeasured_then_longestRunWinsAcrossYearEnd() {
        val days = listOf("2026-12-30", "2026-12-31", "2027-01-01", "2027-01-03", "2027-01-04").map(LocalDate::parse).toSet()

        assertThat(ListeningStatsCalculator.longestStreak(days)).isEqualTo(3)
        assertThat(ListeningStatsCalculator.longestStreak(emptySet())).isEqualTo(0)
    }

    @Test
    fun given_lateNightPlays_when_zoneDiffers_then_hoursAndDaysFollowTheLocalClock() {
        val kolkata = ZoneId.of("Asia/Kolkata")
        val plays =
            listOf(
                play("A", "X", "2026-12-01T23:50:00", 5, zone = kolkata),
                play("B", "X", "2026-12-02T00:10:00", 3, zone = kolkata),
            )

        val local = ListeningStatsCalculator.calculate(plays, kolkata)
        val utc = ListeningStatsCalculator.calculate(plays, ZoneOffset.UTC)

        assertThat(local.longestStreakDays).isEqualTo(2)
        assertThat(local.busiestHour).isEqualTo(23)
        assertThat(local.listenedMsByHour[0]).isEqualTo(180_000)
        assertThat(utc.longestStreakDays).isEqualTo(1)
        assertThat(utc.busiestHour).isEqualTo(18)
    }
}
