package com.lumen.music.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.glass.SegmentedPills
import com.lumen.music.core.designsystem.theme.GlassStyle
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.core.ui.overlay.OverlayHost

@Composable
fun GalleryApp(
    fixtureMode: Boolean,
    fixtureModeAvailable: Boolean,
    onFixtureModeChange: (Boolean) -> Unit,
) {
    var themeIndex by rememberSaveable { mutableIntStateOf(0) }
    var reduceMotion by rememberSaveable { mutableStateOf(false) }
    var dynamicColor by rememberSaveable { mutableStateOf(true) }
    var intensity by rememberSaveable { mutableFloatStateOf(GlassStyle.DEFAULT_INTENSITY) }
    var paletteIndex by rememberSaveable { mutableIntStateOf(0) }
    val controls =
        GalleryControls(
            themeIndex = themeIndex,
            onThemeIndexChange = { themeIndex = it },
            reduceMotion = reduceMotion,
            onReduceMotionChange = { reduceMotion = it },
            dynamicColor = dynamicColor,
            onDynamicColorChange = { dynamicColor = it },
            intensity = intensity,
            onIntensityChange = { intensity = it },
            fixtureMode = fixtureMode,
            fixtureModeAvailable = fixtureModeAvailable,
            onFixtureModeChange = onFixtureModeChange,
            paletteIndex = paletteIndex,
            onPaletteIndexChange = { paletteIndex = it },
        )
    LumenTheme(
        themeMode = ThemeMode.entries[themeIndex],
        glassIntensity = intensity,
        dynamicColor = dynamicColor,
        reduceMotion = reduceMotion,
        artworkPalette = GalleryPalettes[paletteIndex % GalleryPalettes.size],
    ) {
        OverlayHost {
            LumenBackdrop()
            GalleryScreen(controls)
        }
    }
}

@Composable
fun GalleryScreen(controls: GalleryControls) {
    val insets = WindowInsets.systemBars.asPaddingValues()
    val padding = LumenTheme.dimens.screenPadding
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .testTag(GALLERY_LIST_TAG),
        contentPadding =
            PaddingValues(
                start = padding,
                end = padding,
                top = insets.calculateTopPadding() + padding,
                bottom = insets.calculateBottomPadding() + GALLERY_BOTTOM,
            ),
        verticalArrangement = Arrangement.spacedBy(LumenTheme.dimens.sectionGap),
    ) {
        item(key = "title") {
            Column {
                EyebrowText("Debug build")
                Text("Component gallery", style = LumenTheme.typography.bigTitle, color = LumenTheme.colors.textPrimary)
            }
        }
        item(key = "controls") { GalleryControlsCard(controls) }
        items(GallerySections, key = { it.id }) { section ->
            GallerySectionFrame(section, controls)
        }
    }
}

@Composable
fun GallerySectionFrame(
    section: GallerySection,
    controls: GalleryControls,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(sectionTag(section.id)), verticalArrangement = Arrangement.spacedBy(SECTION_INNER_GAP)) {
        EyebrowText(section.title)
        section.content(controls)
    }
}

@Composable
private fun GalleryControlsCard(controls: GalleryControls) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(SECTION_INNER_GAP)) {
            SegmentedPills(
                options = ThemeMode.entries.map { it.name },
                selectedIndex = controls.themeIndex,
                onSelect = controls.onThemeIndexChange,
                modifier = Modifier.fillMaxWidth(),
            )
            ControlRow("Reduce motion") { GlassSwitch(controls.reduceMotion, controls.onReduceMotionChange) }
            ControlRow("Dynamic color") { GlassSwitch(controls.dynamicColor, controls.onDynamicColorChange) }
            if (controls.fixtureModeAvailable) {
                ControlRow("Fixture mode") { GlassSwitch(controls.fixtureMode, controls.onFixtureModeChange) }
            }
            Text(
                "Glass intensity ${(controls.intensity * PERCENT).toInt()}%",
                style = LumenTheme.typography.body,
                color = LumenTheme.colors.textSecondary,
            )
            JellySlider(value = controls.intensity, onValueChange = controls.onIntensityChange)
        }
    }
}

@Composable
private fun ControlRow(
    label: String,
    control: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(CONTROL_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = LumenTheme.typography.bodyStrong, color = LumenTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Spacer(Modifier.padding(start = SECTION_INNER_GAP))
        control()
    }
}

fun sectionTag(id: String): String = "gallery_section_$id"

const val GALLERY_LIST_TAG = "gallery_list"
private const val PERCENT = 100
private val GALLERY_BOTTOM = 120.dp
private val SECTION_INNER_GAP = 12.dp
private val CARD_PADDING = 16.dp
private val CONTROL_HEIGHT = 44.dp
