package com.lumen.music.domain.usecase

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.StatsPeriod
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class ListeningStatsUseCaseTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val db = inMemoryDatabase()
    private val clock = MutableClock(Instant.parse("2026-12-14T10:00:00Z"), zone)
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)
    private val stats = ListeningStatsUseCase(PlayStatsRepository(db.trackDao(), db.playEventDao()), clock)

    private val apricot = testTrack(SourceId.AUDIUS, "1", "Apricot Receiver", "Iona Veyl", genre = "Lo-Fi")
    private val meridian = testTrack(SourceId.AUDIUS, "2", "Glass Meridian", "Iona Veyl", genre = "Lo-Fi")
    private val silt = testTrack(SourceId.JAMENDO, "3", "Silt in Stereo", "Maro Venn", genre = "jazz")
    private val antenna = testTrack(SourceId.SAAVN, "4", "Quiet Antenna", "Senn Tavi", genre = null)

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun play(
        track: Track,
        at: String,
        minutes: Int,
    ) {
        val startedAt =
            LocalDateTime
                .parse(at)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        history.recordPlay(track, startedAt, minutes * 60_000L, completed = true)
    }

    private suspend fun seed() {
        play(silt, "2025-12-31T23:59:00", 40)
        play(apricot, "2026-01-01T00:01:00", 10)
        play(apricot, "2026-11-14T21:00:00", 7)
        play(meridian, "2026-11-15T21:00:00", 5)
        play(silt, "2026-12-12T09:00:00", 12)
        play(antenna, "2026-12-13T21:30:00", 20)
        play(apricot, "2026-12-14T08:00:00", 6)
    }

    @Test
    fun given_seededEvents_when_eachPeriodObserved_then_matchesHandCountedTotals() =
        runBlocking {
            seed()

            assertThat(
                stats
                    .observe(StatsPeriod.Last30Days)
                    .first()
                    .summary.minutes,
            ).isEqualTo(43)
            assertThat(
                stats
                    .observe(StatsPeriod.ThisYear)
                    .first()
                    .summary.minutes,
            ).isEqualTo(60)
            assertThat(
                stats
                    .observe(StatsPeriod.AllTime)
                    .first()
                    .summary.minutes,
            ).isEqualTo(100)
            assertThat(
                stats
                    .observe(StatsPeriod.Year(2025))
                    .first()
                    .summary.minutes,
            ).isEqualTo(40)
        }

    @Test
    fun given_seededEvents_when_thisYearObserved_then_rankingsMatchHandCount() =
        runBlocking {
            seed()

            val year = stats.observe(StatsPeriod.ThisYear).first()

            assertThat(year.summary.topArtists.map { it.artistName to it.listenedMs / 60_000 })
                .containsExactly("Iona Veyl" to 28L, "Senn Tavi" to 20L, "Maro Venn" to 12L)
                .inOrder()
            assertThat(year.topTracks.map { Triple(it.track.title, it.plays, it.listenedMs / 60_000) })
                .containsExactly(
                    Triple("Apricot Receiver", 3, 23L),
                    Triple("Quiet Antenna", 1, 20L),
                    Triple("Silt in Stereo", 1, 12L),
                    Triple("Glass Meridian", 1, 5L),
                ).inOrder()
            assertThat(year.summary.topGenre?.name).isEqualTo("Lo-fi")
            assertThat(year.summary.topGenre?.listenedMs).isEqualTo(28 * 60_000L)
            assertThat(year.summary.longestStreakDays).isEqualTo(3)
            assertThat(year.summary.busiestHour).isEqualTo(21)
        }

    @Test
    fun given_openStats_when_newPlayRecorded_then_updates() =
        runBlocking {
            stats.observe(StatsPeriod.ThisYear).test {
                assertThat(awaitItem().summary.minutes).isEqualTo(0)
                play(apricot, "2026-12-14T08:00:00", 6)
                assertThat(awaitItem().summary.minutes).isEqualTo(6)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun given_history_when_reviewYearObserved_then_followsTheCalendar() =
        runBlocking {
            assertThat(stats.reviewYear().first()).isNull()
            seed()

            assertThat(stats.reviewYear().first()).isEqualTo(2026)
            clock.instant = Instant.parse("2027-01-05T10:00:00Z")
            assertThat(stats.reviewYear().first()).isEqualTo(2026)
            clock.instant = Instant.parse("2027-02-05T10:00:00Z")
            assertThat(stats.reviewYear().first()).isNull()
        }
}
