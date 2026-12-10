package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.HiddenTrackEntity
import com.lumen.music.data.network.OfflineException
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogRepositoryTest {
    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private val connectivity = FakeConnectivity()
    private val fixtureMode = MutableStateFlow(false)
    private val audius =
        FakeMusicSource(
            SourceId.AUDIUS,
            tracks =
                listOf(
                    testTrack(SourceId.AUDIUS, "a1", "Glass Meridian", "Maro Venn"),
                    testTrack(SourceId.AUDIUS, "a2", "Apricot Receiver", "Iona Veyl"),
                ),
            artists = listOf(testArtist(SourceId.AUDIUS, "iona", "Iona Veyl")),
        )
    private val jamendo =
        FakeMusicSource(
            SourceId.JAMENDO,
            tracks =
                listOf(
                    testTrack(SourceId.JAMENDO, "j1", "Apricot Receiver (Radio Edit)", "IONA VEYL"),
                    testTrack(SourceId.JAMENDO, "j2", "Quiet Antenna", "Orris Fern"),
                ),
            artists = listOf(testArtist(SourceId.JAMENDO, "iona-j", "Iona Véyl"), testArtist(SourceId.JAMENDO, "orris", "Orris Fern")),
        )
    private val fixture = FakeMusicSource(SourceId.FIXTURE, tracks = listOf(testTrack(SourceId.FIXTURE, "f1", "Fixture Song")))
    private val registry = MusicSourceRegistry(listOf(audius, jamendo), fixture, fixtureMode)
    private val repository = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), connectivity, clock)

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_bothSources_when_trending_then_audiusFirstThenJamendoWithDuplicatesRemoved() =
        runTest {
            val result = repository.trending()

            assertThat(result.items.map { it.key.value }).containsExactly("audius:a1", "audius:a2", "jamendo:j2").inOrder()
            assertThat(result.isComplete).isTrue()
        }

    @Test
    fun given_jamendoDown_when_trending_then_returnsAudiusAndFlagsFailure() =
        runTest {
            jamendo.failure = SourceDownException()

            val result = repository.trending()

            assertThat(result.items.map { it.key.value }).containsExactly("audius:a1", "audius:a2").inOrder()
            assertThat(result.failedSources).containsExactly(SourceId.JAMENDO)
            assertThat(result.allFailed).isFalse()
        }

    @Test
    fun given_bothDown_when_trending_then_reportsAllFailed() =
        runTest {
            audius.failure = SourceDownException()
            jamendo.failure = SourceDownException()

            val result = repository.trending()

            assertThat(result.items).isEmpty()
            assertThat(result.allFailed).isTrue()
            assertThat(result.failedSources).containsExactly(SourceId.AUDIUS, SourceId.JAMENDO)
        }

    @Test
    fun given_hiddenTrack_when_trending_then_filtersItOut() =
        runTest {
            db.hiddenTrackDao().hide(HiddenTrackEntity("audius:a1", 0))

            assertThat(repository.trending().items.map { it.key.value }).doesNotContain("audius:a1")
        }

    @Test
    fun given_fixtureMode_when_trending_then_onlyFixtureSourceIsUsed() =
        runTest {
            fixtureMode.value = true

            val result = repository.trending()

            assertThat(result.items.map { it.key.value }).containsExactly("fixture:f1")
            assertThat(audius.calls).isEmpty()
            assertThat(jamendo.calls).isEmpty()
        }

    @Test
    fun given_genres_when_popularArtists_then_mergesAndDedupsByNormalizedName() =
        runTest {
            val result = repository.popularArtists(GenreCatalog.Genres.take(2))

            assertThat(result.items.map { it.name }).containsExactly("Iona Veyl", "Orris Fern").inOrder()
            assertThat(audius.calls.filter { it.startsWith("popularArtists") }).hasSize(2)
        }

    @Test
    fun given_keys_when_singleItemLookups_then_routeToTheOwningSource() =
        runTest {
            val artist = repository.artist("jamendo:orris")
            val tracks = repository.artistTracks("audius:iona")
            val uri = repository.streamUri(jamendo.tracks.first(), AudioQuality.Low)

            assertThat(artist?.name).isEqualTo("Orris Fern")
            assertThat(tracks.items).hasSize(2)
            assertThat(audius.calls).contains("artistTracks:iona")
            assertThat(uri).isEqualTo("https://stream/j1?q=Low")
            assertThat(repository.artist("unknown:x")).isNull()
        }

    @Test
    fun given_online_when_track_then_fetchesAndCachesSnapshot() =
        runTest {
            val key = audius.tracks.first().key

            val track = repository.track(key)

            assertThat(track?.title).isEqualTo("Glass Meridian")
            assertThat(db.trackDao().get(key.value)?.title).isEqualTo("Glass Meridian")
        }

    @Test
    fun given_offline_when_browsing_then_noNetworkCallsAndCachedTrackStillServed() =
        runTest {
            val key = audius.tracks.first().key
            repository.track(key)
            audius.calls.clear()
            connectivity.isOnline.value = false

            val trending = repository.trending()
            val artistTracks = repository.artistTracks("audius:iona")
            val cached = repository.track(key)

            assertThat(trending.offline).isTrue()
            assertThat(trending.allFailed).isTrue()
            assertThat(artistTracks.offline).isTrue()
            assertThat(cached?.title).isEqualTo("Glass Meridian")
            assertThat(repository.track(jamendo.tracks.last().key)).isNull()
            assertThat(audius.calls).isEmpty()
            assertThrows(OfflineException::class.java) { kotlinx.coroutines.runBlocking { repository.album("audius:x") } }
        }

    @Test
    fun given_sourceFailsOnLookup_when_track_then_fallsBackToCache() =
        runTest {
            val key = audius.tracks.first().key
            repository.track(key)
            audius.failure = SourceDownException()

            assertThat(repository.track(key)?.title).isEqualTo("Glass Meridian")
        }

    @Test
    fun given_tracks_when_remember_then_upsertsSnapshots() =
        runTest {
            repository.remember(jamendo.tracks + jamendo.tracks)

            assertThat(db.trackDao().getMany(jamendo.tracks.map { it.key.value })).hasSize(2)
            assertThat(
                db
                    .trackDao()
                    .observe("jamendo:j2")
                    .first()
                    ?.artistName,
            ).isEqualTo("Orris Fern")
        }
}
