package com.lumen.music.testutil

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertWithMessage
import com.lumen.music.core.designsystem.component.LocalArtPrerendering
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.THEME_FADE_MILLIS
import com.lumen.music.core.designsystem.theme.ThemeMode

object ScreenshotTheme {
    var mode by mutableStateOf(ThemeMode.Dark)
    var fontScale by mutableStateOf<Float?>(null)
}

@Composable
fun ScreenshotLumenTheme(
    themeMode: ThemeMode,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, ScreenshotTheme.fontScale ?: density.fontScale),
        LocalArtPrerendering provides false,
    ) {
        LumenTheme(themeMode = themeMode, reduceMotion = reduceMotion, content = content)
    }
}

fun ComposeTestRule.captureThemes(name: String) {
    onRoot().captureRoboImage("src/test/screenshots/screens/$name.png")
    switchTo(ThemeMode.Light)
    try {
        onRoot().captureRoboImage(
            "src/test/screenshots/screens/light/$name.png",
            roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = LIGHT_SCALE)),
        )
    } finally {
        switchTo(ThemeMode.Dark)
    }
    val controls = AccessibilityAudit.controls(this)
    scaleText(LARGE_TEXT)
    try {
        val clipped = AccessibilityAudit.clippedText(this)
        assertWithMessage("accessibility of $name").that((controls + clipped).distinct()).isEmpty()
        onRoot().captureRoboImage(
            "src/test/screenshots/screens/large-text/$name.png",
            roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = LIGHT_SCALE)),
        )
    } finally {
        scaleText(null)
    }
}

private fun ComposeTestRule.scaleText(scale: Float?) {
    runOnUiThread {
        ScreenshotTheme.fontScale = scale
        Snapshot.sendApplyNotifications()
    }
    mainClock.advanceTimeBy(THEME_FADE_MILLIS + SPARE_MILLIS)
}

private fun ComposeTestRule.switchTo(mode: ThemeMode) {
    runOnUiThread {
        ScreenshotTheme.mode = mode
        Snapshot.sendApplyNotifications()
    }
    mainClock.advanceTimeBy(THEME_FADE_MILLIS + SPARE_MILLIS)
}

private const val SPARE_MILLIS = 100L
private const val LARGE_TEXT = 2f
private const val LIGHT_SCALE = 0.5
