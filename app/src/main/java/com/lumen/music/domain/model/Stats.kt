package com.lumen.music.domain.model

sealed interface StatsPeriod {
    data object Last30Days : StatsPeriod

    data object ThisYear : StatsPeriod

    data object AllTime : StatsPeriod

    data class Year(
        val year: Int,
    ) : StatsPeriod
}

data class StatPlay(
    val trackKey: String,
    val title: String,
    val artistKey: String,
    val artistName: String,
    val genre: String?,
    val startedAt: Long,
    val listenedMs: Long,
)

data class GenreShare(
    val name: String,
    val listenedMs: Long,
)

data class RankedTrackKey(
    val key: String,
    val plays: Int,
    val listenedMs: Long,
)

data class ListeningSummary(
    val listenedMs: Long = 0,
    val plays: Int = 0,
    val topGenre: GenreShare? = null,
    val topArtists: List<ArtistPlayStat> = emptyList(),
    val topTrackKeys: List<RankedTrackKey> = emptyList(),
    val longestStreakDays: Int = 0,
    val listenedMsByHour: List<Long> = List(HOURS) { 0L },
) {
    val minutes: Long get() = listenedMs / MS_PER_MINUTE

    val busiestHour: Int? get() = if (listenedMs <= 0) null else listenedMsByHour.indexOf(listenedMsByHour.max())

    companion object {
        const val HOURS = 24
        const val MS_PER_MINUTE = 60_000L
    }
}

data class ListeningStats(
    val summary: ListeningSummary = ListeningSummary(),
    val topTracks: List<TrackPlayStat> = emptyList(),
)
