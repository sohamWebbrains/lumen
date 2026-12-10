package com.lumen.music.feature.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.history.HistoryGrouping
import com.lumen.music.domain.model.Artwork
import com.lumen.music.domain.model.HistoryEntry
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.Track
import com.lumen.music.feature.player.PlayerSheets
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase10ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val playing =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 82_000,
            durationMs = 228_000,
        )

    private fun track(title: String): Track = FixtureCatalog.AllTracks.first { it.title == title }

    private fun item(
        kind: LibraryItemKind,
        title: String,
        creator: String? = null,
        count: Int? = null,
        local: Boolean = false,
    ) = LibraryItem(kind, "local:$title", title, creator, null, count, pinned = false, local = local, addedAt = 0, lastPlayedAt = null)

    private val libraryItems =
        listOf(
            item(LibraryItemKind.Playlist, "Afterglow Index", "You", 36, local = true),
            item(LibraryItemKind.Artist, "Iona Veyl"),
            item(LibraryItemKind.Album, "Hollow Prism", "Maro Venn"),
            item(LibraryItemKind.Playlist, "Low Sun Club", "You", 32, local = true),
            item(LibraryItemKind.Artist, "Senn Tavi"),
            item(LibraryItemKind.Playlist, "Dune Register", "Moth Vale", 28),
        )

    private val library = LibraryUiState(loaded = true, items = libraryItems, likedCount = 248)

    private val summaries =
        listOf(
            "Afterglow Index" to 36,
            "Low Sun Club" to 32,
            "Silt Atlas" to 18,
            "Tidal Syntax" to 24,
            "Dune Register" to 28,
            "Wire Garden" to 16,
        ).mapIndexed { index, (title, count) -> LocalPlaylistSummary("p$index", title, null, null, Artwork.None, count, false, 0) }

    private val playlistActions =
        object : PlaylistActions {
            override val playlists: Flow<List<LocalPlaylistSummary>> = flowOf(summaries)

            override fun playlistsContaining(track: Track): Flow<Set<String>> = flowOf(setOf("p0"))

            override suspend fun addToPlaylists(
                track: Track,
                ids: Set<String>,
            ): Int = ids.size

            override suspend fun create(
                name: String,
                tracks: List<Track>,
            ): String = "new"
        }

    @Composable
    private fun Shell(
        chrome: ChromeMode = ChromeMode.Full,
        player: PlayerUiState = playing,
        open: (OverlayController, PlayerSheets) -> Unit = { _, _ -> },
        content: @Composable () -> Unit,
    ) {
        val overlays = remember { OverlayController() }
        val sheets = remember { PlayerSheets(overlays, playlists = playlistActions) }
        LumenTheme {
            LumenShell(
                chromeMode = chrome,
                player = player,
                actions = PlayerActions(),
                selectedTab = TopLevelDestination.Library,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                overlayController = overlays,
                sheets = sheets,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
        LaunchedEffect(Unit) { open(overlays, sheets) }
    }

    private fun capture(name: String) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    }

    @Test
    fun given_mixedLibrary_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { LibraryContent(library, LibraryActions()) } }

        capture("08-your-library")
    }

    @Test
    fun given_gridView_when_opened_then_cardsShow() {
        composeRule.setContent { Shell { LibraryContent(library.copy(grid = true), LibraryActions()) } }

        capture("08-your-library-grid")
    }

    @Test
    fun given_emptyLibrary_when_opened_then_emptyStateShows() {
        composeRule.setContent { Shell(player = PlayerUiState()) { LibraryContent(LibraryUiState(loaded = true), LibraryActions()) } }

        capture("35b-empty-library")
    }

    @Test
    fun given_likedTracks_when_likedSongsOpened_then_matchesScreenshot() {
        val tracks =
            listOf("Apricot Receiver", "Glass Meridian", "Silt in Stereo", "Quiet Antenna", "Lantern Lattice", "Mica at Midnight")
                .map(::track)
        composeRule.setContent { Shell { LikedSongsContent(LikedUiState(true, tracks), LikedActions()) } }

        capture("09-liked-songs")
    }

    @Test
    fun given_track_when_addToPlaylistOpened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(chrome = ChromeMode.MiniPlayerOnly, open = { _, sheets -> sheets.addToPlaylist(FixtureCatalog.ApricotReceiver) }) {
                LibraryContent(library, LibraryActions())
            }
        }
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.onNodeWithTag(LibraryTags.addRow("p2")).performClick()

        capture("17-add-to-playlist")
    }

    @Test
    fun given_library_when_createPlaylistOpened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(open = { overlays, _ -> overlays.showCreatePlaylist {} }) { LibraryContent(library, LibraryActions()) }
        }

        capture("18-create-playlist")
    }

    @Test
    fun given_afterglowDraft_when_editing_then_matchesScreenshot() {
        val draft =
            PlaylistDraft(
                name = "Afterglow Index",
                description = "Warm loops for the walk home.",
                coverUri = null,
                tracks = listOf("Apricot Receiver", "Silt in Stereo", "Glass Meridian", "Quiet Antenna", "Lantern Lattice").map(::track),
            )
        composeRule.setContent {
            Shell(chrome = ChromeMode.None, player = PlayerUiState()) {
                EditPlaylistContent(EditPlaylistLoad.Ready(draft, draft), EditPlaylistActions())
            }
        }

        capture("19-edit-playlist")
    }

    @Test
    fun given_listeningHistory_when_recentlyPlayedOpened_then_matchesScreenshot() {
        val zone = ZoneId.of("Asia/Kolkata")
        val now = ZonedDateTime.of(2026, 12, 10, 22, 0, 0, 0, zone)

        fun at(
            daysAgo: Long,
            hour: Int,
            minute: Int,
        ) = now
            .minusDays(daysAgo)
            .withHour(hour)
            .withMinute(minute)
            .toInstant()
            .toEpochMilli()
        val entries =
            listOf(
                HistoryEntry(track("Apricot Receiver"), at(0, 21, 37), null, null),
                HistoryEntry(track("Quiet Antenna"), at(0, 20, 54), null, null),
                HistoryEntry(track("Opal Relay"), at(0, 19, 26), null, null),
                HistoryEntry(track("Glass Meridian"), at(1, 22, 12), null, null),
                HistoryEntry(track("Mica at Midnight"), at(1, 20, 10), null, null),
                HistoryEntry(track("Silt in Stereo"), at(1, 18, 52), null, null),
                HistoryEntry(track("Lantern Lattice"), at(3, 21, 14), null, null),
                HistoryEntry(track("Midnight Filament"), at(3, 16, 32), null, null),
            )
        val state = HistoryUiState(true, HistoryGrouping.group(entries, now.toInstant(), zone), zone)
        composeRule.setContent {
            Shell(chrome = ChromeMode.MiniPlayerOnly) { RecentlyPlayedContent(state, HistoryActions(), locale = Locale.US) }
        }

        capture("20-recently-played")
    }

    @Test
    fun given_noHistory_when_recentlyPlayedOpened_then_emptyStateShows() {
        composeRule.setContent {
            Shell(chrome = ChromeMode.MiniPlayerOnly, player = PlayerUiState()) {
                RecentlyPlayedContent(HistoryUiState(loaded = true), HistoryActions(), locale = Locale.US)
            }
        }

        capture("20-recently-played-empty")
    }

    private companion object {
        const val SETTLE_MS = 1_500L
    }
}
