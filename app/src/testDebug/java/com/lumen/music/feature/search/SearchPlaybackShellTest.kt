package com.lumen.music.feature.search

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.data.source.MusicSourceRegistry
import com.lumen.music.data.source.fixture.FixtureMusicSource
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import com.lumen.music.testutil.FakeConnectivity
import com.lumen.music.testutil.FakeSearchHistoryDao
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.inMemoryDatabase
import com.lumen.music.testutil.testPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class SearchPlaybackShellTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val exoPlayer: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val scope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    private val controller = PlayerController({ exoPlayer }, scope, PlaybackEvents())
    private val db = inMemoryDatabase()
    private val history = FakeSearchHistoryDao()

    private val viewModel =
        SearchViewModel(
            search =
                SearchRepository(
                    MusicSourceRegistry(listOf(FixtureMusicSource()), null, MutableStateFlow(false)),
                    history,
                    FakeConnectivity(),
                    MutableClock(),
                ),
            genres = GenreCatalog(),
            library = LibraryRepository(db.trackDao(), db.likeDao(), db.playlistDao(), db.followDao(), db.hiddenTrackDao(), MutableClock()),
            preferences = testPreferences(UserPreferences(onboardingDone = true, selectedGenres = setOf("lofi"))),
            connectivity = FakeConnectivity(),
            player = controller,
            requests = SearchRequests(),
        )

    @Before
    fun setUp() {
        reviveSharedUiDispatcher()
    }

    @After
    fun tearDown() {
        scope.cancel()
        exoPlayer.release()
        db.close()
    }

    @Test
    fun given_searchInShell_when_queryTypedTabSwitchedAndSongTapped_then_itPlays() {
        composeRule.setContent {
            val player by controller.state.collectAsState()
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
                    ) {
                        SearchScreen(onOpen = {}, onOpenGenre = {}, viewModel = viewModel)
                    }
                }
            }
        }
        composeRule.onNodeWithTag(SearchTags.GENRE_TILE + "lofi").assertExists()

        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(SearchTags.FIELD))).performClick()
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(SearchTags.FIELD))).performTextInput("midnight")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SearchViewModel.DEBOUNCE_MS + 1))

        composeRule.waitUntilExactlyOneExists(hasTestTag(SearchTags.TOP_RESULT), TIMEOUT_MS)
        composeRule.onNodeWithTag(SearchTags.TAB + SearchTab.Top.ordinal).assertExists()
        composeRule.onNodeWithTag(SearchTags.GENRE_TILE + "lofi").assertDoesNotExist()

        composeRule.onNodeWithTag(SearchTags.TAB + SearchTab.Songs.ordinal).performClick()
        composeRule.waitUntilDoesNotExist(hasTestTag(SearchTags.TOP_RESULT), TIMEOUT_MS)
        composeRule.waitUntilAtLeastOneExists(hasTestTag(SearchTags.SONG), TIMEOUT_MS)
        val songTitle = "Midnight Filament"
        composeRule.onNode(hasText(songTitle) and hasAnyAncestor(hasTestTag(SearchTags.SONG)), useUnmergedTree = true).assertExists()
        assertThat(viewModel.state.value.tab).isEqualTo(SearchTab.Songs)

        composeRule.onAllNodesWithTag(SearchTags.SONG).onFirst().performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.MINI_PLAYER), TIMEOUT_MS)
        assertThat(exoPlayer.mediaItemCount).isAtLeast(2)
        assertThat(exoPlayer.currentMediaItemIndex).isEqualTo(0)
        val playing =
            exoPlayer.currentMediaItem
                ?.mediaMetadata
                ?.title
                ?.toString()
        composeRule
            .onNode(hasText(playing.orEmpty()) and hasAnyAncestor(hasTestTag(LumenRootTags.MINI_PLAYER)), useUnmergedTree = true)
            .assertExists()
        assertThat(playing.orEmpty().lowercase()).contains("midnight")
        assertThat(history.queries).containsExactly("midnight")
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
