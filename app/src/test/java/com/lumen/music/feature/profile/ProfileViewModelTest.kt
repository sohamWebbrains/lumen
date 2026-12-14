package com.lumen.music.feature.profile

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.usecase.ListeningStatsUseCase
import com.lumen.music.feature.detail.DetailHarness
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProfileViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val harness = DetailHarness()
    private val history = HistoryRepository(harness.db.trackDao(), harness.db.playEventDao(), harness.clock)
    private val preferences = testPreferences(UserPreferences(profileName = "Orris", profileAvatarUri = OLD))
    private val photo = Uri.parse("content://photo/1")

    @After
    fun tearDown() = harness.close()

    private fun viewModel() =
        ProfileViewModel(
            preferences = preferences,
            library = harness.library,
            history = history,
            stats = ListeningStatsUseCase(PlayStatsRepository(harness.db.trackDao(), harness.db.playEventDao()), harness.clock),
            avatars = ArtistAvatars(harness.catalog, harness.connectivity),
            photos = harness.covers,
        )

    private suspend fun ProfileViewModel.await(predicate: (ProfileUiState) -> Boolean): ProfileUiState =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    private suspend fun play(
        id: String,
        artist: String,
        at: String,
        minutes: Int,
    ) = history.recordPlay(
        testTrack(SourceId.AUDIUS, id, artist = artist, genre = "Lo-fi"),
        Instant.parse(at).toEpochMilli(),
        minutes * 60_000L,
        true,
    )

    private fun artists(vararg names: String): List<Artist> = names.map { testArtist(SourceId.AUDIUS, "artist-$it", it) }

    @Test
    fun given_library_when_opened_then_showsNameCountsStatsAndArtists() =
        runBlocking<Unit> {
            harness.audius.artists = artists("Iona Veyl", "Maro Venn")
            harness.library.createPlaylist("Afterglow Index", null, listOf(testTrack(SourceId.AUDIUS, "1")))
            harness.library.follow(artists("Iona Veyl").single())
            play("1", "Maro Venn", "2026-12-09T10:00:00Z", 4)
            play("2", "Iona Veyl", "2026-12-10T07:00:00Z", 9)

            val state =
                viewModel().await {
                    it.recentArtists.size == 2 &&
                        it.recentArtists.all { artist -> artist.avatarUrl?.contains("artist-") == true }
                }

            assertThat(state.name).isEqualTo("Orris")
            assertThat(state.playlists.map { it.title }).containsExactly("Afterglow Index")
            assertThat(state.followingCount).isEqualTo(1)
            assertThat(state.stats.summary.minutes).isEqualTo(13)
            assertThat(state.reviewYear).isEqualTo(2026)
            assertThat(state.recentArtists.map { it.name }).containsExactly("Iona Veyl", "Maro Venn").inOrder()
        }

    @Test
    fun given_olderListening_when_periodCycled_then_totalsFollow() =
        runBlocking<Unit> {
            play("1", "A", "2025-06-01T10:00:00Z", 100)
            play("2", "A", "2026-06-01T10:00:00Z", 10)
            play("3", "A", "2026-12-09T10:00:00Z", 1)
            val viewModel = viewModel()

            assertThat(
                viewModel
                    .await { it.loaded }
                    .stats.summary.minutes,
            ).isEqualTo(11)
            viewModel.nextPeriod()
            assertThat(
                viewModel
                    .await { it.stats.period == ProfilePeriod.Recent }
                    .stats.summary.minutes,
            ).isEqualTo(1)
            viewModel.nextPeriod()
            assertThat(
                viewModel
                    .await { it.stats.period == ProfilePeriod.All }
                    .stats.summary.minutes,
            ).isEqualTo(111)
        }

    @Test
    fun given_editedProfile_when_saved_then_storedAndOldPhotosRemoved() =
        runBlocking<Unit> {
            val viewModel = viewModel()
            viewModel.await { it.loaded }
            viewModel.startEdit()

            viewModel.setName("  Orris Fern ")
            viewModel.setPhoto(photo)
            viewModel.setPhoto(photo)
            viewModel.save()

            val saved = viewModel.await { it.name == "Orris Fern" }
            assertThat(saved.avatarUri).isEqualTo(harness.covers.imported.last())
            assertThat(harness.covers.deleted).containsExactly(harness.covers.imported.first(), OLD)
            assertThat(viewModel.draft.value).isNull()
        }

    @Test
    fun given_editedProfile_when_dismissed_then_nothingChangesAndNewPhotoRemoved() =
        runBlocking<Unit> {
            val viewModel = viewModel()
            viewModel.await { it.loaded }
            viewModel.startEdit()
            viewModel.setName("Someone else")
            viewModel.setPhoto(photo)

            viewModel.discard()

            assertThat(preferences.current().profileName).isEqualTo("Orris")
            assertThat(preferences.current().profileAvatarUri).isEqualTo(OLD)
            assertThat(harness.covers.deleted).containsExactlyElementsIn(harness.covers.imported)
        }

    @Test
    fun given_photoRemovedOrUnreadable_when_edited_then_draftReflectsIt() =
        runBlocking<Unit> {
            val viewModel = viewModel()
            viewModel.await { it.loaded }
            viewModel.startEdit()
            harness.covers.failImport = true

            viewModel.setPhoto(photo)
            assertThat(viewModel.events.first()).isEqualTo(ProfileEvent.PhotoFailed)
            assertThat(viewModel.draft.value?.avatarUri).isEqualTo(OLD)

            viewModel.removePhoto()
            assertThat(viewModel.draft.value?.avatarUri).isNull()
            assertThat(harness.covers.deleted).isEmpty()
            viewModel.save()
            viewModel.await { it.avatarUri == null }
            assertThat(harness.covers.deleted).containsExactly(OLD)
        }

    private companion object {
        const val OLD = "file:///covers/old.img"
        const val TIMEOUT_MS = 10_000L
    }
}
