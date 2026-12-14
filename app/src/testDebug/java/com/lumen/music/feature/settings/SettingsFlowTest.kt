package com.lumen.music.feature.settings

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.MainActivity
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.releases.NewReleasesChecker
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.audio.EqPreset
import com.lumen.music.feature.about.AboutTags
import com.lumen.music.feature.equalizer.EqualizerTags
import com.lumen.music.feature.home.HomeTags
import com.lumen.music.feature.library.LibraryTags
import com.lumen.music.feature.profile.ProfileTags
import com.lumen.music.feature.settings.SettingsTags
import com.lumen.music.feature.shell.LumenRootTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.time.Clock
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h914dp-420dpi")
class SettingsFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var preferences: UserPreferencesRepository

    @Inject
    lateinit var library: LibraryRepository

    @Inject
    lateinit var history: HistoryRepository

    @Inject
    lateinit var checker: NewReleasesChecker

    @Inject
    lateinit var database: LumenDatabase

    @Inject
    lateinit var clock: Clock

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.getSharedPreferences("lumen_developer", Context.MODE_PRIVATE).edit(commit = true) { putBoolean("fixture_mode", true) }
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
        hiltRule.inject()
        runBlocking { preferences.update { it.copy(onboardingDone = true, selectedGenres = setOf("lofi"), profileName = "Orris") } }
    }

    private fun waitFor(tag: String) = composeRule.waitUntilAtLeastOneExists(hasTestTag(tag), TIMEOUT_MS)

    @Test
    fun given_profile_when_settingsChanged_then_everyPageOpensAndTheAppFollows() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor(HomeTags.BELL)
            composeRule.onNode(hasText("Profile")).performClick()
            waitFor(ProfileTags.SETTINGS)
            composeRule.onNodeWithTag(ProfileTags.SETTINGS).performClick()
            waitFor(SettingsTags.SCREEN)
            composeRule.waitUntilAtLeastOneExists(hasText("Orris"), TIMEOUT_MS)

            composeRule.onNodeWithTag(SettingsTags.ACCOUNT).performClick()
            waitFor(ProfileTags.EDIT_NAME)
            composeRule
                .onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(ProfileTags.EDIT_NAME)))
                .performTextReplacement("Nova")
            composeRule.onNodeWithTag(ProfileTags.EDIT_SAVE).performClick()
            composeRule.waitUntilDoesNotExist(hasTestTag(ProfileTags.EDIT_SHEET), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasText("Nova"), TIMEOUT_MS)

            tap(SettingsTags.theme(ThemeMode.Light))
            waitUntilSettled { runBlocking { preferences.current().themeMode } == ThemeMode.Light }
            waitUntilSettled { scenario.lightBars() }

            visit(SettingsTags.PLAYBACK, PlaybackSettingsTags.SCREEN) {
                tap(PlaybackSettingsTags.MONO)
                waitUntilSettled { runBlocking { preferences.current().monoAudio } }
            }
            visit(SettingsTags.EQUALIZER, EqualizerTags.SCREEN) {
                tap(EqualizerTags.preset(EqPreset.Vocal))
                waitUntilSettled { runBlocking { preferences.current().eqPreset } == EqPreset.Vocal }
                composeRule.onNodeWithTag(EqualizerTags.ENABLED).performScrollTo().assertIsOn()
            }
            visit(SettingsTags.STORAGE, AudioQualityStorageTags.SCREEN, AudioQualityStorageTags.BACK) {
                composeRule.onNodeWithTag(AudioQualityStorageTags.STORAGE).assertIsDisplayed()
            }
            visit(SettingsTags.SOURCES, SourcesSettingsTags.SCREEN, SourcesSettingsTags.BACK) {
                composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertExists()
            }
            visit(SettingsTags.ABOUT, AboutTags.SCREEN) {
                composeRule.waitUntilAtLeastOneExists(hasText("Music credits"), TIMEOUT_MS)
            }
        }
    }

    @Test
    fun given_playHistory_when_clearedFromPrivacy_then_asksFirstAndEmptiesIt() {
        runBlocking { history.recordPlay(FixtureCatalog.ApricotReceiver, clock.millis() - 1_000, 180_000, true) }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(HomeTags.BELL)
            composeRule.onNode(hasText("Profile")).performClick()
            waitFor(ProfileTags.SETTINGS)
            composeRule.onNodeWithTag(ProfileTags.SETTINGS).performClick()
            waitFor(SettingsTags.SCREEN)

            tap(SettingsTags.PRIVACY)
            waitFor(SettingsSheetTags.CLEAR_PLAYS)
            composeRule.onNodeWithTag(SettingsSheetTags.CLEAR_PLAYS).performClick()
            waitFor(LibraryTags.CONFIRM)
            assertThat(runBlocking { history.recentlyPlayed().first() }).hasSize(1)
            composeRule.onNodeWithTag(LibraryTags.CONFIRM).performClick()

            waitUntilSettled { runBlocking { history.recentlyPlayed().first() }.isEmpty() }
        }
    }

    private fun waitUntilSettled(condition: () -> Boolean) =
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.waitForIdle()
            condition()
        }

    private fun tap(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun visit(
        link: String,
        screen: String,
        back: String = SettingsPageTags.BACK,
        check: () -> Unit,
    ) {
        tap(link)
        waitFor(screen)
        check()
        tap(back)
        waitFor(SettingsTags.SCREEN)
        composeRule.waitUntilDoesNotExist(hasTestTag(screen), TIMEOUT_MS)
    }

    private fun ActivityScenario<MainActivity>.lightBars(): Boolean {
        var light = false
        onActivity { light = WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars }
        return light
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}
