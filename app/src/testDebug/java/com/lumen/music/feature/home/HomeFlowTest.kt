package com.lumen.music.feature.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumen.music.MainActivity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.feature.detail.DetailTags
import com.lumen.music.feature.mix.MadeForYouTags
import com.lumen.music.feature.shell.LumenRootTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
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
class HomeFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var preferences: UserPreferencesRepository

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
        runBlocking { preferences.update { it.copy(onboardingDone = true, selectedGenres = setOf("lofi", "ambient", "jazz")) } }
    }

    @Test
    fun given_home_when_shortcutTapped_then_opensPlaylistScreen() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilAtLeastOneExists(hasTestTag(HomeTags.SHORTCUT), TIMEOUT_MS)

            composeRule.onAllNodesWithTag(HomeTags.SHORTCUT).onFirst().performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.PLAYLIST), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.TITLE), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(DetailTags.TRACK), TIMEOUT_MS)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()
        }
    }

    @Test
    fun given_home_when_madeForYouOpened_then_mixOpensPlaylist() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntilAtLeastOneExists(hasTestTag(HomeTags.MIX_CARD), TIMEOUT_MS)

            composeRule.onAllNodesWithContentDescription("See all")[0].performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.MADE_FOR_YOU), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(MadeForYouTags.CARD), TIMEOUT_MS)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()
            composeRule.onAllNodesWithTag(MadeForYouTags.CARD).onFirst().performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.PLAYLIST), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.TITLE) and hasText("Daily Mix 1"), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(DetailTags.TRACK), TIMEOUT_MS)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
