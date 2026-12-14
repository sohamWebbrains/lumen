package com.lumen.music.data.local.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.MixRepository
import com.lumen.music.data.repository.PlayContext
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.stats.StatsWindow
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class LumenDatabaseTest {
    private val db = inMemoryDatabase()
    private val clock = MutableClock()
    private var ids = 0
    private val library =
        LibraryRepository(
            trackDao = db.trackDao(),
            likeDao = db.likeDao(),
            playlistDao = db.playlistDao(),
            followDao = db.followDao(),
            hiddenTrackDao = db.hiddenTrackDao(),
            clock = clock,
            newId = { "pl-${++ids}" },
        )
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)

    private val a = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl", genre = "Lo-fi")
    private val b = testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian", artist = "Maro Venn", genre = "Electronic")
    private val c = testTrack(SourceId.AUDIUS, "c", title = "Silt in Stereo", artist = "Senn Tavi", genre = "Lo-fi")
    private val d = testTrack(SourceId.AUDIUS, "d", title = "Quiet Antenna", artist = "Iona Veyl", genre = "Ambient")

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun given_tracks_when_likeAndUnlike_then_flowsReflectNewestFirst() =
        runTest {
            library.isLiked(a.key).test {
                assertThat(awaitItem()).isFalse()
                library.like(a)
                assertThat(awaitItem()).isTrue()
                clock.advanceMillis(1_000)
                library.like(b)
                library.like(a)
                assertThat(library.likedTracks.first().map { it.key }).containsExactly(b.key, a.key).inOrder()
                library.unlike(a.key)
                assertThat(awaitItem()).isFalse()
                cancelAndIgnoreRemainingEvents()
            }
            assertThat(library.likedCount.first()).isEqualTo(1)
            assertThat(library.toggleLike(b)).isFalse()
            assertThat(library.toggleLike(b)).isTrue()
        }

    @Test
    fun given_likedTrack_when_readBack_then_snapshotKeepsAllFields() =
        runTest {
            library.like(a)

            val stored = library.likedTracks.first().single()

            assertThat(stored).isEqualTo(a)
        }

    @Test
    fun given_playlist_when_addingMovingAndRemoving_then_positionsStayDense() =
        runTest {
            val id = library.createPlaylist("Aperture Hours", "  ", listOf(a, b))
            assertThat(library.addToPlaylist(id, listOf(b, c, d))).isEqualTo(2)

            library.movePlaylistTrack(id, from = 0, to = 3)
            assertThat(
                library
                    .playlist(id)
                    .first()!!
                    .tracks
                    .map { it.key },
            ).containsExactly(b.key, c.key, d.key, a.key).inOrder()

            library.movePlaylistTrack(id, from = 3, to = 1)
            assertThat(
                library
                    .playlist(id)
                    .first()!!
                    .tracks
                    .map { it.key },
            ).containsExactly(b.key, a.key, c.key, d.key).inOrder()

            library.removeFromPlaylist(id, position = 0)
            val playlist = library.playlist(id).first()!!
            assertThat(playlist.tracks.map { it.key }).containsExactly(a.key, c.key, d.key).inOrder()
            assertThat(playlist.key).isEqualTo("local:$id")
            assertThat(playlist.source).isEqualTo(SourceId.LOCAL)
            assertThat(playlist.description).isNull()
            assertThat(db.playlistDao().entries(id).map { it.position }).containsExactly(0, 1, 2).inOrder()

            library.movePlaylistTrack(id, from = 0, to = 9)
            assertThat(db.playlistDao().entries(id).map { it.trackKey }).containsExactly(a.key.value, c.key.value, d.key.value).inOrder()
        }

    @Test
    fun given_playlists_when_summarised_then_pinnedFirstWithCountsAndArt() =
        runTest {
            val first = library.createPlaylist("First", tracks = listOf(a))
            clock.advanceMillis(10)
            val second = library.createPlaylist("Second", tracks = listOf(b, c))
            library.setPinned(first, true)

            val summaries = library.playlists.first()

            assertThat(summaries.map { it.id }).containsExactly(first, second).inOrder()
            assertThat(summaries.map { it.trackCount }).containsExactly(1, 2).inOrder()
            assertThat(summaries.last().artwork.best).isEqualTo(b.artwork.medium)
            assertThat(library.playlistsContaining(b.key).first()).containsExactly(second)

            library.updatePlaylist(second, "Renamed", "desc", "content://cover")
            assertThat(
                library.playlists
                    .first()
                    .last()
                    .title,
            ).isEqualTo("Renamed")
            library.deletePlaylist(second)
            assertThat(library.playlists.first().map { it.id }).containsExactly(first)
            assertThat(db.playlistDao().entries(second)).isEmpty()
        }

    @Test
    fun given_playEvents_when_aggregating_then_ranksTracksArtistsAndGenres() =
        runTest {
            val start = clock.millis()
            history.recordPlay(a, start, 200_000, completed = true, PlayContext("playlist", "local:p1"))
            history.recordPlay(a, start + 1, 100_000, completed = false, PlayContext("playlist", "local:p1"))
            history.recordPlay(d, start + 2, 50_000, completed = false, PlayContext("album", "jamendo:al"))
            history.recordPlay(b, start + 3, 300_000, completed = true)
            history.recordPlay(c, start + 4, 10_000, completed = false)
            history.recordPlay(c, start - Duration.ofDays(40).toMillis(), 99_000, completed = true)
            val since = clock.instant().minus(Duration.ofDays(30))

            val topTracks = history.topTracks(since, limit = 10)
            val topArtists = history.topArtists(since, limit = 10)
            val topGenres = history.topGenres(since, limit = 10)

            assertThat(topTracks.first().track.key).isEqualTo(a.key)
            assertThat(topTracks.first().plays).isEqualTo(2)
            assertThat(topTracks.first().listenedMs).isEqualTo(300_000)
            assertThat(topTracks.first { it.track.key == c.key }.plays).isEqualTo(1)
            assertThat(topArtists.first().artistName).isEqualTo("Iona Veyl")
            assertThat(topArtists.first().plays).isEqualTo(3)
            assertThat(topGenres.map { it.genre to it.plays }.first()).isEqualTo("Lo-fi" to 3)
            assertThat(
                PlayStatsRepository(db.trackDao(), db.playEventDao()).listenedMs(StatsWindow(since.toEpochMilli(), Long.MAX_VALUE)).first(),
            ).isEqualTo(660_000)
            assertThat(history.recentlyPlayed(10).first().map { it.track.key }).containsExactly(c.key, b.key, d.key, a.key).inOrder()
            assertThat(history.recentContexts(10).first().map { it.key }).containsExactly("jamendo:al", "local:p1").inOrder()
        }

    @Test
    fun given_oldPlays_when_throwback_then_returnsTracksNotPlayedRecently() =
        runTest {
            val now = clock.millis()
            history.recordPlay(a, now - Duration.ofDays(60).toMillis(), 1, completed = true)
            history.recordPlay(b, now - Duration.ofDays(60).toMillis(), 1, completed = true)
            history.recordPlay(b, now - Duration.ofDays(2).toMillis(), 1, completed = true)
            history.recordPlay(c, now - Duration.ofDays(1).toMillis(), 1, completed = true)

            val throwback = history.throwback(clock.instant().minus(Duration.ofDays(30)), clock.instant().minus(Duration.ofDays(14)))

            assertThat(throwback.map { it.key }).containsExactly(a.key)
        }

    @Test
    fun given_follows_when_followingAndUnfollowing_then_listUpdates() =
        runTest {
            val iona = testArtist(SourceId.AUDIUS, "iona", "Iona Veyl")
            val maro = testArtist(SourceId.JAMENDO, "maro", "Maro Venn")

            library.followAll(listOf(iona, maro))
            library.follow(iona)
            assertThat(library.followedArtists.first().map { it.name }).containsExactly("Iona Veyl", "Maro Venn")
            assertThat(library.isFollowing(iona.key).first()).isTrue()

            library.unfollow(iona.key)
            assertThat(library.followedArtists.first().map { it.key }).containsExactly(maro.key)
        }

    @Test
    fun given_hiddenTracks_when_hidingAndUnhiding_then_keysUpdate() =
        runTest {
            library.hideTrack(a.key)
            library.hideTrack(b.key)
            library.unhideTrack(a.key)

            assertThat(library.hiddenKeys.first()).containsExactly(b.key.value)
        }

    @Test
    fun given_searchHistory_when_savingQueries_then_newestFirstDedupedAndTrimmed() =
        runTest {
            val search =
                SearchRepository(
                    MusicSourceRegistry(emptyList(), null, MutableStateFlow(false)),
                    db.searchHistoryDao(),
                    FakeConnectivity(),
                    clock,
                )
            repeat(55) { index ->
                clock.advanceMillis(1)
                search.saveQuery("query $index")
            }
            clock.advanceMillis(1)
            search.saveQuery("  query 3 ")
            search.saveQuery("   ")

            val recent = search.recentQueries(limit = 3).first()

            assertThat(recent).containsExactly("query 3", "query 54", "query 53").inOrder()
            assertThat(search.recentQueries(limit = 100).first()).hasSize(SearchRepository.HISTORY_KEEP)
            search.removeQuery("query 3")
            assertThat(search.recentQueries(limit = 1).first()).containsExactly("query 54")
            search.clearHistory()
            assertThat(search.recentQueries().first()).isEmpty()
        }

    @Test
    fun given_mixes_when_savedForToday_then_readBackInOrderAndOldDaysPurged() =
        runTest {
            val mixes = MixRepository(db.mixCacheDao(), db.trackDao(), clock)
            val yesterday = LocalDate.parse("2026-12-09")
            mixes.save(mapOf("daily-1" to listOf(d)), yesterday)

            mixes.save(mapOf("daily-1" to listOf(c, a, b), "on-repeat" to listOf(a)))

            assertThat(mixes.cached("daily-1")?.map { it.key }).containsExactly(c.key, a.key, b.key).inOrder()
            assertThat(mixes.cachedMixIds()).containsExactly("daily-1", "on-repeat")
            assertThat(mixes.cached("daily-1", yesterday)).isNull()
            assertThat(mixes.cached("missing")).isNull()
        }

    @Test
    fun given_notifications_when_markingRead_then_unreadCountDrops() =
        runTest {
            val dao = db.notificationDao()
            val first =
                dao.insert(
                    NotificationEntity(
                        type = "release",
                        title = "New",
                        body = "b",
                        artKey = null,
                        targetRoute = null,
                        createdAt = 1,
                        read = false,
                    ),
                )
            dao.insert(
                NotificationEntity(
                    type = "release",
                    title = "Newer",
                    body = "b",
                    artKey = null,
                    targetRoute = null,
                    createdAt = 2,
                    read = false,
                ),
            )

            dao.markRead(first)
            assertThat(dao.observeUnreadCount().first()).isEqualTo(1)
            assertThat(dao.observeAll().first().map { it.title }).containsExactly("Newer", "New").inOrder()
            dao.markAllRead()
            assertThat(dao.observeUnreadCount().first()).isEqualTo(0)
        }
}
