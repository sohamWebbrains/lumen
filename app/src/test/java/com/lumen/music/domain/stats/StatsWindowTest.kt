package com.lumen.music.domain.stats

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.StatsPeriod
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class StatsWindowTest {
    private val kolkata = ZoneId.of("Asia/Kolkata")

    private fun millis(text: String) = Instant.parse(text).toEpochMilli()

    @Test
    fun given_newYearInKolkata_when_windowBuilt_then_yearStartsAtLocalMidnight() {
        val now = Instant.parse("2026-12-31T19:00:00Z")

        val local = StatsWindow.of(StatsPeriod.ThisYear, now, kolkata)
        val utc = StatsWindow.of(StatsPeriod.ThisYear, now, ZoneOffset.UTC)

        assertThat(local).isEqualTo(StatsWindow(millis("2026-12-31T18:30:00Z"), millis("2027-12-31T18:30:00Z")))
        assertThat(utc).isEqualTo(StatsWindow(millis("2026-01-01T00:00:00Z"), millis("2027-01-01T00:00:00Z")))
    }

    @Test
    fun given_thirtyDays_when_windowBuilt_then_includesTodayAndTwentyNineDaysBefore() {
        val window = StatsWindow.of(StatsPeriod.Last30Days, Instant.parse("2026-12-30T22:00:00Z"), ZoneOffset.UTC)

        assertThat(window.from).isEqualTo(millis("2026-12-01T00:00:00Z"))
        assertThat(window.until).isEqualTo(Long.MAX_VALUE)
    }

    @Test
    fun given_daylightSavingZone_when_windowBuilt_then_bothEndsUseLocalMidnight() {
        val window = StatsWindow.of(StatsPeriod.Year(2026), Instant.parse("2027-03-01T00:00:00Z"), ZoneId.of("Australia/Sydney"))

        assertThat(window).isEqualTo(StatsWindow(millis("2025-12-31T13:00:00Z"), millis("2026-12-31T13:00:00Z")))
    }

    @Test
    fun given_december_when_reviewChecked_then_availableEvenForNewListeners() {
        val now = Instant.parse("2026-12-14T10:00:00Z")

        assertThat(YearReviewRule.isAvailable(now, ZoneOffset.UTC, millis("2026-12-13T10:00:00Z"), 600_000)).isTrue()
        assertThat(YearReviewRule.isAvailable(now, ZoneOffset.UTC, null, 0)).isFalse()
        assertThat(YearReviewRule.isAvailable(now, ZoneOffset.UTC, millis("2026-12-13T10:00:00Z"), 59_000)).isFalse()
    }

    @Test
    fun given_otherMonths_when_reviewChecked_then_needsThirtyDaysOfHistory() {
        val now = Instant.parse("2026-06-30T10:00:00Z")

        assertThat(YearReviewRule.isAvailable(now, ZoneOffset.UTC, millis("2026-06-01T10:00:00Z"), 600_000)).isFalse()
        assertThat(YearReviewRule.isAvailable(now, ZoneOffset.UTC, millis("2026-05-31T10:00:00Z"), 600_000)).isTrue()
    }

    @Test
    fun given_january_when_yearChosen_then_lastYearStaysUntilFebruary() {
        val january = Instant.parse("2027-01-12T10:00:00Z")

        assertThat(YearReviewRule.candidate(january, ZoneOffset.UTC, 600_000)).isEqualTo(2026)
        assertThat(YearReviewRule.candidate(january, ZoneOffset.UTC, 0)).isEqualTo(2027)
        assertThat(YearReviewRule.candidate(Instant.parse("2027-02-01T10:00:00Z"), ZoneOffset.UTC, 600_000)).isEqualTo(2027)
    }
}
