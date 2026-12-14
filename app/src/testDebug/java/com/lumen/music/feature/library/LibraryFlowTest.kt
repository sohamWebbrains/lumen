package com.lumen.music.feature.library

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.SourceId
import com.lumen.music.feature.detail.DetailHarness
import com.lumen.music.feature.detail.DetailTags
import com.lumen.music.feature.detail.PlaylistDetailScreen
import com.lumen.music.feature.detail.PlaylistDetailViewModel
import com.lumen.music.feature.player.NowPlayingTags
import com.lumen.music.feature.player.PlayerSheets
import com.lumen.music.feature.player.TrackOptionsTags
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.ContentTarget
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class LibraryFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val harness = DetailHarness()
    private val apricot = testTrack(SourceId.AUDIUS, "a", title = "Apricot Receiver", artist = "Iona Veyl")
    private val libraryViewModel = LibraryViewModel(harness.libraryItems, harness.library, testPreferences())
    private val playing = PlayerUiState(connected = true, current = apricot, isPlaying = true, positionMs = 1_000, durationMs = 228_000)

    @After
    fun tearDown() = harness.close()

    private fun playlistViewModel(key: String) =
        PlaylistDetailViewModel(
            harness.route(key),
            harness.playlistLoader,
            harness.collections,
            harness.connectivity,
            harness.player,
            harness.libraryItems,
            harness.downloads,
        )

    @Test
    fun given_newPlaylist_when_trackAddedFromNowPlaying_then_itShowsInLibraryAndPlaylistPage() {
        var opened by mutableStateOf<String?>(null)
        var expanded by mutableStateOf(false)
        composeRule.setContent {
            val overlays = remember { OverlayController() }
            val sheets =
                remember {
                    PlayerSheets(overlays = overlays, text = context::getString, playlists = PlaylistActionsHandler(harness.library))
                }
            LumenTheme {
                LumenShell(
                    chromeMode = ChromeMode.Full,
                    player = playing,
                    actions = PlayerActions(),
                    selectedTab = TopLevelDestination.Library,
                    onTabSelected = {},
                    playerExpanded = expanded,
                    onPlayerExpandedChange = { expanded = it },
                    showSplash = false,
                    onSplashBloomFinished = {},
                    overlayController = overlays,
                    sheets = sheets,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        val key = opened
                        if (key == null) {
                            LibraryScreen(
                                onOpen = { target -> if (target is ContentTarget.Playlist) opened = target.key },
                                onEditPlaylist = {},
                                onDownloads = {},
                                onProfile = {},
                                onFindMusic = {},
                                viewModel = libraryViewModel,
                            )
                        } else {
                            val viewModel = remember(key) { playlistViewModel(key) }
                            PlaylistDetailScreen(onBack = { opened = null }, onOpen = {}, viewModel = viewModel)
                        }
                    }
                }
            }
        }

        composeRule.waitUntilExactlyOneExists(hasTestTag(LibraryTags.EMPTY), TIMEOUT_MS)
        composeRule.onNodeWithTag(LibraryTags.CREATE).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(LibraryTags.CREATE_DIALOG), TIMEOUT_MS)
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(LibraryTags.CREATE_FIELD))).performTextInput("Aperture Hours")
        composeRule.onNodeWithTag(LibraryTags.CREATE_CONFIRM).performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.PLAYLIST), TIMEOUT_MS)
        val playlistKey = opened!!
        assertThat(playlistKey).startsWith("local:")
        composeRule.onNodeWithTag(DetailTags.BACK).performClick()
        composeRule.waitUntilAtLeastOneExists(hasTestTag(LibraryTags.ITEM) and hasText("Aperture Hours", substring = true), TIMEOUT_MS)

        expanded = true
        composeRule.waitUntilExactlyOneExists(hasTestTag(NowPlayingTags.MORE), TIMEOUT_MS)
        composeRule.onNodeWithTag(NowPlayingTags.MORE).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(TrackOptionsTags.ADD_TO_PLAYLIST), TIMEOUT_MS)
        composeRule.onNodeWithTag(TrackOptionsTags.ADD_TO_PLAYLIST).performClick()
        val id = playlistKey.substringAfter(':')
        composeRule.waitUntilExactlyOneExists(hasTestTag(LibraryTags.addRow(id)), TIMEOUT_MS)
        composeRule.onNodeWithTag(LibraryTags.addRow(id)).performClick()
        composeRule.onNodeWithTag(LibraryTags.ADD_DONE).performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(TIMEOUT_MS) {
            runBlocking { harness.db.playlistDao().entries(id) }.map { it.trackKey } ==
                listOf(apricot.key.value)
        }

        expanded = false
        composeRule.waitUntilExactlyOneExists(hasTestTag(LibraryTags.ITEM) and hasText("1 track", substring = true), TIMEOUT_MS)
        composeRule.onNode(hasTestTag(LibraryTags.ITEM) and hasText("Aperture Hours", substring = true)).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.PLAYLIST), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.TRACK) and hasText("Apricot Receiver", substring = true), TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
