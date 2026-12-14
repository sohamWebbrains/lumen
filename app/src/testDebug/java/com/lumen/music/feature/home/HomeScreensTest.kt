package com.lumen.music.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.domain.model.Mix
import com.lumen.music.feature.mix.MadeForYouContent
import com.lumen.music.feature.mix.MadeForYouTags
import com.lumen.music.feature.mix.MadeForYouUiState
import com.lumen.music.navigation.ContentTarget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class HomeScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_shortcut_when_tapped_then_opensItsTarget() {
        var opened: ContentTarget? = null
        composeRule.setContent { LumenTheme { HomeContent(HomeFixtures.Ready, HomeActions(onOpen = { opened = it })) } }

        composeRule.onNodeWithText("Afterglow Index").performClick()

        assertThat(opened).isEqualTo(HomeFixtures.Shortcuts.first().target)
    }

    @Test
    fun given_trendingCard_when_tapped_then_playsThatIndex() {
        var played = -1
        composeRule.setContent { LumenTheme { HomeContent(HomeFixtures.Ready, HomeActions(onPlayTrending = { played = it })) } }

        composeRule.onAllNodesWithTag(HomeTags.TRENDING_CARD)[1].performClick()

        assertThat(played).isEqualTo(1)
    }

    @Test
    fun given_mixesFilter_when_selected_then_onlyMadeForYouShows() {
        composeRule.setContent {
            var state by remember { mutableStateOf(HomeFixtures.Ready) }
            LumenTheme { HomeContent(state, HomeActions(onFilter = { state = state.copy(filter = it) })) }
        }

        composeRule.onNodeWithTag(HomeTags.FILTER + HomeFilter.Mixes.name).performClick()

        composeRule.onNodeWithTag(HomeTags.FILTER + HomeFilter.Mixes.name).assertIsOn()
        composeRule.onNodeWithText("Made for you").assertExists()
        composeRule.onNodeWithText("Trending now").assertDoesNotExist()
        composeRule.onAllNodesWithTag(HomeTags.SHORTCUT).fetchSemanticsNodes().let { assertThat(it).isEmpty() }
    }

    @Test
    fun given_madeForYouMore_when_tapped_then_navigates() {
        var opened = false
        composeRule.setContent { LumenTheme { HomeContent(HomeFixtures.Ready, HomeActions(onMadeForYou = { opened = true })) } }

        composeRule.onAllNodesWithTag(HomeTags.MIX_CARD).onFirst().assertExists()
        composeRule.onNodeWithText("Made for you").assertExists()
        composeRule.onAllNodesWithContentDescription("See all")[0].performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun given_failedSection_when_retryTapped_then_retriesThatSection() {
        var retried: HomeSection? = null
        val state = HomeFixtures.Ready.copy(trending = SectionState.Failed)
        composeRule.setContent { LumenTheme { HomeContent(state, HomeActions(onRetry = { retried = it })) } }

        composeRule.onNodeWithTag(HomeTags.SECTION_RETRY).performClick()

        assertThat(retried).isEqualTo(HomeSection.Trending)
    }

    @Test
    fun given_offline_when_shown_then_cachedSectionsStayAndFailedSectionsHide() {
        val state = HomeFixtures.Ready.copy(offline = true, trending = SectionState.Failed, fresh = SectionState.Ready(emptyList()))
        composeRule.setContent { LumenTheme { HomeContent(state, HomeActions()) } }

        composeRule.onNodeWithText("Made for you").assertExists()
        composeRule.onNodeWithTag(HomeTags.SECTION_RETRY).assertDoesNotExist()
        composeRule.onNodeWithText("Fresh releases").assertDoesNotExist()
    }

    @Test
    fun given_nothingUnread_when_shown_then_bellStillOpensWhatsNew() {
        var opened = false
        composeRule.setContent { LumenTheme { HomeContent(HomeFixtures.Ready, HomeActions(onWhatsNew = { opened = true })) } }

        composeRule.onNodeWithTag(HomeTags.BELL).performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun given_unreadUpdates_when_shown_then_bellOpensWhatsNew() {
        var opened = false
        composeRule.setContent {
            LumenTheme {
                HomeContent(
                    HomeFixtures.Ready.copy(hasUnread = true),
                    HomeActions(onWhatsNew = {
                        opened =
                            true
                    }),
                )
            }
        }

        composeRule.onNodeWithTag(HomeTags.BELL).performClick()

        assertThat(opened).isTrue()
    }

    @Test
    fun given_mixList_when_cardTappedPlayedOrLongPressed_then_callbacksFire() {
        var opened: Mix? = null
        val played = mutableListOf<Mix>()
        composeRule.setContent {
            LumenTheme {
                MadeForYouContent(MadeForYouUiState(SectionState.Ready(HomeFixtures.Mixes)), { opened = it }, { played += it }, {}, {})
            }
        }

        composeRule.onAllNodesWithTag(MadeForYouTags.CARD)[1].performClick()
        composeRule.onAllNodesWithTag(MadeForYouTags.PLAY)[0].performClick()
        composeRule.onAllNodesWithTag(MadeForYouTags.CARD)[2].performTouchInput { longClick() }

        assertThat(opened).isEqualTo(HomeFixtures.Mixes[1])
        assertThat(played).containsExactly(HomeFixtures.Mixes[0], HomeFixtures.Mixes[2]).inOrder()
    }
}
