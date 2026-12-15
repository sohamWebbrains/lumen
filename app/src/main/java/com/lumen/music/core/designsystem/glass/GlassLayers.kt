package com.lumen.music.core.designsystem.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

object GlassLayers {
    const val MAX_BLURRED = 3
    const val CONTENT = 0
    const val CHROME = 1
    const val OVERLAY = 2

    fun isBlurred(layersBelow: Int): Boolean = layersBelow < MAX_BLURRED
}

val LocalGlassLayersBelow = compositionLocalOf { GlassLayers.CONTENT }

@Composable
fun GlassLayer(
    layersBelow: Int,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalGlassLayersBelow provides layersBelow, content = content)
}
