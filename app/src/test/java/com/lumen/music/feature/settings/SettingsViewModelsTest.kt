package com.lumen.music.feature.settings

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.data.export.DocumentWriter
import com.lumen.music.data.export.LibraryExporter
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.audio.EqPreset
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.DetailHarness
import com.lumen.music.feature.equalizer.EqualizerViewModel
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class SettingsViewModelsTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val harness = DetailHarness()
    private val preferences = testPreferences()
    private val history = HistoryRepository(harness.db.trackDao(), harness.db.playEventDao(), harness.clock)
    private val search =
        SearchRepository(
            MusicSourceRegistry(listOf(harness.audius), null, MutableStateFlow(false)),
            harness.db.searchHistoryDao(),
            harness.connectivity,
            harness.clock,
        )
    private val written = mutableListOf<Pair<Uri, String>>()
    private var writer = DocumentWriter { target, text -> written += target to text }

    @After
    fun tearDown() = harness.close()

    private fun settings() =
        SettingsViewModel(
            preferences = preferences,
            history = history,
            search = search,
            exporter =
                LibraryExporter(
                    harness.library,
                    SavedCollectionRepository(harness.db.savedCollectionDao(), harness.clock),
                    { target, text -> writer.write(target, text) },
                    harness.clock,
                ),
            clock = harness.clock,
        )

    private suspend fun <T> Flow<T>.await(predicate: (T) -> Boolean = { true }): T =
        withContext(Dispatchers.Default) { withTimeout(TIMEOUT_MS) { first(predicate) } }

    private fun saved(): UserPreferences = runBlocking { preferences.current() }

    @Test
    fun given_settings_when_changed_then_savedAndReadBack() =
        runBlocking {
            val viewModel = settings()
            viewModel.state.await { it.loaded }

            viewModel.setThemeMode(ThemeMode.System)
            viewModel.setGlassIntensity(0.85f)
            viewModel.setDynamicColor(false)
            viewModel.setReduceMotion(true)
            viewModel.setNewReleases(false)

            val stored = saved()
            assertThat(stored.themeMode).isEqualTo(ThemeMode.System)
            assertThat(stored.glassIntensity).isEqualTo(0.85f)
            assertThat(stored.dynamicColor).isFalse()
            assertThat(stored.reduceMotion).isTrue()
            assertThat(stored.notifyNewReleases).isFalse()
            val reopened = settings().state.await { it.loaded }
            assertThat(reopened.themeMode).isEqualTo(ThemeMode.System)
            assertThat(reopened.newReleases).isFalse()
        }

    @Test
    fun given_playbackSettings_when_changed_then_savedAndReadBack() =
        runBlocking {
            val viewModel = PlaybackSettingsViewModel(preferences)

            viewModel.setCrossfade(true)
            viewModel.setCrossfadeSeconds(9)
            viewModel.setGapless(false)
            viewModel.setNormalize(true)
            viewModel.setAutoplay(false)
            viewModel.setLyrics(false)
            viewModel.setMono(true)

            val expected =
                PlaybackSettingsState(
                    crossfade = true,
                    crossfadeSeconds = 9,
                    gapless = false,
                    normalize = true,
                    autoplay = false,
                    lyrics = false,
                    mono = true,
                )
            assertThat(PlaybackSettingsViewModel(preferences).state.await { it.crossfade }).isEqualTo(expected)
        }

    @Test
    fun given_presetChosen_when_bandDragged_then_presetBecomesCustomAndKeepsTheOtherBands() =
        runBlocking {
            val viewModel = EqualizerViewModel(preferences)

            viewModel.selectPreset(EqPreset.Electronic)
            assertThat(saved().eqBands).isEqualTo(EqMath.bandsOf(EqPreset.Electronic))
            assertThat(saved().eqEnabled).isTrue()

            viewModel.setBand(0, -4f)

            val state = EqualizerViewModel(preferences).state.await { it.enabled }
            assertThat(state.preset).isEqualTo(EqPreset.Custom)
            assertThat(state.bands).isEqualTo(EqMath.withBand(EqMath.bandsOf(EqPreset.Electronic)!!, 0, -4f))
        }

    @Test
    fun given_equalizerOff_when_toneTurned_then_turnsOnAndKeepsThePreset() {
        val viewModel = EqualizerViewModel(preferences)

        viewModel.setBass(3f)
        viewModel.setTreble(-2f)

        val stored = saved()
        assertThat(stored.eqEnabled).isTrue()
        assertThat(stored.eqPreset).isEqualTo(EqPreset.Flat)
        assertThat(stored.bassDb).isEqualTo(3f)
        assertThat(stored.trebleDb).isEqualTo(-2f)

        viewModel.setEnabled(false)

        assertThat(saved().audioEffects(normalizeSupported = true).active).isFalse()
        assertThat(saved().bassDb).isEqualTo(3f)
    }

    @Test
    fun given_history_when_cleared_then_searchAndPlaysAreGone() =
        runBlocking {
            history.recordPlay(testTrack(SourceId.AUDIUS, "1"), harness.clock.millis(), 60_000, true)
            search.saveQuery("rain")
            val viewModel = settings()

            viewModel.clearSearchHistory()
            assertThat(viewModel.events.await()).isEqualTo(SettingsEvent.SearchCleared)
            viewModel.clearPlayHistory()
            assertThat(viewModel.events.await()).isEqualTo(SettingsEvent.PlaysCleared)

            assertThat(search.recentQueries().await()).isEmpty()
            assertThat(history.recentlyPlayed().await()).isEmpty()
        }

    @Test
    fun given_library_when_exported_then_fileHoldsEverything() =
        runBlocking {
            val liked = testTrack(SourceId.AUDIUS, "1", title = "Apricot Receiver", artist = "Iona Veyl")
            harness.library.like(liked)
            harness.library.createPlaylist("Night drive", tracks = listOf(testTrack(SourceId.JAMENDO, "2", title = "Petal")))
            val viewModel = settings()

            viewModel.export(TARGET)

            assertThat(viewModel.events.await()).isEqualTo(SettingsEvent.Exported)
            val (target, text) = written.single()
            assertThat(target).isEqualTo(TARGET)
            assertThat(text).contains(""""title": "Apricot Receiver"""")
            assertThat(text).contains(""""artist": "Iona Veyl"""")
            assertThat(text).contains(""""title": "Night drive"""")
            assertThat(text).contains(""""id": "jamendo:2"""")
        }

    @Test
    fun given_fileCannotBeWritten_when_exported_then_reportsTheFailure() =
        runBlocking {
            writer = DocumentWriter { _, _ -> throw IOException("full") }
            val viewModel = settings()

            viewModel.export(TARGET)

            assertThat(viewModel.events.await()).isEqualTo(SettingsEvent.ExportFailed)
        }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        val TARGET: Uri = Uri.parse("content://documents/lumen.json")
    }
}
