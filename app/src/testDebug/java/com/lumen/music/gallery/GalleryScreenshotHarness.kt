package com.lumen.music.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.designsystem.theme.isBlurSupported
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.core.ui.overlay.OverlayHost

@Composable
fun GalleryScreenshotFrame(
    themeMode: ThemeMode,
    controller: OverlayController = OverlayController(),
    blurEnabled: Boolean = isBlurSupported(),
    content: @Composable () -> Unit,
) {
    LumenTheme(themeMode = themeMode, blurEnabled = blurEnabled) {
        OverlayHost(controller = controller) {
            LumenBackdrop()
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 48.dp)) { content() }
            }
        }
    }
}

fun screenshotPath(
    folder: String,
    name: String,
): String = "src/test/screenshots/gallery/$folder/$name.png"
