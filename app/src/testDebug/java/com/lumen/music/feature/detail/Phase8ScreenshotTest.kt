package com.lumen.music.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.data.source.fixture.FixtureMusicSource
import com.lumen.music.domain.model.ContentKey
import com.lumen.music.feature.player.showCredits
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase8ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = FixtureMusicSource()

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
        expanded: Boolean = false,
        offline: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        LumenTheme {
            OverlayHost {
                LumenShell(
                    chromeMode = ChromeMode.MiniPlayerOnly,
                    player = player,
                    actions = PlayerActions(),
                    selectedTab = TopLevelDestination.Home,
                    onTabSelected = {},
                    playerExpanded = expanded,
                    onPlayerExpandedChange = {},
                    showSplash = false,
                    onSplashBloomFinished = {},
                    offline = offline,
                ) { Box(Modifier.fillMaxSize()) { content() } }
            }
        }
    }

    private val afterglow = FixtureCatalog.Playlists.first { it.title == "Afterglow Index" }

    private fun playlistState() =
        PlaylistDetailUiState(
            load =
                DetailLoad.Ready(
                    PlaylistDetail(
                        key = afterglow.key,
                        origin = PlaylistOrigin.Remote,
                        title = afterglow.title,
                        owner = afterglow.owner,
                        ownerAvatar = null,
                        artwork = null,
                        source = afterglow.source,
                        tracks = afterglow.tracks,
                        trackCount = afterglow.trackCount,
                        shareUrl = "https://audius.co/orrisfern/playlist/afterglow-index",
                        knownDurationMs = AFTERGLOW_DURATION_MS,
                    ),
                ),
        )

    private fun albumState(): AlbumDetailUiState {
        val album = FixtureCatalog.Albums.first { it.title == "The Amber Fold" }.copy(shareUrl = "https://www.jamendo.com/album/amber-fold")
        val more = runBlocking { source.artistAlbums(ContentKey.rawIdOf(album.artist.key), 0) }.filterNot { it.key == album.key }
        return AlbumDetailUiState(DetailLoad.Ready(AlbumDetail(album, null, more)))
    }

    private fun artistState(): ArtistUiState {
        val artist = FixtureCatalog.Artists.first { it.name == "Iona Veyl" }
        val id = ContentKey.rawIdOf(artist.key)
        val detail =
            runBlocking {
                ArtistDetail(
                    artist = artist,
                    popular = source.artistTracks(id, 0).take(ArtistViewModel.POPULAR),
                    albums = source.artistAlbums(id, 0),
                    singles = source.artistSingles(id, 0),
                    related = source.relatedArtists(id),
                )
            }
        return ArtistUiState(DetailLoad.Ready(detail))
    }

    @Test
    fun given_afterglowIndex_when_playlistPage_then_matchesScreenshot() {
        composeRule.setContent {
            Shell { PlaylistDetailContent(playlistState(), PlaylistDetailActions(), rememberArtworkPlaceholder(afterglow.key, null)) }
        }

        composeRule.onRoot().captureRoboImage(path("10-playlist-detail"))
    }

    @Test
    fun given_loading_when_playlistPage_then_shimmerShows() {
        composeRule.setContent {
            Shell {
                PlaylistDetailContent(
                    PlaylistDetailUiState(),
                    PlaylistDetailActions(),
                    rememberArtworkPlaceholder(afterglow.key, null),
                )
            }
        }

        composeRule.onRoot().captureRoboImage(path("10-playlist-detail-loading"))
    }

    @Test
    fun given_offline_when_playlistPage_then_offlineShows() {
        composeRule.setContent {
            Shell(PlayerUiState(), offline = true) {
                PlaylistDetailContent(
                    PlaylistDetailUiState(DetailLoad.Failed(offline = true)),
                    PlaylistDetailActions(),
                    rememberArtworkPlaceholder(afterglow.key, null),
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(BANNER_MS)
        composeRule.onRoot().captureRoboImage(path("10-playlist-detail-offline"))
    }

    @Test
    fun given_amberFold_when_albumPage_then_matchesScreenshot() {
        val state = albumState()
        composeRule.setContent {
            Shell {
                AlbumDetailContent(
                    state,
                    AlbumDetailActions(),
                    rememberArtworkPlaceholder(
                        state.load.content!!
                            .album.key,
                        "Lo-fi",
                    ),
                )
            }
        }

        composeRule.onRoot().captureRoboImage(path("11-album-detail"))
    }

    @Test
    fun given_ionaVeyl_when_artistPage_then_matchesScreenshot() {
        val state = artistState()
        composeRule.setContent {
            Shell {
                ArtistContent(
                    state,
                    ArtistActions(),
                    rememberArtworkPlaceholder(
                        state.load.content!!
                            .artist.key,
                        null,
                    ),
                )
            }
        }

        composeRule.onRoot().captureRoboImage(path("12-artist-profile"))
    }

    @Test
    fun given_apricotReceiver_when_creditsOpen_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(expanded = true) {
                val overlays = LocalOverlayController.current
                LaunchedEffect(Unit) { overlays.showCredits(FixtureCatalog.ApricotReceiver) }
            }
        }
        composeRule.mainClock.advanceTimeBy(SHEET_SETTLE_MS)

        composeRule.onRoot().captureRoboImage(path("25-song-credits"))
    }

    private fun path(name: String) = "src/test/screenshots/screens/$name.png"

    private companion object {
        const val SHEET_SETTLE_MS = 1_500L
        const val BANNER_MS = 1_500L
        const val AFTERGLOW_DURATION_MS = 8_040_000L
    }
}
