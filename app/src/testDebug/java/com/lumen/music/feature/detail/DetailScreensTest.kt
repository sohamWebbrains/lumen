package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.DetailHarness.Companion.artistKey
import com.lumen.music.feature.detail.DetailHarness.Companion.lofi
import com.lumen.music.feature.player.CreditsTags
import com.lumen.music.feature.player.TrackOptionsTags
import com.lumen.music.feature.search.reviveSharedUiDispatcher
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.testutil.testArtist
import com.lumen.music.testutil.testPlaylist
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class DetailScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val harness = DetailHarness()
    private val iona = artistKey(SourceId.AUDIUS, "Iona Veyl")
    private val tracks = listOf(FixtureCatalog.ApricotReceiver.copy(source = SourceId.AUDIUS)) + List(5) { lofi(SourceId.AUDIUS, "t$it") }

    @Before
    fun setUp() {
        reviveSharedUiDispatcher()
        harness.audius.playlists =
            listOf(testPlaylist(SourceId.AUDIUS, "p1", title = "Afterglow Index", trackCount = tracks.size).copy(tracks = tracks))
        harness.audius.artists = listOf(testArtist(SourceId.AUDIUS, "artist-Iona Veyl", name = "Iona Veyl").copy(followers = 1_200_000))
        harness.audius.tracks = tracks.drop(1)
    }

    @After
    fun tearDown() = harness.close()

    @Composable
    private fun Shell(content: @Composable () -> Unit) {
        val player by harness.player.state.collectAsState()
        LumenTheme {
            OverlayHost {
                LumenShell(
                    chromeMode = ChromeMode.MiniPlayerOnly,
                    player = player,
                    actions = PlayerActions(),
                    selectedTab = TopLevelDestination.Home,
                    onTabSelected = {},
                    playerExpanded = false,
                    onPlayerExpandedChange = {},
                    showSplash = false,
                    onSplashBloomFinished = {},
                ) { Box(Modifier.fillMaxSize()) { content() } }
            }
        }
    }

    private fun playlistViewModel() =
        PlaylistDetailViewModel(
            harness.route("audius:p1"),
            harness.playlistLoader,
            harness.collections,
            harness.connectivity,
            harness.player,
            harness.libraryItems,
            harness.downloads,
        )

    private fun artistViewModel() =
        ArtistViewModel(harness.route(iona), harness.catalog, harness.library, harness.connectivity, harness.player)

    @Test
    fun given_artistPage_when_followTapped_then_togglesAndPersists() {
        val viewModel = artistViewModel()
        composeRule.setContent { Shell { ArtistScreen(onBack = {}, onOpen = {}, viewModel = viewModel) } }
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTags.META).assertExists()

        composeRule.onNodeWithTag(DetailTags.FOLLOW).performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW) and hasText("Following"), TIMEOUT_MS)
        waitFor { runBlocking { harness.library.isFollowing(iona).first() } }
        val reopened = artistViewModel()
        waitFor { reopened.state.value.following }

        composeRule.onNodeWithTag(DetailTags.FOLLOW).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW) and hasText("Follow"), TIMEOUT_MS)
        waitFor { !runBlocking { harness.library.isFollowing(iona).first() } }
    }

    @Test
    fun given_playlistPage_when_rowThreeTapped_then_playbackStartsAtIndexThree() {
        val viewModel = playlistViewModel()
        composeRule.setContent { Shell { PlaylistDetailScreen(onBack = {}, onOpen = {}, viewModel = viewModel) } }
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodesWithTag(DetailTags.TRACK).fetchSemanticsNodes().size >= 4 }

        composeRule.onAllNodesWithTag(DetailTags.TRACK)[3].performClick()

        waitFor { harness.exoPlayer.mediaItemCount == tracks.size }
        assertThat(harness.exoPlayer.currentMediaItemIndex).isEqualTo(3)
        assertThat(harness.exoPlayer.currentMediaItem?.mediaId).isEqualTo(tracks[3].key.value)
    }

    @Test
    fun given_trackOptions_when_songCreditsChosen_then_creditsSheetShowsSourceAndLicense() {
        val viewModel = playlistViewModel()
        composeRule.setContent { Shell { PlaylistDetailScreen(onBack = {}, onOpen = {}, viewModel = viewModel) } }
        composeRule.waitUntilAtLeastOneExists(hasTestTag(DetailTags.TRACK), TIMEOUT_MS)

        composeRule.onAllNodesWithTag(DetailTags.TRACK)[0].performTouchInput { longClick() }
        composeRule.waitUntilExactlyOneExists(hasTestTag(TrackOptionsTags.CREDITS), TIMEOUT_MS)
        composeRule.onNodeWithTag(TrackOptionsTags.CREDITS).performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(CreditsTags.SHEET), TIMEOUT_MS)
        composeRule.onNodeWithTag(CreditsTags.PERFORMED).assertExists()
        composeRule.onNodeWithTag(CreditsTags.WRITTEN).assertExists()
        composeRule.onNodeWithTag(CreditsTags.PRODUCED).assertExists()
        composeRule
            .onNode(
                hasTestTag(CreditsTags.SOURCE) and hasAnyDescendant(hasText("Audius", substring = true, ignoreCase = true)),
                useUnmergedTree = true,
            ).assertExists()
        composeRule
            .onNode(
                hasTestTag(CreditsTags.LICENSE) and hasAnyDescendant(hasText("CC BY-SA 4.0")),
                useUnmergedTree = true,
            ).assertExists()
    }

    @Test
    fun given_trackWithoutCredits_when_creditsOpened_then_onlySourceAndLicenseExtrasShow() {
        val viewModel = playlistViewModel()
        composeRule.setContent { Shell { PlaylistDetailScreen(onBack = {}, onOpen = {}, viewModel = viewModel) } }
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.onAllNodesWithTag(DetailTags.TRACK).fetchSemanticsNodes().size >= 2 }

        composeRule.onAllNodesWithTag(DetailTags.TRACK)[1].performTouchInput { longClick() }
        composeRule.waitUntilExactlyOneExists(hasTestTag(TrackOptionsTags.CREDITS), TIMEOUT_MS)
        composeRule.onNodeWithTag(TrackOptionsTags.CREDITS).performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(CreditsTags.SHEET), TIMEOUT_MS)
        composeRule.onNodeWithTag(CreditsTags.WRITTEN).assertDoesNotExist()
        composeRule.onNodeWithTag(CreditsTags.PRODUCED).assertDoesNotExist()
        composeRule.onNodeWithTag(CreditsTags.SOURCE).assertExists()
        composeRule
            .onNode(hasTestTag(CreditsTags.LICENSE) and hasAnyDescendant(hasText("Not specified by the artist")), useUnmergedTree = true)
            .assertExists()
    }

    private fun waitFor(condition: () -> Boolean) {
        composeRule.waitUntil(TIMEOUT_MS) {
            harness.idleMain()
            condition()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
