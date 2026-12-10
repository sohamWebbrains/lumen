package com.lumen.music.domain.usecase

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.Mix
import com.lumen.music.domain.model.MixKind
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.Track
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class BuildMixesUseCaseTest {
    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private val connectivity = FakeConnectivity()

    private fun genreTracks(
        source: SourceId,
        genre: String,
        count: Int = 20,
    ): List<Track> =
        List(count) {
            testTrack(source, "$genre-$it-${source.name}", title = "$genre ${source.name} $it", artist = "$genre artist $it", genre = genre)
        }

    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks =
                listOf(
                    "Lo-fi",
                    "Ambient",
                    "Jazz",
                    "World",
                    "House",
                    "Chill",
                    "Hip-Hop",
                    "R&B",
                ).flatMap { genreTracks(SourceId.AUDIUS, it) },
            fresh = genreTracks(SourceId.AUDIUS, "Jazz", 8) + genreTracks(SourceId.AUDIUS, "Metal", 8),
        )
    private val jamendo =
        FakeMusicSource(SourceId.JAMENDO, tracks = listOf("Lo-fi", "Jazz").flatMap { genreTracks(SourceId.JAMENDO, it, 10) })
    private val registry = MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false))
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), connectivity, clock)
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)
    private val library = LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    private val mixes = MixRepository(db.mixCacheDao(), db.trackDao(), clock)
    private val preferences = testPreferences(UserPreferences(selectedGenres = setOf("lofi", "ambient", "jazz")))
    private val useCase = BuildMixesUseCase(catalog, history, library, mixes, preferences, GenreCatalog(), connectivity, clock)

    @After
    fun tearDown() {
        db.close()
    }

    private fun List<Mix>.daily(number: Int) = first { it.kind == MixKind.Daily && it.number == number }

    @Test
    fun given_coldStart_when_built_then_dailyMixesFollowOnboardingGenres() =
        runTest {
            val built = useCase()

            assertThat(built.filter { it.kind == MixKind.Daily }.map { mix -> mix.genres.map { it.id } })
                .containsExactly(listOf("lofi", "ambient"), listOf("jazz", "world"), listOf("chill", "house"), listOf("hiphop", "rnb"))
                .inOrder()
            assertThat(built.daily(1).tracks).hasSize(Mix.TRACKS_PER_MIX)
            assertThat(
                built
                    .daily(1)
                    .tracks
                    .map { it.genre }
                    .toSet(),
            ).containsExactly("Lo-fi", "Ambient")
            assertThat(built.map { it.kind }).containsNoneOf(MixKind.OnRepeat, MixKind.Throwback)
            assertThat(
                built
                    .first { it.kind == MixKind.FreshFinds }
                    .tracks
                    .map { it.genre }
                    .toSet(),
            ).containsExactly("Jazz")
        }

    @Test
    fun given_builtToday_when_askedAgain_then_cacheServedWithoutNetwork() =
        runTest {
            val first = useCase()
            val callsAfterFirst = audius.calls.size

            val second = useCase()

            assertThat(audius.calls).hasSize(callsAfterFirst)
            assertThat(second.map { it.id }).isEqualTo(first.map { it.id })
            assertThat(second.daily(1).tracks).isEqualTo(first.daily(1).tracks)
            assertThat(second.daily(1).genres).isEqualTo(first.daily(1).genres)
        }

    @Test
    fun given_nextDay_when_built_then_mixesRebuiltInNewOrder() =
        runTest {
            val today = useCase()
            clock.instant = clock.instant.plus(Duration.ofDays(1))
            val callsBefore = audius.calls.size

            val tomorrow = useCase()

            assertThat(audius.calls.size).isGreaterThan(callsBefore)
            assertThat(tomorrow.daily(1).tracks).isNotEqualTo(today.daily(1).tracks)
            assertThat(mixes.cachedMixIds(mixes.today().minusDays(1))).isEmpty()
        }

    @Test
    fun given_offline_when_forcedRefresh_then_cachedMixesKept() =
        runTest {
            val cached = useCase()
            connectivity.isOnline.value = false

            val refreshed = useCase(forceRefresh = true)

            assertThat(refreshed.daily(1).tracks).isEqualTo(cached.daily(1).tracks)
        }

    @Test
    fun given_listeningHistory_when_built_then_topGenreLeadsAndPersonalTracksMixedIn() =
        runTest {
            val house = genreTracks(SourceId.AUDIUS, "House", 4)
            val start = clock.millis() - Duration.ofDays(2).toMillis()
            house.forEachIndexed { index, track ->
                repeat(3) { history.recordPlay(track, start + index * 1_000L + it, 60_000, true) }
            }

            val built = useCase()

            assertThat(
                built
                    .daily(1)
                    .genres
                    .first()
                    .id,
            ).isEqualTo("house")
            assertThat(built.daily(1).tracks.map { it.key }).containsAtLeastElementsIn(house.map { it.key })
        }

    @Test
    fun given_hiddenTrack_when_built_then_absentFromEveryMix() =
        runTest {
            val hidden = audius.tracks.first { it.genre == "Lo-fi" }
            library.hideTrack(hidden.key)

            val built = useCase()

            assertThat(built.flatMap { it.tracks }.map { it.key }).doesNotContain(hidden.key)
        }

    @Test
    fun given_enoughPlays_when_built_then_onRepeatAndThrowbackAppear() =
        runTest {
            val now = clock.millis()
            val recent = genreTracks(SourceId.AUDIUS, "Chill", 6)
            recent.forEach { history.recordPlay(it, now - Duration.ofDays(1).toMillis(), 60_000, true) }
            val old = genreTracks(SourceId.AUDIUS, "World", 5)
            old.forEach { history.recordPlay(it, now - Duration.ofDays(45).toMillis(), 60_000, true) }

            val built = useCase()

            assertThat(built.first { it.kind == MixKind.OnRepeat }.tracks.map { it.key }).containsExactlyElementsIn(recent.map { it.key })
            assertThat(built.first { it.kind == MixKind.Throwback }.tracks.map { it.key }).containsExactlyElementsIn(old.map { it.key })
        }
}
