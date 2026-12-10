package com.lumen.music.feature.library

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.FakeCoverFiles
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditPlaylistViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val db = inMemoryDatabase(dispatcher)
    private val clock = MutableClock()
    private val library =
        LibraryRepository(
            trackDao = db.trackDao(),
            likeDao = db.likeDao(),
            playlistDao = db.playlistDao(),
            followDao = db.followDao(),
            hiddenTrackDao = db.hiddenTrackDao(),
            clock = clock,
            newId = { "pl-1" },
        )
    private val covers = FakeCoverFiles()
    private val tracks =
        listOf("Apricot Receiver", "Silt in Stereo", "Glass Meridian", "Quiet Antenna").mapIndexed { index, title ->
            testTrack(SourceId.AUDIUS, "t$index", title = title)
        }
    private val keys = tracks.map { it.key.value }

    @After
    fun tearDown() {
        db.close()
    }

    private fun viewModel() = EditPlaylistViewModel(SavedStateHandle(mapOf("key" to "local:pl-1")), library, covers)

    private fun EditPlaylistViewModel.ready() = state.value as EditPlaylistLoad.Ready

    private suspend fun seed() {
        library.createPlaylist("Afterglow Index", "Warm loops for the walk home.", tracks)
        library.updatePlaylist("pl-1", "Afterglow Index", "Warm loops for the walk home.", "file:///covers/old.img")
        clock.advanceMillis(60_000)
    }

    @Test
    fun given_playlist_when_opened_then_draftMirrorsStoredPlaylist() =
        runTest(dispatcher) {
            seed()
            val viewModel = viewModel()
            assertThat(viewModel.state.value).isEqualTo(EditPlaylistLoad.Loading)

            advanceUntilIdle()

            val ready = viewModel.ready()
            assertThat(ready.draft.name).isEqualTo("Afterglow Index")
            assertThat(ready.draft.description).isEqualTo("Warm loops for the walk home.")
            assertThat(ready.draft.coverUri).isEqualTo("file:///covers/old.img")
            assertThat(ready.draft.trackKeys).isEqualTo(keys)
            assertThat(ready.dirty).isFalse()
            assertThat(ready.canSave).isTrue()
        }

    @Test
    fun given_missingPlaylist_when_opened_then_notFound() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            advanceUntilIdle()

            assertThat(viewModel.state.value).isEqualTo(EditPlaylistLoad.NotFound)
        }

    @Test
    fun given_draft_when_reorderedAndRemoved_then_onlyDraftChanges() =
        runTest(dispatcher) {
            seed()
            val viewModel = viewModel()
            advanceUntilIdle()

            assertThat(viewModel.move(keys[0], keys[2])).isTrue()
            viewModel.moveBy(keys[3], -1)
            viewModel.remove(keys[1])
            assertThat(viewModel.move(keys[0], "missing")).isFalse()
            viewModel.moveBy(keys[2], -10)

            assertThat(viewModel.ready().draft.trackKeys).containsExactly(keys[2], keys[3], keys[0]).inOrder()
            assertThat(viewModel.dirty).isTrue()
            assertThat(db.playlistDao().entries("pl-1").map { it.trackKey }).isEqualTo(keys)
        }

    @Test
    fun given_blankName_when_editing_then_saveDisabled() =
        runTest(dispatcher) {
            seed()
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.setName("   ")
            assertThat(viewModel.ready().canSave).isFalse()
            viewModel.save()
            advanceUntilIdle()

            assertThat(library.playlist("pl-1").first()!!.title).isEqualTo("Afterglow Index")
        }

    @Test
    fun given_edits_when_saved_then_oneTransactionWritesAllAndKeepsAddedAt() =
        runTest(dispatcher) {
            seed()
            val originalAdded = db.playlistDao().entries("pl-1").associate { it.trackKey to it.addedAt }
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.setName("  Aperture Hours ")
            viewModel.setDescription("")
            viewModel.setCover(Uri.parse("content://media/picked/1"))
            advanceUntilIdle()
            viewModel.move(keys[3], keys[0])
            viewModel.remove(keys[2])

            viewModel.events.test {
                viewModel.save()
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(EditPlaylistEvent.Saved)
            }

            val stored = db.playlistDao().get("pl-1")!!
            assertThat(stored.title).isEqualTo("Aperture Hours")
            assertThat(stored.description).isNull()
            assertThat(stored.coverUri).isEqualTo("file:///covers/cover-0.img")
            assertThat(stored.updatedAt).isEqualTo(clock.millis())
            val entries = db.playlistDao().entries("pl-1")
            assertThat(entries.map { it.trackKey }).containsExactly(keys[3], keys[0], keys[1]).inOrder()
            assertThat(entries.map { it.position }).containsExactly(0, 1, 2).inOrder()
            entries.forEach { assertThat(it.addedAt).isEqualTo(originalAdded.getValue(it.trackKey)) }
            assertThat(covers.deleted).containsExactly("file:///covers/old.img")
            assertThat(viewModel.dirty).isFalse()
        }

    @Test
    fun given_edits_when_discarded_then_storeUntouchedAndPickedCoverDeleted() =
        runTest(dispatcher) {
            seed()
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.setName("Something else")
            viewModel.setCover(Uri.parse("content://media/picked/1"))
            advanceUntilIdle()
            viewModel.setCover(Uri.parse("content://media/picked/2"))
            advanceUntilIdle()
            viewModel.remove(keys[0])

            viewModel.events.test {
                viewModel.discard()
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(EditPlaylistEvent.Discarded)
            }

            assertThat(covers.deleted).containsExactly("file:///covers/cover-0.img", "file:///covers/cover-1.img").inOrder()
            val stored = db.playlistDao().get("pl-1")!!
            assertThat(stored.title).isEqualTo("Afterglow Index")
            assertThat(stored.coverUri).isEqualTo("file:///covers/old.img")
            assertThat(db.playlistDao().entries("pl-1").map { it.trackKey }).isEqualTo(keys)
            assertThat(viewModel.dirty).isFalse()
        }

    @Test
    fun given_unreadableImage_when_coverPicked_then_failureEventAndDraftKeepsCover() =
        runTest(dispatcher) {
            seed()
            covers.failImport = true
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.events.test {
                viewModel.setCover(Uri.parse("content://media/picked/broken"))
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(EditPlaylistEvent.CoverFailed)
            }
            assertThat(viewModel.ready().draft.coverUri).isEqualTo("file:///covers/old.img")
            assertThat(viewModel.dirty).isFalse()
        }
}
