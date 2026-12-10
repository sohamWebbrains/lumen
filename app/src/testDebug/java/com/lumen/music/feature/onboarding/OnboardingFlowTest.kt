package com.lumen.music.feature.onboarding

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.MainActivity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.LibraryRepository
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
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h914dp-420dpi")
class OnboardingFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var preferences: UserPreferencesRepository

    @Inject
    lateinit var library: LibraryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("lumen_developer", Context.MODE_PRIVATE).edit(commit = true) { putBoolean("fixture_mode", true) }
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
        hiltRule.inject()
    }

    @Test
    fun given_freshInstall_when_onboardingCompleted_then_homeShownAndRelaunchSkipsOnboarding() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasTestTag(OnboardingTags.GENRES), TIMEOUT_MS)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()

            composeRule.onNodeWithText("Jazz").performClick()
            composeRule.onNodeWithText("Ambient").performClick()
            composeRule.onNodeWithTag(OnboardingTags.CONTINUE).performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(OnboardingTags.ARTISTS), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasText("Iona Veyl"), TIMEOUT_MS)
            composeRule.onNodeWithText("Iona Veyl").performClick()
            composeRule.onNodeWithText("1 artist selected").assertExists()
            composeRule.onNodeWithTag(OnboardingTags.DONE).performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.HOME), TIMEOUT_MS)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertExists()
        }

        val prefs = runBlocking { preferences.current() }
        assertThat(prefs.onboardingDone).isTrue()
        assertThat(prefs.selectedGenres).containsExactly("jazz", "ambient")
        assertThat(runBlocking { library.followedArtists.first() }.map { it.name }).containsExactly("Iona Veyl")

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.HOME), TIMEOUT_MS)
            composeRule.onNodeWithTag(OnboardingTags.GENRES).assertDoesNotExist()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
