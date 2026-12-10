package com.lumen.music.gallery

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-420dpi")
class GalleryScreenshotTest(
    private val sectionId: String,
    private val themeMode: ThemeMode,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_gallerySection_when_rendered_then_matchesScreenshot() {
        val section = GallerySections.first { it.id == sectionId }
        composeRule.setContent {
            GalleryScreenshotFrame(themeMode) {
                GallerySectionFrame(section, GalleryControls(themeIndex = themeMode.ordinal))
            }
        }

        composeRule.onRoot().captureRoboImage(screenshotPath(themeMode.name.lowercase(), sectionId))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun sections(): List<Array<Any>> =
            GallerySections.flatMap { section ->
                listOf(ThemeMode.Dark, ThemeMode.Light).map { mode -> arrayOf<Any>(section.id, mode) }
            }
    }
}
