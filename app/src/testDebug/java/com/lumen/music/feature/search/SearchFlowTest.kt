package com.lumen.music.feature.search

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumen.music.MainActivity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.feature.genre.GenreTags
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
import java.time.Duration
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h914dp-420dpi")
class SearchFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var preferences: UserPreferencesRepository

    @Before
    fun setUp() {
        reviveSharedUiDispatcher()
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

    private fun openSearchTab() {
        composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.NAV_BAR), TIMEOUT_MS)
        composeRule.onNode(hasText("Search") and hasAnyAncestor(hasTestTag(LumenRootTags.NAV_BAR))).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(LumenRootTags.SEARCH), TIMEOUT_MS)
    }

    @Test
    fun given_searchTab_when_lofiTileTapped_then_genrePageShowsRealContent() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openSearchTab()

            composeRule.onNodeWithTag(SearchTags.GENRE_TILE + "lofi").performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(GenreTags.SCREEN), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasText("Lo-fi Nights"), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.PLAYLIST), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.TRACK), TIMEOUT_MS)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertExists()

            composeRule.onNodeWithTag(GenreTags.BACK).performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(SearchTags.GENRE_TILE + "lofi"), TIMEOUT_MS)
        }
    }

    @Test
    fun given_searchTab_when_midnightTyped_then_mergedResultsWithBadges() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openSearchTab()

            val field = hasSetTextAction() and hasAnyAncestor(hasTestTag(SearchTags.FIELD))
            composeRule.onNode(field).performClick()
            composeRule.onNode(field).performTextInput("midnight")
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SearchViewModel.DEBOUNCE_MS + 1))

            composeRule.waitUntilExactlyOneExists(hasTestTag(SearchTags.TOP_RESULT), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(SearchTags.SONG), TIMEOUT_MS)
            composeRule.onNodeWithTag(SearchTags.TAB + SearchTab.Playlists.ordinal).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(SearchTags.ENTITY), TIMEOUT_MS)
            composeRule.onAllNodesWithTag(SearchTags.ENTITY).onFirst().assertExists()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
