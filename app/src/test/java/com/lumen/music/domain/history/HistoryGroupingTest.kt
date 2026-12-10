package com.lumen.music.domain.history

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class HistoryGroupingTest {
    private val kolkata = ZoneId.of("Asia/Kolkata")
    private val now = ZonedDateTime.of(2026, 12, 10, 0, 30, 0, 0, kolkata).toInstant()

    private fun at(
        day: Int,
        hour: Int,
        minute: Int,
        zone: ZoneId = kolkata,
    ): Long = ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun entry(
        id: String,
        playedAt: Long,
    ) = HistoryEntry(testTrack(SourceId.AUDIUS, id), playedAt, null, null)

    @Test
    fun given_playsAroundMidnight_when_grouped_then_localCalendarDayDecides() {
        assertThat(HistoryGrouping.periodOf(at(10, 0, 5), now, kolkata)).isEqualTo(HistoryPeriod.Today)
        assertThat(HistoryGrouping.periodOf(at(9, 23, 59), now, kolkata)).isEqualTo(HistoryPeriod.Yesterday)
        assertThat(HistoryGrouping.periodOf(at(9, 0, 0), now, kolkata)).isEqualTo(HistoryPeriod.Yesterday)
        assertThat(HistoryGrouping.periodOf(at(8, 23, 59), now, kolkata)).isEqualTo(HistoryPeriod.ThisWeek)
        assertThat(HistoryGrouping.periodOf(at(4, 0, 0), now, kolkata)).isEqualTo(HistoryPeriod.ThisWeek)
        assertThat(HistoryGrouping.periodOf(at(3, 23, 59), now, kolkata)).isEqualTo(HistoryPeriod.Earlier)
    }

    @Test
    fun given_sameInstant_when_zoneDiffers_then_dayBucketFollowsZone() {
        val played = at(9, 20, 0, ZoneId.of("UTC"))

        assertThat(HistoryGrouping.periodOf(played, now, kolkata)).isEqualTo(HistoryPeriod.Today)
        assertThat(HistoryGrouping.periodOf(played, now, ZoneId.of("UTC"))).isEqualTo(HistoryPeriod.Today)
        assertThat(HistoryGrouping.periodOf(played, now, ZoneId.of("America/New_York"))).isEqualTo(HistoryPeriod.Today)
        assertThat(HistoryGrouping.periodOf(at(9, 18, 0, ZoneId.of("UTC")), now, kolkata)).isEqualTo(HistoryPeriod.Yesterday)
    }

    @Test
    fun given_futureTimestamp_when_grouped_then_countsAsToday() {
        assertThat(HistoryGrouping.periodOf(now.plusSeconds(3_600).toEpochMilli(), now, kolkata)).isEqualTo(HistoryPeriod.Today)
    }

    @Test
    fun given_mixedEntries_when_grouped_then_sectionsOrderedAndTracksDedupedPerSection() {
        val entries =
            listOf(
                entry("old", at(1, 9, 0)),
                entry("a", at(10, 0, 20)),
                entry("b", at(9, 21, 0)),
                entry("a", at(10, 0, 10)),
                entry("c", at(7, 14, 0)),
                entry("a", at(9, 8, 0)),
            )

        val sections = HistoryGrouping.group(entries, now, kolkata)

        assertThat(sections.map { it.period })
            .containsExactly(HistoryPeriod.Today, HistoryPeriod.Yesterday, HistoryPeriod.ThisWeek, HistoryPeriod.Earlier)
            .inOrder()
        assertThat(sections[0].entries.map { it.track.key.rawId to it.playedAt }).containsExactly("a" to at(10, 0, 20))
        assertThat(sections[1].entries.map { it.track.key.rawId }).containsExactly("b", "a").inOrder()
        assertThat(sections[2].entries.map { it.track.key.rawId }).containsExactly("c")
        assertThat(sections[3].entries.map { it.track.key.rawId }).containsExactly("old")
    }

    @Test
    fun given_noEntries_when_grouped_then_noSections() {
        assertThat(HistoryGrouping.group(emptyList(), now, kolkata)).isEmpty()
    }

    @Test
    fun given_periods_when_labelled_then_timeWeekdayOrDateShows() {
        val locale = Locale.UK
        assertThat(HistoryGrouping.timeLabel(at(10, 0, 20), HistoryPeriod.Today, kolkata, locale)).isEqualTo("00:20")
        assertThat(HistoryGrouping.timeLabel(at(9, 21, 37), HistoryPeriod.Yesterday, kolkata, locale)).isEqualTo("21:37")
        assertThat(HistoryGrouping.timeLabel(at(7, 21, 14), HistoryPeriod.ThisWeek, kolkata, locale)).isEqualTo("Mon 21:14")
        assertThat(HistoryGrouping.timeLabel(at(1, 9, 0), HistoryPeriod.Earlier, kolkata, locale)).isEqualTo("1 Dec")
    }

    @Test
    fun given_usLocale_when_labelled_then_twelveHourClockShows() {
        val label = HistoryGrouping.timeLabel(at(7, 21, 14), HistoryPeriod.ThisWeek, kolkata, Locale.US)

        assertThat(label.replace(' ', ' ')).isEqualTo("Mon 9:14 PM")
        assertThat(Instant.ofEpochMilli(at(7, 21, 14)).atZone(kolkata).dayOfMonth).isEqualTo(7)
    }
}
