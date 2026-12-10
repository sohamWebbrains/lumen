package com.lumen.music.gallery

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.designsystem.theme.isBlurSupported
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w411dp-h914dp-420dpi")
class GalleryFallbackScreenshotTest(
    private val sectionId: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_sdk30_when_sectionRendered_then_usesTintFallback() {
        assertThat(isBlurSupported()).isFalse()
        val section = GallerySections.first { it.id == sectionId }
        composeRule.setContent {
            GalleryScreenshotFrame(ThemeMode.Dark) { GallerySectionFrame(section, GalleryControls()) }
        }

        composeRule.onRoot().captureRoboImage(screenshotPath("sdk30", sectionId))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun sections(): List<Array<Any>> =
            listOf("surface", "card", "row", "chip", "segmented", "nav_bar", "top_bar", "play_bubble", "empty_state")
                .map { arrayOf<Any>(it) }
    }
}
