package com.lumen.music.core.designsystem.glass

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.core.ui.overlay.OverlayHost
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class GlassSheetTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val controller = OverlayController()

    private fun showSheet() {
        composeRule.setContent {
            LumenTheme {
                OverlayHost(controller = controller) { Text("Screen") }
            }
        }
        composeRule.runOnIdle { controller.showSheet { Text("Sheet body") } }
        composeRule.onNodeWithText("Sheet body").assertIsDisplayed()
    }

    @Test
    fun given_openSheet_when_backPressed_then_dismissed() {
        showSheet()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sheet body").assertDoesNotExist()
        assertThat(controller.hasOverlay).isFalse()
    }

    @Test
    fun given_openSheet_when_swipedDown_then_dismissed() {
        showSheet()

        composeRule.onNodeWithTag(SHEET_TAG).performTouchInput { swipeDown(startY = top + 10f, endY = bottom + height) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sheet body").assertDoesNotExist()
        assertThat(controller.hasOverlay).isFalse()
    }

    @Test
    fun given_openSheet_when_scrimTapped_then_dismissed() {
        showSheet()

        composeRule.onNodeWithTag(SCRIM_TAG).performClick()
        composeRule.waitForIdle()

        assertThat(controller.hasOverlay).isFalse()
    }

    @Test
    fun given_openSheet_when_controllerDismisses_then_removed() {
        showSheet()

        composeRule.runOnIdle { controller.dismiss() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sheet body").assertDoesNotExist()
    }

    @Test
    fun given_dialog_when_backPressed_then_dismissed() {
        composeRule.setContent {
            LumenTheme {
                OverlayHost(controller = controller) { Text("Screen") }
            }
        }
        composeRule.runOnIdle { controller.showDialog { Text("Dialog body") } }
        composeRule.onNodeWithText("Dialog body").assertIsDisplayed()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Dialog body").assertDoesNotExist()
    }
}
