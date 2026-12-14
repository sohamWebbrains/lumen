package com.lumen.music.feature.year

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.repository.ArtistAvatars
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.PlayStatsRepository
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.usecase.ListeningStatsUseCase
import com.lumen.music.feature.detail.DetailHarness
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testArtist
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
class YearInMusicViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val harness = DetailHarness()
    private val history = HistoryRepository(harness.db.trackDao(), harness.db.playEventDao(), harness.clock)

    @After
    fun tearDown() = harness.close()

    private fun viewModel(year: Int) =
        YearInMusicViewModel(
            SavedStateHandle(mapOf("year" to year)),
            ListeningStatsUseCase(PlayStatsRepository(harness.db.trackDao(), harness.db.playEventDao()), harness.clock),
            ArtistAvatars(harness.catalog, harness.connectivity),
        )

    private suspend fun YearInMusicViewModel.await(predicate: (YearUiState) -> Boolean): YearUiState =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    @Test
    fun given_listeningInThatYear_when_opened_then_loadsStatsAndArtistPhotos() =
        runBlocking {
            harness.audius.artists =
                listOf(testArtist(SourceId.AUDIUS, "artist-Iona Veyl", "Iona Veyl").copy(avatar = Artwork.single("https://img/iona")))
            val track = testTrack(SourceId.AUDIUS, "1", "Apricot Receiver", "Iona Veyl", genre = "Lo-fi")
            history.recordPlay(track, Instant.parse("2026-05-05T10:00:00Z").toEpochMilli(), 5 * 60_000, true)

            val state = viewModel(2026).await { it.artists.firstOrNull()?.avatarUrl != null }

            assertThat(state.summary.minutes).isEqualTo(5)
            assertThat(state.artists.single().avatarUrl).isEqualTo("https://img/iona")
            assertThat(
                state.tracks
                    .single()
                    .track.title,
            ).isEqualTo("Apricot Receiver")
            assertThat(state.pages).isEqualTo(YearPage.entries)
            assertThat(yearShareContent(state, context::getString).message)
                .isEqualTo("My 2026 in music: 5 minutes on Lumen, and Iona Veyl on top.")
            assertThat(yearShareContent(state, context::getString).offersLink).isFalse()
        }

    @Test
    fun given_noKnownGenre_when_opened_then_genrePageIsLeftOut() =
        runBlocking {
            val track = testTrack(SourceId.AUDIUS, "1", "Apricot Receiver", "Iona Veyl")
            history.recordPlay(track, Instant.parse("2026-05-05T10:00:00Z").toEpochMilli(), 5 * 60_000, true)

            val state = viewModel(2026).await { it.loaded }

            assertThat(state.pages).containsExactly(YearPage.Minutes, YearPage.Artists, YearPage.Songs, YearPage.Summary).inOrder()
        }

    @Test
    fun given_yearWithoutListening_when_opened_then_empty() =
        runBlocking {
            assertThat(viewModel(2024).await { it.loaded }.isEmpty).isTrue()
        }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
