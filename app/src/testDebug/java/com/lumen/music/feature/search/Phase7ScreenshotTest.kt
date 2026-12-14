package com.lumen.music.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LiveSuggestions
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.data.source.fixture.FixtureMusicSource
import com.lumen.music.domain.search.SearchSuggestion
import com.lumen.music.feature.genre.GenreActions
import com.lumen.music.feature.genre.GenreArtist
import com.lumen.music.feature.genre.GenreContent
import com.lumen.music.feature.genre.GenreUiState
import com.lumen.music.feature.home.SectionState
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeSearchHistoryDao
import com.lumen.music.testutil.MutableClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase7ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val genres = GenreCatalog()

    private val playing =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 82_000,
            durationMs = 228_000,
        )

    @Composable
    private fun Shell(
        player: PlayerUiState = playing,
        content: @Composable () -> Unit,
    ) {
        LumenTheme {
            OverlayHost {
                LumenShell(
                    chromeMode = ChromeMode.Full,
                    player = player,
                    actions = PlayerActions(),
                    selectedTab = TopLevelDestination.Search,
                    onTabSelected = {},
                    playerExpanded = false,
                    onPlayerExpandedChange = {},
                    showSplash = false,
                    onSplashBloomFinished = {},
                ) { Box(Modifier.fillMaxSize()) { content() } }
            }
        }
    }

    private fun fixtureResults(query: String) =
        runBlocking {
            SearchRepository(
                MusicSourceRegistry(listOf(FixtureMusicSource()), null, MutableStateFlow(false)),
                FakeSearchHistoryDao(),
                FakeConnectivity(),
                MutableClock(),
            ).top(query)
        }

    @Test
    fun given_recentAndGenres_when_browse_then_matchesScreenshot() {
        val state = SearchUiState(recent = listOf("Midnight", "Iona Veyl", "Silt Atlas"), genres = genres.browseOrder)
        composeRule.setContent { Shell { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("05-search-browse"))
    }

    @Test
    fun given_midnight_when_results_then_matchesScreenshot() {
        val results = fixtureResults("midnight")
        val state =
            SearchUiState(
                query = "midnight",
                active = true,
                submittedQuery = "midnight",
                genres = genres.browseOrder,
                top = TopState.Ready(results),
            )
        composeRule.setContent { Shell { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("06-search-results"))
    }

    @Test
    fun given_typing_when_liveSuggestionsArrive_then_matchesScreenshot() {
        val state =
            SearchUiState(
                query = "midn",
                active = true,
                genres = genres.browseOrder,
                suggestions =
                    LiveSuggestions(
                        history = listOf("Midnight Silicate"),
                        remote = listOf("midnight", "midnight city", "midnight rain"),
                    ),
                suggestionsOpen = true,
            )
        composeRule.setContent { Shell { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("46-search-suggestions"))
    }

    @Test
    fun given_searching_when_loading_then_shimmerShows() {
        val state = SearchUiState(query = "midnight", active = true, submittedQuery = "midnight", top = TopState.Loading)
        composeRule.setContent { Shell { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("06-search-results-loading"))
    }

    @Test
    fun given_lofi_when_genrePage_then_matchesScreenshot() {
        val tracks = FixtureCatalog.AllTracks
        val pick = { title: String -> tracks.first { it.title == title } }
        val artists =
            listOf("Senn Tavi", "Orris Fern", "Moth Vale", "Mica Oru").map { name ->
                FixtureCatalog.Artists.first { it.name == name }.let { GenreArtist(it, it.avatar.thumbnail) }
            }
        val state =
            GenreUiState(
                genre = genres.byId("lofi"),
                playlists = SectionState.Ready(FixtureCatalog.Playlists.filter { it.title in setOf("Low Sun Club", "Dune Register") }),
                tracks = SectionState.Ready(listOf(pick("Silt in Stereo"), pick("Quiet Antenna"), pick("Opal Relay"))),
                artists = SectionState.Ready(artists),
            )
        composeRule.setContent { Shell { GenreContent(state, GenreActions()) } }

        composeRule.onRoot().captureRoboImage(path("07-lo-fi-nights"))
    }

    @Test
    fun given_lofiLoading_when_genrePage_then_shimmersShow() {
        composeRule.setContent { Shell { GenreContent(GenreUiState(genres.byId("lofi")), GenreActions()) } }

        composeRule.onRoot().captureRoboImage(path("07-lo-fi-nights-loading"))
    }

    @Test
    fun given_noMatches_when_searched_then_noResultsScreenshot() {
        val suggestions =
            listOf(
                SearchSuggestion.Text("Iona Veyl"),
                SearchSuggestion.GenrePage(genres.byId("lofi")!!),
                SearchSuggestion.GenreName(genres.byId("ambient")!!),
            )
        val state =
            SearchUiState(
                query = "xyz",
                active = true,
                submittedQuery = "xyz",
                top = TopState.Empty("xyz", suggestions),
            )
        composeRule.setContent { Shell(PlayerUiState()) { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("35c-no-results"))
    }

    @Test
    fun given_offline_when_searched_then_offlineScreenshot() {
        val state = SearchUiState(query = "midnight", active = true, submittedQuery = "midnight", top = TopState.Offline)
        composeRule.setContent { Shell(PlayerUiState()) { SearchContent(state, SearchPages(), SearchActions()) } }

        composeRule.onRoot().captureRoboImage(path("35-search-offline"))
    }

    private fun path(name: String) = "src/test/screenshots/screens/$name.png"
}
