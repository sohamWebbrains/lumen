package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.db.LyricsOverrideDao
import com.lumen.music.data.local.db.LyricsOverrideEntity
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.lrclib.LrclibApi
import com.lumen.music.data.source.lrclib.LrclibLyricsProvider
import com.lumen.music.domain.model.LyricLine
import com.lumen.music.domain.model.Lyrics
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.RoutingDispatcher
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Test

class LyricsRepositoryTest {
    private val routes = RoutingDispatcher(emptyMap())
    private val server = MockWebServer().apply { dispatcher = routes }.apply { start() }
    private val lrclib = LrclibLyricsProvider(retrofitApi(server.url("/").toString(), testClient().build(), LrclibApi::class.java))
    private val audius = FakeMusicSource(SourceId.AUDIUS)
    private val jamendo = FakeMusicSource(SourceId.JAMENDO)
    private val connectivity = FakeConnectivity()
    private val overrides = FakeOverrideDao()
    private val repository =
        LyricsRepository(MusicSourceRegistry(listOf(audius, jamendo), null, MutableStateFlow(false)), lrclib, connectivity, overrides)

    private val apricot = testTrack(SourceId.JAMENDO, "1", title = "Apricot Receiver", artist = "Iona Veyl", durationMs = 201_000)

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun route(
        path: String,
        fixture: String,
    ) {
        routes.inline[path] =
            jsonResponse(
                com.lumen.music.testutil.ApiFixtures
                    .read(fixture),
            )
    }

    @Test
    fun given_lrclibHasSynced_when_lyrics_then_lrclibWinsOverSource() =
        runTest {
            route("/api/get", "lrclib/get_hit.json")
            jamendo.lyrics = Lyrics(listOf(LyricLine(null, "from jamendo")), synced = false, provider = "Jamendo")

            val lyrics = repository.lyrics(apricot)

            assertThat(lyrics?.provider).isEqualTo("LRCLIB")
            assertThat(lyrics?.synced).isTrue()
            assertThat(jamendo.calls).isEmpty()
        }

    @Test
    fun given_exactMiss_when_lyrics_then_searchPicksBestSyncedMatch() =
        runTest {
            route("/api/search", "lrclib/search_hit.json")

            val lyrics = repository.lyrics(apricot)

            assertThat(lyrics?.synced).isTrue()
            assertThat(lyrics?.lines?.first()?.text).isEqualTo("Static on the window")
        }

    @Test
    fun given_lrclibHasNothing_when_lyrics_then_usesTheTracksOwnSource() =
        runTest {
            jamendo.lyrics = Lyrics(listOf(LyricLine(null, "from jamendo")), synced = false, provider = "Jamendo")

            val lyrics = repository.lyrics(apricot)

            assertThat(lyrics?.provider).isEqualTo("Jamendo")
        }

    @Test
    fun given_onlyPlainLrclibAndNoSource_when_lyrics_then_usesPlainLrclib() =
        runTest {
            route("/api/get", "lrclib/get_plain.json")
            jamendo.failure = SourceDownException()

            val lyrics =
                repository.lyrics(
                    testTrack(SourceId.JAMENDO, "4", title = "Quiet Field", artist = "Moss Arc", durationMs = 180_000),
                )

            assertThat(lyrics?.provider).isEqualTo("LRCLIB")
            assertThat(lyrics?.synced).isFalse()
        }

    @Test
    fun given_everythingMisses_when_lyrics_then_returnsNullAndCaches() =
        runTest {
            jamendo.failure = SourceDownException()

            assertThat(repository.lyrics(apricot)).isNull()
            val before = routes.requests.size
            assertThat(repository.lyrics(apricot)).isNull()
            assertThat(routes.requests.size).isEqualTo(before)
        }

    @Test
    fun given_offline_when_lyrics_then_returnsNullWithoutNetwork() =
        runTest {
            connectivity.isOnline.value = false

            assertThat(repository.lyrics(apricot)).isNull()
            assertThat(jamendo.calls).isEmpty()
            assertThat(routes.requests).isEmpty()
        }

    @Test
    fun given_userChoseLyrics_when_lyrics_then_loadsChosenIdFirst() =
        runTest {
            route("/api/get/2001", "lrclib/get_hit.json")
            route("/api/get", "lrclib/get_plain.json")
            repository.lyrics(apricot)

            repository.choose(apricot.key, 2001)
            val lyrics = repository.lyrics(apricot)

            assertThat(lyrics?.synced).isTrue()
            assertThat(routes.requests.map { it.requestUrl?.encodedPath }).contains("/api/get/2001")
            assertThat(overrides.rows[apricot.key.value]?.lrclibId).isEqualTo(2001)
        }

    @Test
    fun given_offsetSteps_when_adjusted_then_isSavedAndClamped() =
        runTest {
            repository.adjustOffset(apricot.key, 500)
            repository.adjustOffset(apricot.key, 500)
            assertThat(repository.offset(apricot.key).first()).isEqualTo(1000)

            repeat(40) { repository.adjustOffset(apricot.key, -500) }
            assertThat(repository.offset(apricot.key).first()).isEqualTo(-10_000)
        }

    @Test
    fun given_searchQuery_when_search_then_returnsSyncedCandidatesFirst() =
        runTest {
            route("/api/search", "lrclib/search_hit.json")

            val found = repository.search("apricot receiver")

            assertThat(found.map { it.id }).containsExactly(2002L, 2001L)
            assertThat(found.all { it.synced }).isTrue()
            assertThat(routes.lastRequestTo("/api/search").requestUrl?.queryParameter("q")).isEqualTo("apricot receiver")
        }

    private class FakeOverrideDao : LyricsOverrideDao {
        val rows = mutableMapOf<String, LyricsOverrideEntity>()
        private val flow = MutableStateFlow<Map<String, LyricsOverrideEntity>>(emptyMap())

        override suspend fun get(trackKey: String): LyricsOverrideEntity? = rows[trackKey]

        override fun observe(trackKey: String): Flow<LyricsOverrideEntity?> = flow.map { it[trackKey] }

        override suspend fun upsert(entity: LyricsOverrideEntity) {
            rows[entity.trackKey] = entity
            flow.value = rows.toMap()
        }
    }
}
