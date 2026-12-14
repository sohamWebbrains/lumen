package com.lumen.music.domain.stats

import com.lumen.music.domain.model.StatsPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class StatsWindow(
    val from: Long,
    val until: Long,
) {
    companion object {
        private const val RECENT_DAYS = 30L

        fun of(
            period: StatsPeriod,
            now: Instant,
            zone: ZoneId,
        ): StatsWindow {
            val today = now.atZone(zone).toLocalDate()
            return when (period) {
                StatsPeriod.AllTime -> StatsWindow(0, Long.MAX_VALUE)
                StatsPeriod.Last30Days -> StatsWindow(today.minusDays(RECENT_DAYS - 1).startMillis(zone), Long.MAX_VALUE)
                StatsPeriod.ThisYear -> ofYear(today.year, zone)
                is StatsPeriod.Year -> ofYear(period.year, zone)
            }
        }

        private fun ofYear(
            year: Int,
            zone: ZoneId,
        ): StatsWindow = StatsWindow(LocalDate.of(year, 1, 1).startMillis(zone), LocalDate.of(year + 1, 1, 1).startMillis(zone))

        private fun LocalDate.startMillis(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()
    }
}

object YearReviewRule {
    private const val MIN_DAYS = 30L
    private const val MIN_LISTENED_MS = 60_000L

    fun candidate(
        now: Instant,
        zone: ZoneId,
        listenedLastYearMs: Long,
    ): Int {
        val today = now.atZone(zone).toLocalDate()
        return if (today.month == Month.JANUARY && listenedLastYearMs >= MIN_LISTENED_MS) today.year - 1 else today.year
    }

    fun isAvailable(
        now: Instant,
        zone: ZoneId,
        firstPlayedAt: Long?,
        listenedMs: Long,
    ): Boolean {
        if (firstPlayedAt == null || listenedMs < MIN_LISTENED_MS) return false
        val today = now.atZone(zone).toLocalDate()
        val firstDay = Instant.ofEpochMilli(firstPlayedAt).atZone(zone).toLocalDate()
        return today.month == Month.DECEMBER || ChronoUnit.DAYS.between(firstDay, today) >= MIN_DAYS
    }
}
