package com.lumen.music

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.feature.onboarding.OnboardingTags
import com.lumen.music.feature.shell.LumenRootTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun given_launch_when_mainActivityStarts_then_splashLeadsToFirstScreen() {
        composeRule.onNodeWithTag(LumenRootTags.ROOT).assertIsDisplayed()
        composeRule.waitUntil(STARTUP_TIMEOUT_MS) {
            composeRule.onAllNodes(hasTestTag(OnboardingTags.GENRES) or hasTestTag(LumenRootTags.HOME)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(STARTUP_TIMEOUT_MS) {
            composeRule.onAllNodes(hasTestTag(LumenRootTags.SPLASH)).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun given_installedApp_when_readingBuildConfigAtRuntime_then_secretsArePresent() {
        assertThat(BuildConfig.JAMENDO_CLIENT_ID).isNotEmpty()
        assertThat(BuildConfig.AUDIUS_APP_NAME).isEqualTo("Lumen")
    }

    private companion object {
        const val STARTUP_TIMEOUT_MS = 10_000L
    }
}
