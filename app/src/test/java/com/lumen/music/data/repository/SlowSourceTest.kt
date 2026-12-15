package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class SlowSourceTest {
    private val db = inMemoryDatabase()
    private val audius = FakeMusicSource(SourceId.AUDIUS, tracks = listOf(testTrack(SourceId.AUDIUS, "a", "Midnight", "Iona")))
    private val jamendo =
        FakeMusicSource(SourceId.JAMENDO, tracks = listOf(testTrack(SourceId.JAMENDO, "j", "Midnight Sun", "Orris")), searchDelayMs = 5_000)
    private val registry = MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false))
    private val search = SearchRepository(registry, db.searchHistoryDao(), FakeConnectivity(), MutableClock())
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), FakeConnectivity(), MutableClock())

    @After
    fun tearDown() = db.close()

    @Test
    fun given_oneSlowSource_when_searching_then_fastResultsShowFirst() =
        runTest {
            val start = testTimeSource.markNow()

            val first = search.topAsItArrives("midnight").first()

            assertThat(first.songs.map { it.title }).containsExactly("Midnight")
            assertThat(start.elapsedNow()).isLessThan(1_000.milliseconds)
        }

    @Test
    fun given_oneSlowSource_when_searchCompletes_then_bothSourcesAreIncluded() =
        runTest {
            val all = search.topAsItArrives("midnight").toList()

            assertThat(all).hasSize(2)
            assertThat(all.last().songs.map { it.title }).containsExactly("Midnight", "Midnight Sun")
        }

    @Test
    fun given_oneSourceDown_when_trendingArrives_then_lastResultFlagsIt() =
        runTest {
            jamendo.failure = SourceDownException()

            val all = catalog.trendingAsItArrives().toList()

            assertThat(all.last().items.map { it.title }).containsExactly("Midnight")
            assertThat(all.last().failedSources).containsExactly(SourceId.JAMENDO)
        }
}
