package com.lumen.music.playback

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.SourceConfig
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.usecase.TrackMatcher
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmartReplaceResolverTest {
    private val db: LumenDatabase = inMemoryDatabase()
    private val clock = MutableClock()
    private val original = testTrack(SourceId.SAAVN, "orig", title = "Believer", artist = "Imagine Dragons", durationMs = 204_000)
    private val match = testTrack(SourceId.YTMUSIC, "yt1", title = "Believer", artist = "Imagine Dragons", durationMs = 205_000)
    private val saavn = FakeMusicSource(SourceId.SAAVN, tracks = listOf(original))
    private val ytmusic = FakeMusicSource(SourceId.YTMUSIC, tracks = listOf(match))
    private val config = MutableStateFlow(SourceConfig())
    private val registry = MusicSourceRegistry(listOf(saavn, ytmusic), null, MutableStateFlow(false), config)
    private val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), FakeConnectivity(), clock)
    private val searches = mutableListOf<List<SourceId>>()
    private val matcher =
        TrackMatcher(
            search = { _, sources ->
                searches += sources
                sources.flatMap { id -> listOf(saavn, ytmusic).first { it.id == id }.tracks }
            },
            sources = { catalog.enabledSources() },
        )
    private var enabled = true
    private val events = PlaybackEvents()
    private val resolver = SmartReplaceResolver(db.trackAliasDao(), catalog, matcher, { enabled }, events, clock)

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_failedTrack_when_replace_then_matchesOnAnotherSourceAndSavesAlias() =
        runTest {
            val replaced = resolver.replace(original.key)

            assertThat(replaced?.key).isEqualTo(match.key)
            assertThat(searches).containsExactly(listOf(SourceId.YTMUSIC))
            assertThat(resolver.aliasFor(original.key)).isEqualTo(match.key)
            assertThat(db.trackAliasDao().get(original.key.value)?.score).isAtLeast(0.72)
            assertThat(db.trackDao().get(match.key.value)).isNotNull()
        }

    @Test
    fun given_savedAlias_when_replacedAgain_then_reusesItWithoutSearching() =
        runTest {
            resolver.replace(original.key)
            searches.clear()

            assertThat(resolver.replace(original.key)?.key).isEqualTo(match.key)
            assertThat(searches).isEmpty()
        }

    @Test
    fun given_aliasToDisabledSource_when_aliasFor_then_ignoresIt() =
        runTest {
            resolver.replace(original.key)

            config.value = SourceConfig(enabled = setOf(SourceId.SAAVN))

            assertThat(resolver.aliasFor(original.key)).isNull()
        }

    @Test
    fun given_reset_when_observing_then_aliasIsGone() =
        runTest {
            resolver.replace(original.key)
            assertThat(resolver.observeAlias(original.key).first()).isEqualTo(match.key)

            resolver.reset(original.key)

            assertThat(resolver.observeAlias(original.key).first()).isNull()
        }

    @Test
    fun given_smartReplaceOff_when_replace_then_returnsNull() =
        runTest {
            enabled = false

            assertThat(resolver.replace(original.key)).isNull()
            assertThat(searches).isEmpty()
        }

    @Test
    fun given_noGoodMatch_when_replace_then_returnsNullAndSavesNothing() =
        runTest {
            ytmusic.tracks = listOf(testTrack(SourceId.YTMUSIC, "x", title = "Thunder", artist = "Imagine Dragons"))

            assertThat(resolver.replace(original.key)).isNull()
            assertThat(db.trackAliasDao().get(original.key.value)).isNull()
        }
}
