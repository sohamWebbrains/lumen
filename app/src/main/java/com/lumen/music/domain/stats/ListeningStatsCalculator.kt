package com.lumen.music.domain.stats

import com.lumen.music.domain.model.ArtistPlayStat
import com.lumen.music.domain.model.GenreShare
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.RankedTrackKey
import com.lumen.music.domain.model.StatPlay
import com.lumen.music.domain.text.TextNormalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ListeningStatsCalculator {
    const val TOP_COUNT = 5

    fun calculate(
        plays: List<StatPlay>,
        zone: ZoneId,
        genreName: (String) -> String = { it },
    ): ListeningSummary {
        if (plays.isEmpty()) return ListeningSummary()
        return ListeningSummary(
            listenedMs = plays.sumOf { it.listenedMs },
            plays = plays.size,
            topGenre = topGenre(plays, genreName),
            topArtists = topArtists(plays),
            topTrackKeys = topTracks(plays),
            longestStreakDays = longestStreak(plays.mapTo(HashSet()) { dateOf(it, zone) }),
            listenedMsByHour = byHour(plays, zone),
        )
    }

    fun longestStreak(days: Set<LocalDate>): Int =
        days
            .filterNot { it.minusDays(1) in days }
            .maxOfOrNull { start -> generateSequence(start) { it.plusDays(1) }.takeWhile { it in days }.count() }
            ?: 0

    private fun topGenre(
        plays: List<StatPlay>,
        genreName: (String) -> String,
    ): GenreShare? =
        plays
            .filterNot { it.genre.isNullOrBlank() }
            .groupBy { genreName(it.genre.orEmpty().trim()).lowercase() }
            .values
            .map { group ->
                GenreShare(
                    genreName(
                        group
                            .first()
                            .genre
                            .orEmpty()
                            .trim(),
                    ),
                    group.sumOf { it.listenedMs },
                )
            }.sortedWith(compareByDescending<GenreShare> { it.listenedMs }.thenBy { it.name })
            .firstOrNull()

    private fun topArtists(plays: List<StatPlay>): List<ArtistPlayStat> =
        plays
            .filterNot { it.artistName.isBlank() }
            .groupBy { play -> TextNormalizer.normalize(play.artistName).ifEmpty { play.artistKey } }
            .values
            .map { group ->
                val lead = mostListened(group) { it.artistKey }
                ArtistPlayStat(lead.artistKey, lead.artistName, group.size, group.sumOf { it.listenedMs })
            }.sortedWith(
                compareByDescending<ArtistPlayStat> { it.listenedMs }.thenByDescending { it.plays }.thenBy { it.artistName },
            ).take(TOP_COUNT)

    private fun topTracks(plays: List<StatPlay>): List<RankedTrackKey> =
        plays
            .groupBy { play ->
                if (TextNormalizer.normalize(play.title).isEmpty()) play.trackKey else TextNormalizer.dedupKey(play.title, play.artistName)
            }.values
            .map { group -> RankedTrackKey(mostListened(group) { it.trackKey }.trackKey, group.size, group.sumOf { it.listenedMs }) }
            .sortedWith(compareByDescending<RankedTrackKey> { it.listenedMs }.thenByDescending { it.plays }.thenBy { it.key })
            .take(TOP_COUNT)

    private fun mostListened(
        plays: List<StatPlay>,
        key: (StatPlay) -> String,
    ): StatPlay =
        plays
            .groupBy(key)
            .values
            .maxBy { group -> group.sumOf { it.listenedMs } }
            .last()

    private fun byHour(
        plays: List<StatPlay>,
        zone: ZoneId,
    ): List<Long> {
        val hours = LongArray(ListeningSummary.HOURS)
        plays.forEach { play -> hours[Instant.ofEpochMilli(play.startedAt).atZone(zone).hour] += play.listenedMs }
        return hours.toList()
    }

    private fun dateOf(
        play: StatPlay,
        zone: ZoneId,
    ): LocalDate = Instant.ofEpochMilli(play.startedAt).atZone(zone).toLocalDate()
}
