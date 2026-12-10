package com.lumen.music.feature.shell

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class LumenRootTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_app_when_rootShown_then_fillsScreenAndShowsTitle() {
        composeRule.setContent { LumenRoot() }

        composeRule.onNodeWithTag(LumenRootTags.ROOT).assertIsDisplayed()
        composeRule.onNodeWithTag(LumenRootTags.TITLE).assertContentDescriptionEquals("Lumen")
    }

    @Test
    fun given_app_when_rootShown_then_matchesScreenshot() {
        composeRule.setContent { LumenRoot() }

        composeRule.onRoot().captureRoboImage()
    }
}
