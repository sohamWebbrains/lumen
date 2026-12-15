package com.lumen.music.feature.detail

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.MainActivity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SearchTab
import com.lumen.music.feature.genre.GenreTags
import com.lumen.music.feature.player.CreditsTags
import com.lumen.music.feature.player.TrackOptionsTags
import com.lumen.music.feature.search.SearchTags
import com.lumen.music.feature.search.SearchViewModel
import com.lumen.music.feature.search.reviveSharedUiDispatcher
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
import java.time.Duration
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h914dp-420dpi")
class DetailFlowTest {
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
    fun given_genrePage_when_artistOpenedAndFollowed_then_artistPagePersistsFollow() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openSearchTab()
            composeRule.onNodeWithTag(SearchTags.GENRE_TILE + "lofi").performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.ARTIST), TIMEOUT_MS)

            composeRule.onAllNodesWithTag(GenreTags.ARTIST).onFirst().performSemanticsAction(SemanticsActions.OnClick)

            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.ARTIST), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(DetailTags.TRACK), TIMEOUT_MS)
            composeRule.onNodeWithTag(DetailTags.FOLLOW).performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW) and hasText("Following"), TIMEOUT_MS)
            composeRule.waitUntil(TIMEOUT_MS) { runBlocking { library.followedArtists.first() }.isNotEmpty() }

            composeRule.onNodeWithTag(DetailTags.BACK).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.ARTIST), TIMEOUT_MS)
        }
    }

    @Test
    fun given_artistPageOpen_when_activityRecreated_then_samePageIsRestored() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openSearchTab()
            composeRule.onNodeWithTag(SearchTags.GENRE_TILE + "lofi").performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.ARTIST), TIMEOUT_MS)
            composeRule.onAllNodesWithTag(GenreTags.ARTIST).onFirst().performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW), TIMEOUT_MS)

            scenario.recreate()

            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.FOLLOW), TIMEOUT_MS)
            composeRule.onNodeWithTag(DetailTags.BACK).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(GenreTags.ARTIST), TIMEOUT_MS)
        }
    }

    @Test
    fun given_albumSearch_when_albumOpened_then_tracksAndCreditsShow() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openSearchTab()
            val field = hasSetTextAction() and hasAnyAncestor(hasTestTag(SearchTags.FIELD))
            composeRule.onNode(field).performClick()
            composeRule.onNode(field).performTextInput("amber fold")
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SearchViewModel.DEBOUNCE_MS + 1))
            composeRule.waitUntilExactlyOneExists(hasTestTag(SearchTags.TAB + SearchTab.Albums.ordinal), TIMEOUT_MS)
            composeRule.onNodeWithTag(SearchTags.TAB + SearchTab.Albums.ordinal).performClick()
            composeRule.waitUntilAtLeastOneExists(hasTestTag(SearchTags.ENTITY) and hasText("The Amber Fold"), TIMEOUT_MS)

            composeRule.onAllNodesWithTag(SearchTags.ENTITY).onFirst().performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.ALBUM), TIMEOUT_MS)
            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.TITLE) and hasText("The Amber Fold"), TIMEOUT_MS)
            composeRule.waitUntilAtLeastOneExists(hasTestTag(DetailTags.TRACK), TIMEOUT_MS)

            composeRule.onAllNodesWithTag(DetailTags.TRACK).onFirst().performTouchInput { longClick() }
            composeRule.waitUntilExactlyOneExists(hasTestTag(TrackOptionsTags.CREDITS), TIMEOUT_MS)
            composeRule.onNodeWithTag(TrackOptionsTags.CREDITS).performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(CreditsTags.SHEET), TIMEOUT_MS)
            assertThat(composeRule.onAllNodesWithTag(CreditsTags.LICENSE).fetchSemanticsNodes()).hasSize(1)
            composeRule.onNodeWithTag(CreditsTags.SOURCE).assertExists()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
