package com.lumen.music.gallery

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.OverlayController
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class GalleryOverlayScreenshotTest(
    private val themeMode: ThemeMode,
) {
    @get:Rule
    val composeRule = createComposeRule()

    private val controller = OverlayController()

    private fun setBackground() {
        composeRule.setContent {
            GalleryScreenshotFrame(themeMode, controller) {
                ComponentSections.take(BACKGROUND_SECTIONS).forEach { GallerySectionFrame(it, GalleryControls()) }
            }
        }
    }

    @Test
    fun given_sheet_when_open_then_matchesScreenshot() {
        setBackground()
        composeRule.runOnIdle { controller.showSheet { SheetDemoContent(onAction = {}) } }
        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage(screenshotPath(themeMode.name.lowercase(), "overlay_sheet"))
    }

    @Test
    fun given_dialog_when_open_then_matchesScreenshot() {
        setBackground()
        composeRule.runOnIdle { controller.showDialog { DialogDemoContent(onDone = {}) } }
        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage(screenshotPath(themeMode.name.lowercase(), "overlay_dialog"))
    }

    @Test
    fun given_toast_when_shown_then_matchesScreenshot() {
        setBackground()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle { controller.showToast("Added to queue") }
        composeRule.mainClock.advanceTimeBy(TOAST_SETTLE_MILLIS)

        composeRule.onRoot().captureRoboImage(screenshotPath(themeMode.name.lowercase(), "overlay_toast"))
    }

    companion object {
        private const val BACKGROUND_SECTIONS = 4
        private const val TOAST_SETTLE_MILLIS = 800L

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun modes(): List<Array<Any>> = listOf(arrayOf<Any>(ThemeMode.Dark), arrayOf<Any>(ThemeMode.Light))
    }
}
