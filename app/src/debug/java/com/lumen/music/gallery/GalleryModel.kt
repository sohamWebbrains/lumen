package com.lumen.music.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.lumen.music.core.designsystem.backdrop.ArtworkPalette

@Immutable
data class GalleryControls(
    val themeIndex: Int = 0,
    val onThemeIndexChange: (Int) -> Unit = {},
    val reduceMotion: Boolean = false,
    val onReduceMotionChange: (Boolean) -> Unit = {},
    val dynamicColor: Boolean = true,
    val onDynamicColorChange: (Boolean) -> Unit = {},
    val intensity: Float = 0.6f,
    val onIntensityChange: (Float) -> Unit = {},
    val fixtureMode: Boolean = false,
    val fixtureModeAvailable: Boolean = true,
    val onFixtureModeChange: (Boolean) -> Unit = {},
    val paletteIndex: Int = 0,
    val onPaletteIndexChange: (Int) -> Unit = {},
)

@Immutable
class GallerySection(
    val id: String,
    val title: String,
    val content: @Composable (GalleryControls) -> Unit,
)

val GalleryPalettes =
    listOf(
        ArtworkPalette.Violet,
        ArtworkPalette(Color(0xFFFF8A3D), Color(0xFF7A2E12), Color(0xFFB0408F), Color(0xFFFFC27A)),
        ArtworkPalette(Color(0xFF2EC4B6), Color(0xFF0B4F6C), Color(0xFF3A6EA5), Color(0xFF9BF6FF)),
        ArtworkPalette(Color(0xFFE0446A), Color(0xFF5B1236), Color(0xFF8E4FB5), Color(0xFFFFB3C6)),
    )

val GalleryPaletteNames = listOf("Violet", "Apricot", "Tidal", "Cinder")

val GallerySections: List<GallerySection> = ComponentSections + MotionSections
