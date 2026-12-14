package com.lumen.music.feature.detail

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.DetailHarness.Companion.artistKey
import com.lumen.music.feature.detail.DetailHarness.Companion.lofi
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.SourceDownException
import com.lumen.music.testutil.testAlbum
import com.lumen.music.testutil.testArtist
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AlbumAndArtistViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val mainRule = MainDispatcherRule(dispatcher)

    private val harness = DetailHarness(dispatcher)
    private val iona = artistKey(SourceId.JAMENDO, "Iona Veyl")
    private val albumTracks = List(6) { lofi(SourceId.JAMENDO, "f$it") }
    private val amberFold =
        testAlbum(SourceId.JAMENDO, "amber", title = "The Amber Fold", artist = "Iona Veyl")
            .copy(tracks = albumTracks, trackCount = albumTracks.size, releaseDate = LocalDate.of(2026, 8, 14))
    private val others =
        listOf("Wire Garden", "Peach Geometry").map { title ->
            testAlbum(SourceId.JAMENDO, title.lowercase().replace(' ', '-'), title = title, artist = "Iona Veyl")
        }
    private val ionaArtist =
        testArtist(SourceId.JAMENDO, "artist-Iona Veyl", name = "Iona Veyl")
            .copy(avatar = Artwork.single("https://img/iona"), followers = 1_200_000, bio = "Field recordings.")
    private val related = List(3) { testArtist(SourceId.JAMENDO, "artist-Fan $it", name = "Fan $it") }

    @After
    fun tearDown() = harness.close()

    private fun seed() {
        harness.jamendo.albums = listOf(amberFold) + others
        harness.jamendo.artists = listOf(ionaArtist) + related
        harness.jamendo.tracks = List(8) { lofi(SourceId.JAMENDO, "p$it").copy(playCount = it * 100L) }
        harness.jamendo.singles = listOf(lofi(SourceId.JAMENDO, "single"))
    }

    private fun album(key: String = amberFold.key) =
        AlbumDetailViewModel(
            harness.route(key),
            harness.catalog,
            harness.collections,
            harness.connectivity,
            harness.player,
            harness.downloads,
        )

    private fun artist(key: String = iona) =
        ArtistViewModel(harness.route(key), harness.catalog, harness.library, harness.connectivity, harness.player)

    @Test
    fun given_album_when_opened_then_tracksAvatarAndMoreByArtistWithoutSelf() =
        runTest(dispatcher) {
            seed()
            val viewModel = album()
            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Loading)
            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.album.title).isEqualTo("The Amber Fold")
            assertThat(detail.album.tracks).hasSize(6)
            assertThat(detail.durationMs).isEqualTo(6 * 180_000L)
            assertThat(detail.artistAvatar).isEqualTo("https://img/iona")
            assertThat(detail.moreByArtist.map { it.title }).containsExactly("Wire Garden", "Peach Geometry").inOrder()
        }

    @Test
    fun given_artistLookupFails_when_albumOpened_then_stillReadyWithoutAvatar() =
        runTest(dispatcher) {
            seed()
            harness.jamendo.failingCalls = setOf("artist:")
            val viewModel = album()
            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.artistAvatar).isNull()
            assertThat(detail.moreByArtist).hasSize(2)
        }

    @Test
    fun given_unknownAlbum_when_opened_then_notFound() =
        runTest(dispatcher) {
            seed()
            val viewModel = album("jamendo:missing")
            advanceUntilIdle()

            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.NotFound)
        }

    @Test
    fun given_albumSourceDown_when_opened_then_failedNotOffline() =
        runTest(dispatcher) {
            seed()
            harness.jamendo.failure = SourceDownException()
            val viewModel = album()
            advanceUntilIdle()

            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Failed(offline = false))
        }

    @Test
    fun given_album_when_trackTapped_then_playsAlbumFromThatTrack() =
        runTest(dispatcher) {
            seed()
            val viewModel = album()
            advanceUntilIdle()

            viewModel.playFrom(2)
            harness.idleMain()

            assertThat(harness.exoPlayer.currentMediaItemIndex).isEqualTo(2)
            assertThat(harness.queueIds()).isEqualTo(albumTracks.map { it.key.value })
            assertThat(harness.currentContext()?.type).isEqualTo(PlaybackContext.TYPE_ALBUM)
        }

    @Test
    fun given_album_when_saved_then_storedAsAlbumWithArtistSubtitle() =
        runTest(dispatcher) {
            seed()
            val viewModel = album()
            advanceUntilIdle()

            viewModel.toggleSaved()
            advanceUntilIdle()

            assertThat(viewModel.state.value.saved).isTrue()
            val saved =
                harness.collections.saved
                    .first()
                    .single()
            assertThat(saved.subtitle).isEqualTo("Iona Veyl")
            assertThat(saved.kind.name).isEqualTo("Album")
        }

    @Test
    fun given_artist_when_opened_then_popularDiscographyAndRelated() =
        runTest(dispatcher) {
            seed()
            val viewModel = artist()
            advanceUntilIdle()

            val detail = viewModel.state.value.load.content!!
            assertThat(detail.artist.followers).isEqualTo(1_200_000)
            assertThat(detail.popular).hasSize(ArtistViewModel.POPULAR)
            assertThat(detail.popular.map { it.playCount ?: 0L }).isInOrder(Comparator.reverseOrder<Long>())
            assertThat(detail.albums.map { it.title }).containsExactly("The Amber Fold", "Wire Garden", "Peach Geometry")
            assertThat(detail.singles.map { it.title }).containsExactly("Lo-fi single")
            assertThat(detail.related.map { it.name }).containsExactly("Fan 0", "Fan 1", "Fan 2").inOrder()
            assertThat(detail.related.map { it.key }).doesNotContain(iona)
        }

    @Test
    fun given_artist_when_followToggled_then_persistsInLibrary() =
        runTest(dispatcher) {
            seed()
            val viewModel = artist()
            advanceUntilIdle()

            viewModel.toggleFollow()
            advanceUntilIdle()
            assertThat(viewModel.state.value.following).isTrue()
            assertThat(harness.library.isFollowing(iona).first()).isTrue()

            viewModel.toggleFollow()
            advanceUntilIdle()
            assertThat(viewModel.state.value.following).isFalse()
            assertThat(harness.library.isFollowing(iona).first()).isFalse()
        }

    @Test
    fun given_artist_when_playTapped_then_playsPopularWithArtistContext() =
        runTest(dispatcher) {
            seed()
            val viewModel = artist()
            advanceUntilIdle()
            val popular =
                viewModel.state.value.load.content!!
                    .popular

            viewModel.play()
            harness.idleMain()

            assertThat(harness.queueIds()).isEqualTo(popular.map { it.key.value })
            assertThat(harness.exoPlayer.currentMediaItemIndex).isEqualTo(0)
            assertThat(harness.currentContext()).isEqualTo(PlaybackContext(PlaybackContext.TYPE_ARTIST, iona, "Iona Veyl"))
        }

    @Test
    fun given_tab_when_selected_then_stateSwitches() =
        runTest(dispatcher) {
            seed()
            val viewModel = artist()
            advanceUntilIdle()
            assertThat(viewModel.state.value.discography).isEqualTo(DiscographyTab.Albums)

            viewModel.selectDiscography(DiscographyTab.Singles)

            assertThat(viewModel.state.value.discography).isEqualTo(DiscographyTab.Singles)
        }

    @Test
    fun given_offlineArtist_when_reconnected_then_reloads() =
        runTest(dispatcher) {
            seed()
            harness.connectivity.isOnline.value = false
            val viewModel = artist()
            advanceUntilIdle()
            assertThat(viewModel.state.value.load).isEqualTo(DetailLoad.Failed(offline = true))

            harness.connectivity.isOnline.value = true
            advanceUntilIdle()

            assertThat(
                viewModel.state.value.load.content
                    ?.artist
                    ?.name,
            ).isEqualTo("Iona Veyl")
        }
}
