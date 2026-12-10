package com.lumen.music.feature.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.feature.home.Greeting
import com.lumen.music.feature.home.InterimHomeContent
import com.lumen.music.feature.home.InterimHomeUiState
import com.lumen.music.feature.onboarding.OnboardingArtistsContent
import com.lumen.music.feature.onboarding.OnboardingArtistsUiState
import com.lumen.music.feature.onboarding.OnboardingGenresContent
import com.lumen.music.feature.onboarding.OnboardingGenresUiState
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase5ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val genresState =
        OnboardingGenresUiState(GenreCatalog.Genres, selected = setOf("lofi", "ambient", "jazz"))

    private val artistsState =
        FixtureCatalog.Artists.let { artists ->
            val picked = artists.filter { it.name in setOf("Iona Veyl", "Maro Venn", "Cato Vell") }
            OnboardingArtistsUiState(artists = artists, loading = false, selected = picked.associateBy { it.key })
        }

    @Composable
    private fun Screen(content: @Composable () -> Unit) {
        LumenTheme {
            Box(Modifier.fillMaxSize()) {
                LumenBackdrop()
                content()
            }
        }
    }

    @Test
    fun given_launch_when_splashBloomed_then_matchesScreenshot() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Screen { SplashOverlay(onBloomFinished = {}) } }
        composeRule.mainClock.advanceTimeBy(SPLASH_SETTLE_MILLIS)

        composeRule.onRoot().captureRoboImage(path("01-splash"))
    }

    @Test
    fun given_threeGenres_when_onboardingGenres_then_matchesScreenshot() {
        composeRule.setContent { Screen { OnboardingGenresContent(genresState, {}, {}, {}) } }

        composeRule.onRoot().captureRoboImage(path("02-onboarding-genres"))
    }

    @Test
    fun given_threeArtists_when_onboardingArtists_then_matchesScreenshot() {
        composeRule.setContent { Screen { OnboardingArtistsContent(artistsState, {}, {}, {}, {}, {}) } }

        composeRule.onRoot().captureRoboImage(path("03-onboarding-artists"))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun given_smallScreen_when_onboardingGenres_then_noClipping() {
        composeRule.setContent { Screen { OnboardingGenresContent(genresState, {}, {}, {}) } }

        composeRule.onRoot().captureRoboImage(path("02-onboarding-genres-small"))
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun given_smallScreen_when_onboardingArtists_then_noClipping() {
        composeRule.setContent { Screen { OnboardingArtistsContent(artistsState, {}, {}, {}, {}, {}) } }

        composeRule.onRoot().captureRoboImage(path("03-onboarding-artists-small"))
    }

    @Test
    fun given_trackPlaying_when_homeTab_then_chromeFloatsOverContent() {
        val trending = FixtureCatalog.Trending
        val player =
            PlayerUiState(connected = true, current = trending.first(), isPlaying = true, positionMs = 60_000, durationMs = 228_000)
        composeRule.setContent {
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
                    InterimHomeContent(
                        state =
                            InterimHomeUiState(
                                greeting = Greeting.Evening,
                                genres = GenreCatalog.Genres.filter { it.id in genresState.selected },
                                trending = trending,
                                loading = false,
                            ),
                        onPlay = {},
                        onRetry = {},
                    )
                }
            }
        }

        composeRule.onRoot().captureRoboImage(path("shell-home"))
    }

    private fun path(name: String) = "src/test/screenshots/screens/$name.png"

    private companion object {
        const val SPLASH_SETTLE_MILLIS = 1_500L
    }
}
