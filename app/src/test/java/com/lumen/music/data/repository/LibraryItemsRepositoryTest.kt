package com.lumen.music.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.CollectionKind
import com.lumen.music.domain.model.LibraryFilter
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.domain.model.SavedCollection
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeCoverFiles
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryItemsRepositoryTest {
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
    private val collections = SavedCollectionRepository(db.savedCollectionDao(), clock)
    private val history = HistoryRepository(db.trackDao(), db.playEventDao(), clock)
    private val covers = FakeCoverFiles()
    private val repository = LibraryItemsRepository(db.libraryDao(), covers)

    private val apricot = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl")
    private val meridian = testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian", artist = "Maro Venn")

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seed(): Map<String, String> {
        val afterglow = library.createPlaylist("Afterglow Index", tracks = listOf(apricot, meridian))
        clock.advanceMillis(1_000)
        library.follow(testArtist(SourceId.AUDIUS, "iona", name = "Iona Veyl"))
        clock.advanceMillis(1_000)
        collections.save(
            SavedCollection("jamendo:hp", CollectionKind.Album, "Hollow Prism", "Maro Venn", "https://img/hp", SourceId.JAMENDO),
        )
        clock.advanceMillis(1_000)
        collections.save(SavedCollection("audius:dr", CollectionKind.Playlist, "Dune Register", "Moth Vale", null, SourceId.AUDIUS))
        clock.advanceMillis(1_000)
        val lowSun = library.createPlaylist("Low Sun Club")
        clock.advanceMillis(1_000)
        return mapOf("afterglow" to afterglow, "lowSun" to lowSun)
    }

    @Test
    fun given_playlistsSavesAndFollows_when_listed_then_unionCarriesKindsCountsAndArt() =
        runTest {
            seed()

            val items = repository.items(null, LibrarySort.RecentlyAdded).first()

            assertThat(items.map { it.title })
                .containsExactly("Low Sun Club", "Dune Register", "Hollow Prism", "Iona Veyl", "Afterglow Index")
                .inOrder()
            val afterglow = items.first { it.title == "Afterglow Index" }
            assertThat(afterglow.kind).isEqualTo(LibraryItemKind.Playlist)
            assertThat(afterglow.local).isTrue()
            assertThat(afterglow.key).isEqualTo("local:pl-1")
            assertThat(afterglow.trackCount).isEqualTo(2)
            val album = items.first { it.title == "Hollow Prism" }
            assertThat(album.kind).isEqualTo(LibraryItemKind.Album)
            assertThat(album.creator).isEqualTo("Maro Venn")
            assertThat(album.artwork).isEqualTo("https://img/hp")
            assertThat(items.first { it.title == "Iona Veyl" }.kind).isEqualTo(LibraryItemKind.Artist)
            assertThat(items.first { it.title == "Dune Register" }.kind).isEqualTo(LibraryItemKind.Playlist)
        }

    @Test
    fun given_filters_when_listed_then_onlyThatKindReturns() =
        runTest {
            seed()

            assertThat(repository.items(LibraryFilter.Playlists, LibrarySort.Alphabetical).first().map { it.title })
                .containsExactly("Afterglow Index", "Dune Register", "Low Sun Club")
                .inOrder()
            assertThat(repository.items(LibraryFilter.Albums, LibrarySort.Alphabetical).first().map { it.title })
                .containsExactly("Hollow Prism")
            assertThat(repository.items(LibraryFilter.Artists, LibrarySort.Alphabetical).first().map { it.title })
                .containsExactly("Iona Veyl")
        }

    @Test
    fun given_sortOrders_when_listed_then_alphabeticalCreatorAndRecentsApply() =
        runTest {
            seed()
            history.recordPlay(apricot, clock.millis() + 10_000, 30_000, true, PlayContext("album", "jamendo:hp"))

            assertThat(repository.items(null, LibrarySort.Alphabetical).first().map { it.title })
                .containsExactly("Afterglow Index", "Dune Register", "Hollow Prism", "Iona Veyl", "Low Sun Club")
                .inOrder()
            assertThat(repository.items(null, LibrarySort.Creator).first().map { it.title })
                .containsExactly("Afterglow Index", "Iona Veyl", "Low Sun Club", "Hollow Prism", "Dune Register")
                .inOrder()
            assertThat(repository.items(null, LibrarySort.Recents).first().map { it.title })
                .containsExactly("Hollow Prism", "Low Sun Club", "Dune Register", "Iona Veyl", "Afterglow Index")
                .inOrder()
        }

    @Test
    fun given_pinnedItems_when_listed_then_pinnedComeFirstInEverySort() =
        runTest {
            seed()
            val items = repository.items(null, LibrarySort.Alphabetical).first()
            repository.setPinned(items.first { it.title == "Low Sun Club" }, true)
            repository.setPinned(items.first { it.title == "Iona Veyl" }, true)

            LibrarySort.entries.forEach { sort ->
                val sorted = repository.items(null, sort).first()
                assertThat(sorted.take(2).map { it.title }).containsExactly("Iona Veyl", "Low Sun Club")
                assertThat(sorted.take(2).all { it.pinned }).isTrue()
            }
            assertThat(
                repository
                    .items(null, LibrarySort.Alphabetical)
                    .first()
                    .take(2)
                    .map { it.title },
            ).containsExactly("Iona Veyl", "Low Sun Club")
                .inOrder()

            repository.setPinned(repository.items(null, LibrarySort.Alphabetical).first().first(), false)
            assertThat(
                repository
                    .items(null, LibrarySort.Alphabetical)
                    .first()
                    .first()
                    .title,
            ).isEqualTo("Low Sun Club")
        }

    @Test
    fun given_likesAndFollows_when_changed_then_flowUpdatesImmediately() =
        runTest {
            repository.items(null, LibrarySort.Recents).test {
                assertThat(awaitItem()).isEmpty()
                library.follow(testArtist(SourceId.AUDIUS, "iona", name = "Iona Veyl"))
                assertThat(awaitItem().map { it.title }).containsExactly("Iona Veyl")
                collections.save(SavedCollection("audius:dr", CollectionKind.Playlist, "Dune Register", null, null, SourceId.AUDIUS))
                assertThat(awaitItem().map { it.title }).containsExactly("Dune Register", "Iona Veyl")
                library.unfollow("audius:iona")
                assertThat(awaitItem().map { it.title }).containsExactly("Dune Register")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun given_items_when_removed_then_eachKindLeavesLibraryAndCoverIsDeleted() =
        runTest {
            val ids = seed()
            library.updatePlaylist(ids.getValue("afterglow"), "Afterglow Index", null, "file:///covers/a.img")
            val items = repository.items(null, LibrarySort.Alphabetical).first()

            items.filter { it.title in setOf("Afterglow Index", "Iona Veyl", "Hollow Prism") }.forEach { repository.remove(it) }

            assertThat(repository.items(null, LibrarySort.Alphabetical).first().map { it.title })
                .containsExactly("Dune Register", "Low Sun Club")
                .inOrder()
            assertThat(covers.deleted).containsExactly("file:///covers/a.img")
            assertThat(db.playlistDao().entries(ids.getValue("afterglow"))).isEmpty()
        }

    @Test
    fun given_playEvents_when_historyRead_then_groupedByTrackAndContextNewestFirst() =
        runTest {
            val start = clock.millis()
            history.recordPlay(apricot, start, 10_000, false, PlayContext("playlist", "local:pl-1"))
            history.recordPlay(apricot, start + 1_000, 10_000, false, PlayContext("playlist", "local:pl-1"))
            history.recordPlay(meridian, start + 2_000, 10_000, false, null)
            history.recordPlay(apricot, start + 3_000, 10_000, false, PlayContext("album", "jamendo:hp"))

            val entries = repository.history().first()

            assertThat(entries.map { it.track.key to it.playedAt })
                .containsExactly(apricot.key to start + 3_000, meridian.key to start + 2_000, apricot.key to start + 1_000)
                .inOrder()
            assertThat(entries.first().contextKey).isEqualTo("jamendo:hp")
            history.clear()
            assertThat(repository.history().first()).isEmpty()
        }
}
