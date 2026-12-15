package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.HomeShelf
import com.lumen.music.domain.model.ShelfItem
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class HomeSnapshotStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock(Instant.parse("2026-12-15T09:00:00Z"))
    private val file by lazy { File(folder.root, "home.json") }
    private val store by lazy { FileHomeSnapshotStore(file, clock) }
    private val track = testTrack(SourceId.AUDIUS, "a").copy(releaseDate = LocalDate.of(2026, 8, 14))
    private val snapshot =
        HomeSnapshot(
            trending = listOf(track, testTrack(SourceId.JAMENDO, "b")),
            shelves =
                listOf(
                    HomeShelf(
                        "s",
                        SourceId.YTMUSIC,
                        "Shelf",
                        listOf(ShelfItem.TrackItem(track), ShelfItem.ArtistItem(testArtist(SourceId.AUDIUS, "x", "X"))),
                    ),
                ),
        )

    @Test
    fun given_savedHome_when_loaded_then_sameContentReturns() =
        runTest {
            store.save(snapshot)

            assertThat(store.load()).isEqualTo(snapshot.copy(savedAtMs = clock.millis()))
        }

    @Test
    fun given_oldOrBrokenFile_when_loaded_then_nothingReturns() =
        runTest {
            store.save(snapshot)
            clock.advanceMillis(FileHomeSnapshotStore.MaxAge.plus(Duration.ofMinutes(1)).toMillis())
            assertThat(store.load()).isNull()

            file.writeText("{not json")
            assertThat(store.load()).isNull()
        }

    @Test
    fun given_sourceTurnedOff_when_filtered_then_itsContentIsLeftOut() {
        val kept = snapshot.only(setOf(SourceId.AUDIUS))

        assertThat(kept.trending).containsExactly(track)
        assertThat(kept.shelves).isEmpty()
    }
}
