package com.lumen.music.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.audio.EqMath
import com.lumen.music.domain.audio.EqPreset
import com.lumen.music.feature.about.AboutContent
import com.lumen.music.feature.about.AboutTags
import com.lumen.music.feature.about.AppVersion
import com.lumen.music.feature.about.GeneratedLicenseCatalog
import com.lumen.music.feature.about.LicenseContent
import com.lumen.music.feature.equalizer.EqualizerActions
import com.lumen.music.feature.equalizer.EqualizerContent
import com.lumen.music.feature.equalizer.EqualizerState
import com.lumen.music.feature.equalizer.EqualizerTags
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import com.lumen.music.testutil.ScreenshotLumenTheme
import com.lumen.music.testutil.ScreenshotTheme
import com.lumen.music.testutil.captureThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase14ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val overlays = OverlayController()
    private val playing =
        PlayerUiState(
            connected = true,
            current = FixtureCatalog.ApricotReceiver,
            isPlaying = true,
            positionMs = 82_000,
            durationMs = 228_000,
        )
    private val settings =
        SettingsState(loaded = true, name = "Orris Fern", themeMode = ThemeMode.Dark, glassIntensity = 0.65f, dynamicColor = true)
    private val playback = PlaybackSettingsState(crossfade = true, crossfadeSeconds = 6, normalize = true)
    private val electronic =
        EqualizerState(true, EqPreset.Electronic, EqMath.bandsOf(EqPreset.Electronic)!!, bassDb = 2f, trebleDb = 3f)

    @Composable
    private fun Shell(
        chrome: ChromeMode = ChromeMode.None,
        content: @Composable () -> Unit,
    ) {
        ScreenshotLumenTheme(themeMode = ScreenshotTheme.mode) {
            LumenShell(
                chromeMode = chrome,
                player = playing,
                actions = PlayerActions(),
                selectedTab = TopLevelDestination.Profile,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                overlayController = overlays,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
    }

    private fun capture(name: String) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        composeRule.captureThemes(name)
    }

    private fun licenses() =
        runBlocking { GeneratedLicenseCatalog(ApplicationProvider.getApplicationContext(), Dispatchers.Unconfined).projects() }

    @Test
    fun given_settings_when_opened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(ChromeMode.Full) {
                SettingsContent(settings.copy(themeMode = ScreenshotTheme.mode), SettingsLinks(), SettingsActions())
            }
        }
        capture("31-settings")

        composeRule.onNodeWithTag(SettingsTags.ABOUT).performScrollTo()
        capture("31-settings-end")
    }

    @Test
    fun given_settingsSheets_when_opened_then_matchScreenshots() {
        composeRule.setContent { Shell(ChromeMode.Full) { SettingsContent(settings, SettingsLinks(), SettingsActions()) } }
        overlays.showSheet { NotificationSettingsContent(newReleases = true, systemAllowed = false, {}, {}) }
        capture("31-notifications")
        composeRule.runOnIdle { overlays.dismiss() }
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)

        overlays.showSheet { PrivacyContent({}, {}, {}) }
        capture("31-privacy")
    }

    @Test
    fun given_settings_when_controlsUsed_then_callbacksFire() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            Shell {
                SettingsContent(
                    settings,
                    SettingsLinks(
                        onPlayback = { calls += "playback" },
                        onEqualizer = { calls += "equalizer" },
                        onAudioQuality = { calls += "quality" },
                        onStorage = { calls += "storage" },
                        onSources = { calls += "sources" },
                        onAbout = { calls += "about" },
                    ),
                    SettingsActions(
                        onAccount = { calls += "account" },
                        onTheme = { calls += it.name },
                        onGlassIntensity = { calls += "glass $it" },
                        onDynamicColor = { calls += "dynamic $it" },
                        onReduceMotion = { calls += "motion $it" },
                        onNotifications = { calls += "notifications" },
                        onPrivacy = { calls += "privacy" },
                    ),
                )
            }
        }
        listOf(
            SettingsTags.ACCOUNT,
            SettingsTags.PLAYBACK,
            SettingsTags.EQUALIZER,
            SettingsTags.AUDIO_QUALITY,
            SettingsTags.STORAGE,
            SettingsTags.SOURCES,
            SettingsTags.theme(ThemeMode.Light),
            SettingsTags.theme(ThemeMode.System),
            SettingsTags.DYNAMIC_COLOR,
            SettingsTags.REDUCE_MOTION,
            SettingsTags.NOTIFICATIONS,
            SettingsTags.PRIVACY,
            SettingsTags.ABOUT,
        ).forEach { composeRule.onNodeWithTag(it).performScrollTo().performClick() }
        composeRule.onNodeWithTag(SettingsTags.GLASS).performSemanticsAction(SemanticsActions.SetProgress) { it(0.8f) }

        assertThat(calls)
            .containsExactly(
                "account",
                "playback",
                "equalizer",
                "quality",
                "storage",
                "sources",
                "Light",
                "System",
                "dynamic false",
                "motion true",
                "notifications",
                "privacy",
                "about",
                "glass 0.8",
            ).inOrder()
    }

    @Test
    fun given_playbackSettings_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { PlaybackSettingsContent(playback, PlaybackSettingsActions()) } }
        capture("32-playback-settings")
    }

    @Test
    fun given_olderPhone_when_playbackOpened_then_normalizeIsHiddenAndCrossfadeStartsOff() {
        composeRule.setContent {
            Shell {
                PlaybackSettingsContent(
                    PlaybackSettingsState(normalizeSupported = false),
                    PlaybackSettingsActions(),
                )
            }
        }

        composeRule.onNodeWithTag(PlaybackSettingsTags.NORMALIZE).assertDoesNotExist()
        composeRule.onNodeWithTag(PlaybackSettingsTags.CROSSFADE).assertIsOff()
    }

    @Test
    fun given_equalizer_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { EqualizerContent(electronic, EqualizerActions()) } }
        capture("29-equalizer")
    }

    @Test
    fun given_equalizerOff_when_opened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell { EqualizerContent(electronic.copy(enabled = false, preset = EqPreset.Custom), EqualizerActions()) }
        }
        capture("29-equalizer-off")
    }

    @Test
    fun given_equalizer_when_dragged_then_bandsAndKnobsFollowTheFinger() {
        var state by mutableStateOf(EqualizerState(enabled = true))
        composeRule.setContent {
            Shell {
                EqualizerContent(
                    state,
                    EqualizerActions(
                        onBand = { index, gain -> state = state.copy(bands = EqMath.withBand(state.bands, index, gain)) },
                        onBass = { state = state.copy(bassDb = it) },
                        onTreble = { state = state.copy(trebleDb = it) },
                    ),
                )
            }
        }
        composeRule.onNodeWithTag(EqualizerTags.band(1)).performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(0f, -height / 8f)) }
            up()
        }
        composeRule.onNodeWithTag(EqualizerTags.band(4)).performSemanticsAction(SemanticsActions.SetProgress) { it(-3.2f) }
        composeRule.onNodeWithTag(EqualizerTags.BASS).performScrollTo().performTouchInput {
            down(Offset(width * 0.5f, height * 0.1f))
            moveTo(Offset(width * 0.9f, height * 0.5f))
            moveTo(Offset(width * 0.5f, height * 0.9f))
            up()
        }

        assertThat(state.bands[1]).isEqualTo(6f)
        assertThat(state.bands[4]).isEqualTo(-3f)
        assertThat(state.bands[0]).isEqualTo(0f)
        assertThat(state.bassDb).isAtLeast(4f)
        assertThat(state.trebleDb).isEqualTo(0f)
    }

    @Test
    fun given_about_when_opened_then_matchesScreenshot() {
        val projects = licenses()
        composeRule.setContent { Shell { AboutContent(projects, AppVersion("1.0.0", 1), {}, {}) } }
        capture("34-about")

        composeRule.onNodeWithTag(AboutTags.SCREEN).performScrollToNode(hasTestTag(AboutTags.MADE))
        composeRule.onNodeWithTag(AboutTags.MADE).assertIsDisplayed()
        capture("34-about-end")
    }

    @Test
    fun given_license_when_opened_then_matchesScreenshot() {
        val projects = licenses()
        composeRule.setContent { Shell { AboutContent(projects, AppVersion("1.0.0", 1), {}, {}) } }
        composeRule.runOnIdle { overlays.showSheet(scrollable = false) { LicenseContent(projects.first { it.name == "OkHttp" }) } }
        capture("34-license")
    }

    private companion object {
        const val SETTLE_MS = 1_500L
    }
}
