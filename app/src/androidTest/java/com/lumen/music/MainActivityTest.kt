package com.lumen.music

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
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
    fun given_launch_when_mainActivityStarts_then_rootIsDisplayed() {
        composeRule.onNodeWithTag(LumenRootTags.ROOT).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.TITLE).assertIsDisplayed()
    }

    @Test
    fun given_installedApp_when_readingBuildConfigAtRuntime_then_secretsArePresent() {
        assertThat(BuildConfig.JAMENDO_CLIENT_ID).isNotEmpty()
        assertThat(BuildConfig.AUDIUS_APP_NAME).isEqualTo("Lumen")
    }
}
