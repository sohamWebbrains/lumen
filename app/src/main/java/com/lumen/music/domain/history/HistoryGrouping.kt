package com.lumen.music.domain.history

import com.lumen.music.domain.model.HistoryEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class HistoryPeriod {
    Today,
    Yesterday,
    ThisWeek,
    Earlier,
}

data class HistorySection(
    val period: HistoryPeriod,
    val entries: List<HistoryEntry>,
)

object HistoryGrouping {
    private const val WEEK_DAYS = 7L

    fun periodOf(
        playedAt: Long,
        now: Instant,
        zone: ZoneId,
    ): HistoryPeriod {
        val today = now.atZone(zone).toLocalDate()
        val played = Instant.ofEpochMilli(playedAt).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(played, today)
        return when {
            days <= 0 -> HistoryPeriod.Today
            days == 1L -> HistoryPeriod.Yesterday
            days < WEEK_DAYS -> HistoryPeriod.ThisWeek
            else -> HistoryPeriod.Earlier
        }
    }

    fun group(
        entries: List<HistoryEntry>,
        now: Instant,
        zone: ZoneId,
    ): List<HistorySection> =
        entries
            .sortedByDescending { it.playedAt }
            .groupBy { periodOf(it.playedAt, now, zone) }
            .map { (period, items) -> HistorySection(period, items.distinctBy { it.track.key }) }
            .sortedBy { it.period.ordinal }

    fun timeLabel(
        playedAt: Long,
        period: HistoryPeriod,
        zone: ZoneId,
        locale: Locale,
    ): String {
        val time = Instant.ofEpochMilli(playedAt).atZone(zone)
        val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)
        return when (period) {
            HistoryPeriod.Today, HistoryPeriod.Yesterday -> clock
            HistoryPeriod.ThisWeek -> "${time.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} $clock"
            HistoryPeriod.Earlier -> DateTimeFormatter.ofPattern("d MMM", locale).format(time)
        }
    }
}
