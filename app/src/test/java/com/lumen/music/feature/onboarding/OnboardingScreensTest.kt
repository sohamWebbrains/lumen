package com.lumen.music.feature.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.data.repository.GenreCatalog
import com.lumen.music.domain.model.Artist
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testArtist
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class OnboardingScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val artists =
        listOf(
            testArtist(SourceId.AUDIUS, "iona", "Iona Veyl"),
            testArtist(SourceId.JAMENDO, "maro", "Maro Venn"),
            testArtist(SourceId.AUDIUS, "senn", "Senn Tavi"),
        )

    @Test
    fun given_noGenre_when_shown_then_continueDisabledAndHintShown() {
        var continued = 0
        composeRule.setContent {
            LumenTheme {
                OnboardingGenresContent(
                    state = OnboardingGenresUiState(GenreCatalog.Genres),
                    onToggle = {},
                    onContinue = { continued++ },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("What do you love to hear?").assertExists()
        composeRule.onNodeWithText("Pick at least one genre").assertExists()
        composeRule.onNodeWithTag(OnboardingTags.CONTINUE).assertIsNotEnabled()
        assertThat(continued).isEqualTo(0)
    }

    @Test
    fun given_genreTapped_when_selected_then_captionCountsAndContinueWorks() {
        var continued = 0
        composeRule.setContent {
            var selected by remember { mutableStateOf(emptySet<String>()) }
            LumenTheme {
                OnboardingGenresContent(
                    state = OnboardingGenresUiState(GenreCatalog.Genres, selected),
                    onToggle = { id -> selected = if (id in selected) selected - id else selected + id },
                    onContinue = { continued++ },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Jazz").performClick()
        composeRule.onNodeWithText("Lo-fi").performClick()

        composeRule.onNodeWithText("2 genres selected").assertExists()
        composeRule.onNodeWithText("Jazz").assertIsOn()
        composeRule.onNodeWithTag(OnboardingTags.CONTINUE).assertIsEnabled().performClick()
        assertThat(continued).isEqualTo(1)
    }

    @Test
    fun given_loading_when_artistsShown_then_shimmerPlaceholders() {
        composeRule.setContent {
            LumenTheme {
                OnboardingArtistsContent(OnboardingArtistsUiState(loading = true), {}, {}, {}, {}, {})
            }
        }

        assertThat(composeRule.onAllNodesWithTag(OnboardingTags.LOADING).fetchSemanticsNodes()).isNotEmpty()
        composeRule.onNodeWithText("Skip").assertExists()
    }

    @Test
    fun given_error_when_retryTapped_then_retryCalled() {
        var retries = 0
        composeRule.setContent {
            LumenTheme {
                OnboardingArtistsContent(
                    OnboardingArtistsUiState(loading = false, error = ArtistsError.Failed),
                    {},
                    {},
                    { retries++ },
                    {},
                    {},
                )
            }
        }

        composeRule.onNodeWithText("Couldn't load artists").assertExists()
        composeRule.onNodeWithTag(OnboardingTags.RETRY).performClick()
        assertThat(retries).isEqualTo(1)
    }

    @Test
    fun given_artists_when_selectingAndDone_then_countAndLabelUpdate() {
        var done = 0
        var query = ""
        composeRule.setContent {
            var selected by remember { mutableStateOf(emptyMap<String, Artist>()) }
            LumenTheme {
                OnboardingArtistsContent(
                    state = OnboardingArtistsUiState(artists = artists, loading = false, selected = selected),
                    onQueryChange = { query = it },
                    onToggle = { artist ->
                        selected = if (artist.key in selected) selected - artist.key else selected + (artist.key to artist)
                    },
                    onRetry = {},
                    onDone = { done++ },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Skip").assertExists()
        composeRule.onNodeWithText("Iona Veyl").performClick()
        composeRule.onNodeWithText("Senn Tavi").performClick()
        composeRule.onNodeWithText("2 artists selected").assertExists()
        composeRule.onNodeWithText("Iona Veyl").assertIsOn()
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(OnboardingTags.ARTIST_SEARCH))).performTextInput("ma")
        composeRule.onNodeWithTag(OnboardingTags.DONE).performClick()

        composeRule.onNodeWithText("Done").assertExists()
        assertThat(query).isEqualTo("ma")
        assertThat(done).isEqualTo(1)
    }
}
