package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun GlassSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = LumenIcons.CheckCircleFilled,
) {
    val colors = LumenTheme.colors
    GlassSurface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = HORIZONTAL_PADDING, vertical = VERTICAL_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(ICON_SIZE))
                Spacer(Modifier.width(ICON_GAP))
            }
            Text(message, style = LumenTheme.typography.bodyStrong, color = colors.textPrimary)
        }
    }
}

private val HORIZONTAL_PADDING = 18.dp
private val VERTICAL_PADDING = 12.dp
private val ICON_SIZE = 20.dp
private val ICON_GAP = 10.dp
