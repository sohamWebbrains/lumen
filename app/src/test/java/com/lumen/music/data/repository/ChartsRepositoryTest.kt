package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.source.MusicSource
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceConfig
import com.lumen.music.domain.model.Playlist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testPlaylist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class ChartsRepositoryTest {
    private val db: LumenDatabase = inMemoryDatabase()
    private val clock = MutableClock()
    private val yt = ChartSource(SourceId.YTMUSIC, (1..3).map { testPlaylist(SourceId.YTMUSIC, "y$it", title = "YT $it") })
    private val saavn = ChartSource(SourceId.SAAVN, (1..2).map { testPlaylist(SourceId.SAAVN, "s$it", title = "Saavn $it") })
    private val audius = FakeMusicSource(SourceId.AUDIUS)
    private val config = MutableStateFlow(SourceConfig())
    private val registry = MusicSourceRegistry(listOf(audius, saavn, yt), null, MutableStateFlow(false), config)
    private val connectivity = FakeConnectivity()
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), connectivity, clock)
    private val charts = ChartsRepository(catalog, db.chartCacheDao(), clock) { "IN" }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_twoChartSources_when_loading_then_interleavesInPriorityOrder() =
        runTest {
            config.value = SourceConfig(priority = listOf(SourceId.SAAVN, SourceId.YTMUSIC))

            val result = charts.charts()

            assertThat(result.map { it.title }).containsExactly("Saavn 1", "YT 1", "Saavn 2", "YT 2", "YT 3").inOrder()
            assertThat(yt.regions).containsExactly("IN")
        }

    @Test
    fun given_cachedToday_when_loadingAgain_then_skipsTheNetwork() =
        runTest {
            charts.charts()

            val again = charts.charts()

            assertThat(yt.calls).isEqualTo(1)
            assertThat(again.map { it.key }).contains("ytmusic:y1")
            assertThat(again.first { it.key == "ytmusic:y1" }.source).isEqualTo(SourceId.YTMUSIC)
        }

    @Test
    fun given_nextDayAndSourceFails_when_loading_then_fallsBackToLastCachedCharts() =
        runTest {
            charts.charts()
            clock.instant = clock.instant.plus(Duration.ofDays(1))
            yt.failure = IOException("down")

            val result = charts.charts()

            assertThat(yt.calls).isEqualTo(2)
            assertThat(result.map { it.title }).containsAtLeast("YT 1", "YT 2", "YT 3")
        }

    @Test
    fun given_disabledSource_when_loading_then_itsChartsAreLeftOut() =
        runTest {
            config.value = SourceConfig(enabled = setOf(SourceId.AUDIUS, SourceId.SAAVN))

            assertThat(charts.charts().map { it.source }.toSet()).containsExactly(SourceId.SAAVN)
            assertThat(yt.calls).isEqualTo(0)
        }

    @Test
    fun given_lists_when_interleaved_then_alternates() {
        assertThat(ChartsRepository.interleave(listOf(listOf(1, 3, 5), listOf(2)))).containsExactly(1, 2, 3, 5).inOrder()
    }

    private class ChartSource(
        id: SourceId,
        private val playlists: List<Playlist>,
        private val delegate: FakeMusicSource = FakeMusicSource(id),
    ) : MusicSource by delegate {
        var calls = 0
        var failure: Throwable? = null
        val regions = mutableListOf<String>()

        override suspend fun charts(region: String): List<Playlist> {
            calls++
            regions += region
            failure?.let { throw it }
            return playlists
        }
    }
}
