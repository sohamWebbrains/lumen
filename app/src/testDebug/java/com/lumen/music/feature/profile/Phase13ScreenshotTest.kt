package com.lumen.music.feature.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.data.source.fixture.FixtureCatalog
import com.lumen.music.domain.model.ArtistPlayStat
import com.lumen.music.domain.model.GenreShare
import com.lumen.music.domain.model.ListeningSummary
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.TrackPlayStat
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.domain.releases.UpdateSections
import com.lumen.music.feature.home.HomeFixtures
import com.lumen.music.feature.player.CardShareSheet
import com.lumen.music.feature.player.ShareTarget
import com.lumen.music.feature.shell.LumenShell
import com.lumen.music.feature.shell.PlayerActions
import com.lumen.music.feature.whatsnew.WhatsNewActions
import com.lumen.music.feature.whatsnew.WhatsNewContent
import com.lumen.music.feature.whatsnew.WhatsNewTags
import com.lumen.music.feature.whatsnew.WhatsNewUiState
import com.lumen.music.feature.year.YearArtist
import com.lumen.music.feature.year.YearCard
import com.lumen.music.feature.year.YearInMusicContent
import com.lumen.music.feature.year.YearPage
import com.lumen.music.feature.year.YearTags
import com.lumen.music.feature.year.YearUiState
import com.lumen.music.navigation.ChromeMode
import com.lumen.music.navigation.TopLevelDestination
import com.lumen.music.playback.PlayerUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class Phase13ScreenshotTest {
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
    private val artists =
        listOf("Iona Veyl" to 4_210L, "Maro Venn" to 2_930L, "Senn Tavi" to 1_875L, "Moth Vale" to 1_240L, "Mica Oru" to 960L)
            .map { (name, minutes) -> ArtistPlayStat("fixture:$name", name, 12, minutes * 60_000) }
    private val summary =
        ListeningSummary(
            listenedMs = 18_240 * 60_000L,
            plays = 5_120,
            topGenre = GenreShare("Lo-fi", 7_660 * 60_000L),
            topArtists = artists,
            longestStreakDays = 41,
            listenedMsByHour = List(24) { if (it == 21) 9L else 1L },
        )
    private val year =
        YearUiState(
            year = 2026,
            loaded = true,
            summary = summary,
            artists = artists.map { YearArtist(it, null) },
            tracks = FixtureCatalog.Trending.take(5).map { TrackPlayStat(it, 40, 9_000_000) },
        )
    private val profile =
        ProfileUiState(
            loaded = true,
            name = "Orris Fern",
            followingCount = 48,
            playlists =
                listOf("Afterglow Index" to 36, "Dune Register" to 28).map { (title, count) ->
                    LocalPlaylistSummary(title, title, null, null, artworkOf(title), count, false, 0)
                },
            stats = ProfileStats(summary = summary),
            recentArtists = HomeFixtures.RecentArtists.take(4),
        )

    private fun artworkOf(title: String) =
        FixtureCatalog.Playlists.firstOrNull { it.title == title }?.artwork ?: FixtureCatalog.Playlists.first().artwork

    private fun update(
        id: Long,
        kind: UpdateKind,
        title: String,
        person: String,
        at: String,
        read: Boolean,
        count: Int = 0,
    ) = MusicUpdate(
        id = id,
        kind = kind,
        title = title,
        person = person,
        artworkUrl = null,
        target = UpdateTarget(UpdateTargetKind.Album, "fixture:$title"),
        trackCount = count,
        createdAt = Instant.parse(at).toEpochMilli(),
        read = read,
    )

    private val news =
        WhatsNewUiState(
            loaded = true,
            sections =
                UpdateSections.of(
                    listOf(
                        update(4, UpdateKind.Album, "The Amber Fold", "Iona Veyl", "2026-12-17T16:00:00Z", false),
                        update(3, UpdateKind.Playlist, "Afterglow Index", "Orris Fern", "2026-12-17T13:00:00Z", false, 3),
                        update(2, UpdateKind.Single, "Petal Frequency", "Mica Oru", "2026-12-16T13:00:00Z", true),
                        update(1, UpdateKind.Playlist, "Dune Register", "", "2026-12-14T13:00:00Z", true, 12),
                    ),
                    Instant.parse("2026-12-17T18:30:00Z"),
                    ZoneOffset.UTC,
                ),
        )

    @Composable
    private fun Shell(
        tab: TopLevelDestination? = TopLevelDestination.Profile,
        chrome: ChromeMode = ChromeMode.Full,
        theme: ThemeMode = ThemeMode.Dark,
        reduceMotion: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        LumenTheme(themeMode = theme, reduceMotion = reduceMotion) {
            LumenShell(
                chromeMode = chrome,
                player = playing,
                actions = PlayerActions(),
                selectedTab = tab,
                onTabSelected = {},
                playerExpanded = false,
                onPlayerExpandedChange = {},
                showSplash = false,
                onSplashBloomFinished = {},
                overlayController = overlays,
            ) { Box(Modifier.fillMaxSize()) { content() } }
        }
    }

    private fun showYear(
        state: YearUiState = year,
        page: YearPage = YearPage.Minutes,
        theme: ThemeMode = ThemeMode.Dark,
        reduceMotion: Boolean = true,
        onClose: () -> Unit = {},
        onShare: () -> Unit = {},
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Shell(tab = null, chrome = ChromeMode.None, theme = theme, reduceMotion = reduceMotion) {
                YearInMusicContent(state, onClose, onShare, initialPage = page)
            }
        }
        advance(FRAMES_MS)
    }

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis)

    private fun capture(
        name: String,
        settle: Long = SETTLE_MS,
    ) {
        advance(settle)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    }

    private fun pageVisible(page: YearPage) = composeRule.onNodeWithTag(YearTags.page(page)).assertIsDisplayed()

    private fun tapStory(fraction: Float) {
        composeRule.onNodeWithTag(YearTags.SCREEN).performTouchInput {
            down(Offset(width * fraction, height / 2f))
            up()
        }
        advance(PAGE_SETTLE_MS)
    }

    @Test
    fun given_profile_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { ProfileContent(profile, ProfileActions()) } }
        capture("22-profile")
    }

    @Test
    fun given_profileInLightTheme_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell(theme = ThemeMode.Light) { ProfileContent(profile.copy(reviewYear = 2026), ProfileActions()) } }
        capture("22-profile-light")
    }

    @Test
    fun given_december_when_profileOpened_then_yearBannerShows() {
        var opened: Int? = null
        composeRule.setContent {
            Shell { ProfileContent(profile.copy(reviewYear = 2026), ProfileActions(onYearInMusic = { opened = it })) }
        }
        capture("22-profile-banner")

        composeRule.onNodeWithTag(ProfileTags.YEAR_BANNER).performClick()

        assertThat(opened).isEqualTo(2026)
    }

    @Test
    fun given_newListener_when_profileOpened_then_emptySectionsAreHidden() {
        composeRule.setContent { Shell { ProfileContent(ProfileUiState(loaded = true), ProfileActions()) } }
        capture("22-profile-empty")

        composeRule.onNodeWithText("Public playlists").assertDoesNotExist()
        composeRule.onNodeWithText("Recently played artists").assertDoesNotExist()
        composeRule.onNodeWithTag(ProfileTags.YEAR_BANNER).assertDoesNotExist()
    }

    @Test
    fun given_profile_when_controlsTapped_then_callbacksFire() {
        val calls = mutableListOf<String>()
        val actions =
            ProfileActions(
                onSettings = { calls += "settings" },
                onEdit = { calls += "edit" },
                onPeriod = { calls += "period" },
                onOpen = { calls += it.toString() },
            )
        composeRule.setContent { Shell { ProfileContent(profile, actions) } }

        composeRule.onNodeWithTag(ProfileTags.SETTINGS).performClick()
        composeRule.onNodeWithTag(ProfileTags.EDIT).performClick()
        composeRule.onNodeWithTag(ProfileTags.PERIOD).performClick()
        composeRule.onAllNodesWithTag(ProfileTags.PLAYLIST).onFirst().performClick()

        assertThat(calls.take(3)).containsExactly("settings", "edit", "period").inOrder()
        assertThat(calls.last()).contains("local:Afterglow Index")
    }

    @Test
    fun given_editProfile_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell { ProfileContent(profile, ProfileActions()) } }
        composeRule.runOnIdle {
            overlays.showSheet { EditProfileContent(ProfileDraft("Orris Fern", "file:///missing", null), EditProfileActions()) }
        }
        capture("22-edit-profile")
    }

    @Test
    fun given_eachStoryPage_when_shown_then_matchesScreenshots() {
        showYear()
        capture("24-year-in-music", settle = STILL_MS)
        listOf("24-year-genre", "24-year-artists", "24-year-songs", "24-year-summary").forEach { name ->
            tapStory(NEXT)
            capture(name, settle = STILL_MS)
        }
    }

    @Test
    fun given_lightTheme_when_yearOpened_then_matchesScreenshot() {
        showYear(theme = ThemeMode.Light)
        capture("24-year-in-music-light", settle = STILL_MS)
    }

    @Test
    fun given_yearCardShared_when_sheetOpens_then_matchesScreenshot() {
        showYear()
        overlays.showSheet {
            CardShareSheet("Share your year", ShareTarget.entries - ShareTarget.CopyLink, { _, _ -> }) { YearCard(year, it) }
        }
        capture("24-year-share")
        val before = composeRule.onAllNodesWithTag(YearTags.page(YearPage.Minutes)).fetchSemanticsNodes().size

        advance(StoryPages.TWO)

        composeRule.onAllNodesWithTag(YearTags.page(YearPage.Minutes)).assertCountEquals(before)
    }

    @Test
    fun given_story_when_timePasses_then_pagesAdvanceOnTheirOwnAndStopAtTheSummary() {
        showYear(reduceMotion = false)
        pageVisible(YearPage.Minutes)

        advance(StoryPages.ONE)
        pageVisible(YearPage.Genre)
        advance(StoryPages.ONE)
        pageVisible(YearPage.Artists)
        advance(StoryPages.TWO * 3)

        pageVisible(YearPage.Summary)
    }

    @Test
    fun given_story_when_sidesTapped_then_movesBackAndForward() {
        showYear()

        tapStory(NEXT)
        pageVisible(YearPage.Genre)
        tapStory(NEXT)
        pageVisible(YearPage.Artists)
        tapStory(BACK)
        pageVisible(YearPage.Genre)
    }

    @Test
    fun given_story_when_held_then_pausesUntilReleasedWithoutSkipping() {
        showYear()
        val story = composeRule.onNodeWithTag(YearTags.SCREEN)
        story.performTouchInput { down(Offset(width * NEXT, height / 2f)) }

        advance(StoryPages.TWO)
        pageVisible(YearPage.Minutes)

        story.performTouchInput { up() }
        advance(PAGE_SETTLE_MS)
        pageVisible(YearPage.Minutes)
        advance(StoryPages.ONE)
        pageVisible(YearPage.Genre)
    }

    @Test
    fun given_story_when_shareAndCloseTapped_then_callbacksFireWithoutTurningThePage() {
        val calls = mutableListOf<String>()
        showYear(onClose = { calls += "close" }, onShare = { calls += "share" })

        composeRule.onNodeWithTag(YearTags.SHARE).performClick()
        composeRule.onNodeWithTag(YearTags.CLOSE).performClick()
        advance(PAGE_SETTLE_MS)

        assertThat(calls).containsExactly("share", "close").inOrder()
        pageVisible(YearPage.Minutes)
    }

    @Test
    fun given_countUpRunning_when_readAloud_then_finalNumberIsSpoken() {
        showYear(reduceMotion = false)

        composeRule.onNode(hasContentDescription("You listened for 18,240 minutes")).assertExists()
    }

    @Test
    fun given_yearWithoutListening_when_opened_then_emptyStateShows() {
        showYear(state = YearUiState(2026, loaded = true))

        composeRule.onNodeWithTag(YearTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithTag(YearTags.SHARE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-320dpi", fontScale = 1.3f)
    fun given_smallPhoneWithLargeText_when_yearOpened_then_matchesScreenshot() {
        showYear()
        capture("24-year-small-phone", settle = STILL_MS)
    }

    @Test
    fun given_updates_when_opened_then_matchesScreenshot() {
        composeRule.setContent { Shell(tab = TopLevelDestination.Home) { WhatsNewContent(news, WhatsNewActions()) } }
        capture("30-whats-new")
    }

    @Test
    fun given_updatesInLightTheme_when_opened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(tab = TopLevelDestination.Home, theme = ThemeMode.Light) { WhatsNewContent(news, WhatsNewActions()) }
        }
        capture("30-whats-new-light")
    }

    @Test
    fun given_noUpdates_when_opened_then_matchesScreenshot() {
        composeRule.setContent {
            Shell(tab = TopLevelDestination.Home) { WhatsNewContent(WhatsNewUiState(loaded = true), WhatsNewActions()) }
        }
        capture("30-whats-new-empty")

        composeRule.onNodeWithTag(WhatsNewTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithTag(WhatsNewTags.MARK_ALL).assertDoesNotExist()
    }

    @Test
    fun given_updates_when_cardAndMarkAllTapped_then_callbacksFire() {
        var opened: MusicUpdate? = null
        var marked = false
        composeRule.setContent {
            Shell(tab = TopLevelDestination.Home) {
                WhatsNewContent(news, WhatsNewActions(onOpen = { opened = it }, onMarkAll = { marked = true }))
            }
        }

        composeRule.onAllNodesWithTag(WhatsNewTags.UNREAD, useUnmergedTree = true).assertCountEquals(2)
        composeRule.onAllNodesWithTag(WhatsNewTags.CARD).onFirst().performClick()
        composeRule.onNodeWithTag(WhatsNewTags.MARK_ALL).performClick()

        assertThat(opened?.title).isEqualTo("The Amber Fold")
        assertThat(marked).isTrue()
    }

    @Test
    fun given_yearCard_when_renderedAlone_then_matchesScreenshot() {
        composeRule.setContent {
            LumenTheme { Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { YearCard(year) } }
        }
        composeRule.onNodeWithTag(YearTags.CARD).captureRoboImage("src/test/screenshots/screens/24-year-card.png")
    }

    private object StoryPages {
        const val ONE = 6_100L
        const val TWO = 12_200L
    }

    private companion object {
        const val SETTLE_MS = 2_000L
        const val STILL_MS = 100L
        const val FRAMES_MS = 100L
        const val PAGE_SETTLE_MS = 900L
        const val NEXT = 0.8f
        const val BACK = 0.1f
    }
}
