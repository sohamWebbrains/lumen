package com.lumen.music.feature.home

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlaybackContext
import com.lumen.music.playback.PlaybackEvents
import com.lumen.music.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class HomePlaybackShellTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val exoPlayer: ExoPlayer =
        TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
    private val scope = CoroutineScope(SupervisorJob() + Handler(Looper.getMainLooper()).asCoroutineDispatcher())
    private val controller = PlayerController({ exoPlayer }, scope, PlaybackEvents())

    @After
    fun tearDown() {
        scope.cancel()
        exoPlayer.release()
    }

    @Test
    fun given_homeInShell_when_trendingCardTapped_then_playbackStartsAndMiniPlayerAppears() {
        val trending = HomeFixtures.Ready.trending.items
        composeRule.setContent {
            val player by controller.state.collectAsState()
            LumenTheme {
                LumenShell(
                    chromeMode = ChromeMode.Full,
                    player = player,
                    actions = PlayerActions(),
                    selectedTab = TopLevelDestination.Home,
                    onTabSelected = {},
                    playerExpanded = false,
                    onPlayerExpandedChange = {},
                    showSplash = false,
                    onSplashBloomFinished = {},
                ) {
                    HomeContent(
                        HomeFixtures.Ready,
                        HomeActions(
                            onPlayTrending = {
                                controller.play(
                                    trending,
                                    it,
                                    PlaybackContext(PlaybackContext.TYPE_TRENDING, "trending", null),
                                )
                            },
                        ),
                    )
                }
            }
        }
        composeRule.onNodeWithTag(LumenRootTags.MINI_PLAYER).assertDoesNotExist()

        composeRule.onAllNodesWithTag(HomeTags.TRENDING_CARD)[1].performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.MINI_PLAYER), TIMEOUT_MS)
        assertThat(exoPlayer.currentMediaItem?.mediaId).isEqualTo(trending[1].key.value)
        assertThat(exoPlayer.mediaItemCount).isEqualTo(trending.size)
        composeRule
            .onNode(hasText(trending[1].title) and hasAnyAncestor(hasTestTag(LumenRootTags.MINI_PLAYER)), useUnmergedTree = true)
            .assertExists()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
