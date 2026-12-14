package com.lumen.music.playback

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.media3.common.MediaMetadata
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.CatalogRepository
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeMusicSource
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
class PlaybackLibraryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private val library =
        LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), clock)
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)
    private val mixes = MixRepository(db.mixCacheDao(), db.trackDao(), clock)
    private val tree = LibraryBrowseTree(history, library, mixes, db.trackDao())
    private val a = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", durationMs = 200_000)
    private val b = testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian", durationMs = 100_000)

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_tracker_when_trackChanges_then_playEventRowHasListenedTime() =
        runTest {
            val tracker = PlaybackHistoryTracker(clock)
            tracker.onItemStarted(a, PlaybackContext("playlist", "local:p", "Mix"), isPlaying = true)
            clock.advanceMillis(42_000)
            val record = tracker.onItemStarted(b, null, isPlaying = true)!!

            history.recordPlay(record.track, record.startedAt, record.listenedMs, record.completed, record.context?.toPlayContext())

            val stats = history.topTracks(clock.instant().minus(Duration.ofDays(1)))
            assertThat(stats.single().track.key).isEqualTo(a.key)
            assertThat(stats.single().listenedMs).isEqualTo(42_000)
            assertThat(
                history
                    .recentContexts()
                    .first()
                    .single()
                    .key,
            ).isEqualTo("local:p")
        }

    @Test
    fun given_library_when_browsingRoot_then_offersRecentLikedAndMixes() =
        runTest {
            val root = tree.children(LibraryBrowseTree.ROOT, 0, 10)!!

            assertThat(tree.root.mediaMetadata.isBrowsable).isTrue()
            assertThat(
                root.map { it.mediaId },
            ).containsExactly(LibraryBrowseTree.RECENT, LibraryBrowseTree.LIKED, LibraryBrowseTree.MIXES).inOrder()
            assertThat(root.all { it.mediaMetadata.isBrowsable == true && it.mediaMetadata.isPlayable == false }).isTrue()
            assertThat(tree.children("unknown", 0, 10)).isNull()
        }

    @Test
    fun given_likesHistoryAndMixes_when_browsingFolders_then_returnsPlayableItemsPaged() =
        runTest {
            library.like(a)
            clock.advanceMillis(1)
            library.like(b)
            history.recordPlay(b, clock.millis(), 10_000, completed = false)
            mixes.save(mapOf("daily-mix-1" to listOf(a, b)))

            val liked = tree.children(LibraryBrowseTree.LIKED, 0, 10)!!
            val firstPage = tree.children(LibraryBrowseTree.LIKED, 0, 1)!!
            val secondPage = tree.children(LibraryBrowseTree.LIKED, 1, 1)!!
            val recent = tree.children(LibraryBrowseTree.RECENT, 0, 10)!!
            val mixFolders = tree.children(LibraryBrowseTree.MIXES, 0, 10)!!
            val mixTracks = tree.children(mixFolders.single().mediaId, 0, 10)!!

            assertThat(liked.map { it.mediaId }).containsExactly("jamendo:b", "audius:a").inOrder()
            assertThat(
                liked
                    .first()
                    .localConfiguration
                    ?.uri
                    .toString(),
            ).isEqualTo("lumen://jamendo/track/b")
            assertThat(MediaItemFactory.context(liked.first())?.type).isEqualTo(LibraryBrowseTree.LIKED)
            assertThat(firstPage.single().mediaId).isEqualTo("jamendo:b")
            assertThat(secondPage.single().mediaId).isEqualTo("audius:a")
            assertThat(recent.single().mediaId).isEqualTo("jamendo:b")
            assertThat(
                mixFolders
                    .single()
                    .mediaMetadata.title
                    .toString(),
            ).isEqualTo("Daily Mix 1")
            assertThat(mixFolders.single().mediaMetadata.mediaType).isEqualTo(MediaMetadata.MEDIA_TYPE_PLAYLIST)
            assertThat(mixTracks.map { it.mediaId }).containsExactly("audius:a", "jamendo:b").inOrder()
            assertThat(MediaItemFactory.context(mixTracks.first())?.label).isEqualTo("Playing from mix · Daily Mix 1")
            assertThat(
                tree
                    .item("audius:a")
                    ?.mediaMetadata
                    ?.title
                    .toString(),
            ).isEqualTo("Apricot Receiver")
            assertThat(tree.item("audius:missing")).isNull()
            assertThat(tree.tracks(listOf("jamendo:b", "missing", "audius:a")).map { it.key }).containsExactly(b.key, a.key).inOrder()
        }

    @Test
    fun given_state_when_buildingButtons_then_reflectLikeAndShuffle() {
        val idle = SessionButtons.buttons(liked = false, shuffle = false)
        val active = SessionButtons.buttons(liked = true, shuffle = true)

        assertThat(idle.map { it.icon }).containsExactly(CommandButton.ICON_HEART_UNFILLED, CommandButton.ICON_SHUFFLE_OFF).inOrder()
        assertThat(active.map { it.icon }).containsExactly(CommandButton.ICON_HEART_FILLED, CommandButton.ICON_SHUFFLE_ON).inOrder()
        assertThat(active.map { it.sessionCommand?.customAction })
            .containsExactly(SessionButtons.ACTION_TOGGLE_LIKE, SessionButtons.ACTION_TOGGLE_SHUFFLE)
            .inOrder()
        val commands = SessionButtons.sessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS)
        assertThat(commands.contains(SessionButtons.ToggleLike)).isTrue()
        assertThat(commands.contains(SessionButtons.ToggleShuffle)).isTrue()
    }

    @Test
    fun given_savedQueue_when_reloaded_then_roundTrips() {
        val store = SharedPrefsLastQueueStore(ApplicationProvider.getApplicationContext())
        val queue = SavedQueue(listOf("audius:a", "jamendo:b"), 1, 61_000, "playlist", "local:p", "Mix")

        assertThat(store.load()).isNull()
        store.save(queue)
        assertThat(store.load()).isEqualTo(queue)
        store.save(queue.copy(trackKeys = emptyList()))
        assertThat(store.load()).isNull()
    }

    @Test
    fun given_resolver_when_resolvingRepeatedly_then_cachesUntilRefreshOrExpiry() =
        runTest(UnconfinedTestDispatcher()) {
            val jamendo = FakeMusicSource(SourceId.JAMENDO, tracks = listOf(b))
            val registry = MusicSourceRegistry(listOf(FakeMusicSource(SourceId.AUDIUS), jamendo), null, MutableStateFlow(false))
            val catalog = CatalogRepository(registry, db.trackDao(), db.hiddenTrackDao(), FakeConnectivity(), clock)
            val prefs =
                UserPreferencesRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("p.preferences_pb") },
                )
            prefs.update { it.copy(streamQuality = AudioQuality.Low) }
            val resolver = CatalogStreamResolver(catalog, prefs, clock, ttl = Duration.ofMinutes(5))

            val first = resolver.resolve(StreamRequest(b.key), forceRefresh = false)
            resolver.resolve(StreamRequest(b.key), forceRefresh = false)
            resolver.resolve(StreamRequest(b.key), forceRefresh = true)
            resolver.invalidate(b.key)
            resolver.resolve(StreamRequest(b.key), forceRefresh = false)
            clock.advanceMillis(Duration.ofMinutes(6).toMillis())
            resolver.resolve(StreamRequest(b.key), forceRefresh = false)

            assertThat(first).isEqualTo("https://stream/b?q=Low")
            assertThat(jamendo.calls.count { it.startsWith("stream:") }).isEqualTo(4)
            assertThrows(StreamUnavailableException::class.java) {
                kotlinx.coroutines.runBlocking { resolver.resolve(StreamRequest(TrackKey("spotify:x")), forceRefresh = false) }
            }
        }
}
