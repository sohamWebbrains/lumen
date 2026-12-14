package com.lumen.music.domain.releases

import com.lumen.music.domain.model.MusicUpdate
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

sealed interface UpdateAge {
    data object JustNow : UpdateAge

    data class Minutes(
        val count: Int,
    ) : UpdateAge

    data class Hours(
        val count: Int,
    ) : UpdateAge

    data object Yesterday : UpdateAge

    data class Weekday(
        val day: DayOfWeek,
    ) : UpdateAge

    data class OnDate(
        val date: LocalDate,
    ) : UpdateAge

    companion object {
        private const val MINUTES_PER_HOUR = 60L
        private const val WEEK_DAYS = 7L

        fun of(
            createdAt: Long,
            now: Instant,
            zone: ZoneId,
        ): UpdateAge {
            val created = Instant.ofEpochMilli(createdAt)
            val date = created.atZone(zone).toLocalDate()
            val days = ChronoUnit.DAYS.between(date, now.atZone(zone).toLocalDate())
            val minutes = Duration.between(created, now).toMinutes()
            return when {
                days <= 0 && minutes < 1 -> JustNow
                days <= 0 && minutes < MINUTES_PER_HOUR -> Minutes(minutes.toInt())
                days <= 0 -> Hours((minutes / MINUTES_PER_HOUR).toInt())
                days == 1L -> Yesterday
                days < WEEK_DAYS -> Weekday(date.dayOfWeek)
                else -> OnDate(date)
            }
        }
    }
}

data class AgedUpdate(
    val update: MusicUpdate,
    val age: UpdateAge,
)

data class UpdateSections(
    val today: List<AgedUpdate> = emptyList(),
    val earlier: List<AgedUpdate> = emptyList(),
) {
    val isEmpty: Boolean get() = today.isEmpty() && earlier.isEmpty()

    val hasUnread: Boolean get() = (today + earlier).any { !it.update.read }

    companion object {
        fun of(
            updates: List<MusicUpdate>,
            now: Instant,
            zone: ZoneId,
        ): UpdateSections {
            val (today, earlier) =
                updates
                    .sortedWith(compareByDescending<MusicUpdate> { it.createdAt }.thenByDescending { it.id })
                    .map { AgedUpdate(it, UpdateAge.of(it.createdAt, now, zone)) }
                    .partition { it.age is UpdateAge.JustNow || it.age is UpdateAge.Minutes || it.age is UpdateAge.Hours }
            return UpdateSections(today, earlier)
        }
    }
}
