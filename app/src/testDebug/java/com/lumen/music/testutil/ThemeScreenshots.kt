package com.lumen.music.testutil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.lumen.music.core.designsystem.theme.THEME_FADE_MILLIS
import com.lumen.music.core.designsystem.theme.ThemeMode

object ScreenshotTheme {
    var mode by mutableStateOf(ThemeMode.Dark)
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
}

private fun ComposeTestRule.switchTo(mode: ThemeMode) {
    runOnUiThread {
        ScreenshotTheme.mode = mode
        Snapshot.sendApplyNotifications()
    }
    mainClock.advanceTimeBy(THEME_FADE_MILLIS + SPARE_MILLIS)
}

private const val SPARE_MILLIS = 100L
private const val LIGHT_SCALE = 0.5
