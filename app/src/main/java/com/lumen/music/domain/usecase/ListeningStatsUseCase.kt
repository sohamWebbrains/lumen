package com.lumen.music.domain.usecase

import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.domain.model.ListeningStats
import com.lumen.music.domain.model.StatPlay
import com.lumen.music.domain.model.StatsPeriod
import com.lumen.music.domain.model.TrackPlayStat
import com.lumen.music.domain.stats.ListeningStatsCalculator
import com.lumen.music.domain.stats.StatsWindow
import com.lumen.music.domain.stats.YearReviewRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class ListeningStatsUseCase
    @Inject
    constructor(
        private val plays: PlayStatsRepository,
        private val clock: Clock,
    ) {
        @OptIn(ExperimentalCoroutinesApi::class)
        fun observe(period: StatsPeriod): Flow<ListeningStats> =
            plays
                .plays(window(period))
                .distinctUntilChanged()
                .mapLatest(::calculate)
                .flowOn(Dispatchers.Default)

        fun reviewYear(): Flow<Int?> {
            val thisYear = LocalDate.now(clock).year
            return combine(
                plays.firstPlayedAt(),
                plays.listenedMs(window(StatsPeriod.Year(thisYear))),
                plays.listenedMs(window(StatsPeriod.Year(thisYear - 1))),
            ) { firstPlayedAt, current, previous ->
                val now = Instant.now(clock)
                val year = YearReviewRule.candidate(now, clock.zone, previous)
                val listened = if (year == thisYear) current else previous
                year.takeIf { YearReviewRule.isAvailable(now, clock.zone, firstPlayedAt, listened) }
            }.distinctUntilChanged()
        }

        private suspend fun calculate(events: List<StatPlay>): ListeningStats {
            val summary = ListeningStatsCalculator.calculate(events, clock.zone, ::genreName)
            val tracks = plays.tracks(summary.topTrackKeys.map { it.key })
            return ListeningStats(
                summary = summary,
                topTracks =
                    summary.topTrackKeys.mapNotNull { row ->
                        tracks[row.key]?.let { TrackPlayStat(it, row.plays, row.listenedMs) }
                    },
            )
        }

        private fun window(period: StatsPeriod): StatsWindow = StatsWindow.of(period, Instant.now(clock), clock.zone)

        private fun genreName(raw: String): String = GenreCatalog.matchGenre(raw)?.title ?: raw.replaceFirstChar { it.uppercase() }
    }
