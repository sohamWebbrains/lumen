package com.lumen.music.feature.profile

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.ui.test.performTextReplacement
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.MainActivity
import com.lumen.music.data.local.db.LumenDatabase
import com.lumen.music.data.local.db.NotificationEntity
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.releases.NewReleasesChecker
import com.lumen.music.data.repository.HistoryRepository
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.feature.detail.DetailTags
import com.lumen.music.feature.home.HomeTags
import com.lumen.music.feature.settings.SettingsTags
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.feature.whatsnew.WhatsNewTags
import com.lumen.music.feature.year.YearTags
import com.lumen.music.navigation.LaunchRequests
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
import java.time.Duration
import javax.inject.Inject

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h914dp-420dpi")
class ProfileFlowTest {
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
    fun given_listeningHistory_when_profileOpened_then_editAndYearInMusicWork() {
        runBlocking {
            val start = clock.instant().minus(Duration.ofDays(40)).toEpochMilli()
            history.recordPlay(FixtureCatalog.ApricotReceiver, start, 180_000, true)
            history.recordPlay(FixtureCatalog.ApricotReceiver, clock.millis() - 1_000, 180_000, true)
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(HomeTags.BELL)
            composeRule.onNode(hasText("Profile")).performClick()
            waitFor(ProfileTags.YEAR_BANNER)

            composeRule.onNodeWithTag(ProfileTags.EDIT).performClick()
            waitFor(ProfileTags.EDIT_NAME)
            composeRule
                .onNode(
                    hasSetTextAction() and hasAnyAncestor(hasTestTag(ProfileTags.EDIT_NAME)),
                ).performTextReplacement("Orris Fern")
            composeRule.onNodeWithTag(ProfileTags.EDIT_SAVE).performClick()
            composeRule.waitUntilExactlyOneExists(hasTestTag(ProfileTags.NAME) and hasText("Orris Fern"), TIMEOUT_MS)
            composeRule.waitUntilDoesNotExist(hasTestTag(ProfileTags.EDIT_SHEET), TIMEOUT_MS)

            composeRule.onNodeWithTag(ProfileTags.YEAR_BANNER).performClick()
            waitFor(YearTags.SHARE)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertDoesNotExist()
            composeRule.onNodeWithTag(YearTags.CLOSE).performClick()
            waitFor(LumenRootTags.PROFILE)

            composeRule.onNodeWithTag(ProfileTags.SETTINGS).performClick()
            waitFor(SettingsTags.SCREEN)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertExists()
        }
    }

    @Test
    fun given_notificationTapped_when_appOpens_then_whatsNewShowsAndOpensTheAlbum() {
        val album = FixtureCatalog.Albums.first()
        runBlocking {
            library.follow(FixtureCatalog.Artists.first())
            val result = checker.check()
            assertThat(result.checked).isEqualTo(1)
            assertThat(result.failed).isEqualTo(0)
            database.notificationDao().insert(
                NotificationEntity(
                    type = UpdateKind.Album.name,
                    title = album.title,
                    body = album.artist.name,
                    artKey = null,
                    targetRoute = UpdateTarget(UpdateTargetKind.Album, album.key).encoded,
                    createdAt = clock.millis(),
                    read = false,
                ),
            )
        }
        ActivityScenario.launch<MainActivity>(LaunchRequests.whatsNewIntent(context)).use {
            waitFor(WhatsNewTags.CARD)
            composeRule.onNodeWithTag(LumenRootTags.NAV_BAR).assertExists()

            composeRule.onAllNodesWithTag(WhatsNewTags.CARD).onFirst().performClick()

            composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTags.TITLE) and hasText(album.title), TIMEOUT_MS)
            composeRule.waitUntil(TIMEOUT_MS) { runBlocking { database.notificationDao().observeUnreadCount().first() == 0 } }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
