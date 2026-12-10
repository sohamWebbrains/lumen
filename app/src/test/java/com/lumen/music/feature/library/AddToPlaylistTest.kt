package com.lumen.music.feature.library

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddToPlaylistTest {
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
    private val actions = PlaylistActionsHandler(library)
    private val apricot = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver")
    private val meridian = testTrack(SourceId.JAMENDO, "b", title = "Glass Meridian")

    @After
    fun tearDown() {
        db.close()
    }

    private fun summary(
        id: String,
        title: String,
    ) = LocalPlaylistSummary(id, title, null, null, Artwork.None, 0, false, 0)

    @Test
    fun given_picker_when_playlistsTapped_then_multiSelectToggles() {
        val picker = PlaylistPicker()

        assertThat(picker.toggle("p1", emptySet())).isEqualTo(PickResult.Selected)
        assertThat(picker.toggle("p2", emptySet())).isEqualTo(PickResult.Selected)
        assertThat(picker.selected).containsExactly("p1", "p2")
        assertThat(picker.toggle("p1", emptySet())).isEqualTo(PickResult.Deselected)
        assertThat(picker.selected).containsExactly("p2")
        assertThat(picker.stateOf("p2", emptySet())).isEqualTo(PickState.Selected)
        assertThat(picker.stateOf("p1", emptySet())).isEqualTo(PickState.None)
    }

    @Test
    fun given_playlistAlreadyHasTrack_when_tapped_then_notSelectedAndReportedAsDuplicate() {
        val picker = PlaylistPicker()
        val containing = setOf("p1")

        assertThat(picker.toggle("p1", containing)).isEqualTo(PickResult.AlreadyIn)
        assertThat(picker.selected).isEmpty()
        assertThat(picker.stateOf("p1", containing)).isEqualTo(PickState.AlreadyIn)
        picker.toggle("p2", containing)
        assertThat(picker.pending(containing)).containsExactly("p2")
        assertThat(picker.pending(setOf("p1", "p2"))).isEmpty()
    }

    @Test
    fun given_query_when_filtered_then_titlesMatchIgnoringCaseAndAccents() {
        val picker = PlaylistPicker()
        val playlists = listOf(summary("1", "Afterglow Index"), summary("2", "Low Sun Club"), summary("3", "Café Nights"))

        picker.query = "cafe"
        assertThat(picker.visible(playlists).map { it.id }).containsExactly("3")
        picker.query = "  SUN "
        assertThat(picker.visible(playlists).map { it.id }).containsExactly("2")
        picker.query = ""
        assertThat(picker.visible(playlists)).hasSize(3)
    }

    @Test
    fun given_twoPlaylistsSelected_when_done_then_trackAddedToBothWithoutDuplicates() =
        runTest {
            val first = library.createPlaylist("Afterglow Index", tracks = listOf(apricot))
            val second = library.createPlaylist("Silt Atlas")
            val third = library.createPlaylist("Wire Garden", tracks = listOf(meridian))
            val containing = actions.playlistsContaining(apricot).first()
            assertThat(containing).containsExactly(first)
            val picker = PlaylistPicker()
            picker.toggle(first, containing)
            picker.toggle(second, containing)
            picker.toggle(third, containing)

            val added = actions.addToPlaylists(apricot, picker.pending(containing))

            assertThat(added).isEqualTo(2)
            assertThat(actions.playlistsContaining(apricot).first()).containsExactly(first, second, third)
            assertThat(db.playlistDao().entries(first).map { it.trackKey }).containsExactly(apricot.key.value)
            assertThat(db.playlistDao().entries(third).map { it.trackKey }).containsExactly(meridian.key.value, apricot.key.value).inOrder()
            assertThat(actions.addToPlaylists(apricot, setOf(first))).isEqualTo(0)
        }

    @Test
    fun given_newPlaylistFromSheet_when_created_then_trackIsInside() =
        runTest {
            val id = actions.create("Aperture Hours", listOf(apricot))

            val playlists = actions.playlists.first()
            assertThat(playlists.map { it.title to it.trackCount }).containsExactly("Aperture Hours" to 1)
            assertThat(actions.playlistsContaining(apricot).first()).containsExactly(id)
        }
}
