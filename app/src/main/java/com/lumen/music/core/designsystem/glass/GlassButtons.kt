package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = LumenTheme.dimens.iconButton,
    tone: GlassTone = GlassTone.Thin,
    tint: Color = LumenTheme.colors.textPrimary,
    enabled: Boolean = true,
) {
    GlassSurface(
        modifier =
            modifier
                .size(size)
                .bubblyClickable(onClick = onClick, enabled = enabled),
        shape = LumenTheme.shapes.circle,
        tone = tone,
        shadow = false,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(LumenTheme.dimens.icon),
        )
    }
}

@Composable
fun BubbleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = LumenTheme.dimens.buttonHeight,
    tone: GlassTone = GlassTone.Accent,
    leadingIconModifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = LumenTheme.colors
    val contentColor = if (tone == GlassTone.Accent) colors.onAccent else colors.textPrimary
    val shape = LumenTheme.shapes.pill
    GlassSurface(
        modifier =
            modifier
                .height(if (height == LumenTheme.dimens.buttonHeight) height else height.withText())
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .bubblyClickable(onClick = onClick, enabled = enabled, depth = BubbleDepth.Regular)
                .drawWithContent {
                    drawContent()
                    drawOutline(
                        shape.createOutline(size, layoutDirection, this),
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = HIGHLIGHT_TOP),
                            HIGHLIGHT_STOP to Color.Transparent,
                            1f to Color.Black.copy(alpha = SHADE_BOTTOM),
                        ),
                    )
                },
        shape = shape,
        tone = tone,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) COMPACT_PADDING else BUTTON_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = leadingIconModifier.size(if (compact) COMPACT_ICON else ICON_SIZE),
                )
                Spacer(Modifier.width(ICON_GAP))
            }
            val typography = LumenTheme.typography
            Text(
                text = text,
                style = if (compact) typography.caption.copy(fontWeight = FontWeight.Medium) else typography.button,
                color = contentColor,
            )
        }
    }
}

private const val DISABLED_ALPHA = 0.5f
private const val HIGHLIGHT_TOP = 0.28f
private const val HIGHLIGHT_STOP = 0.5f
private const val SHADE_BOTTOM = 0.10f
private val BUTTON_PADDING = 24.dp
private val ICON_SIZE = 20.dp
private val COMPACT_PADDING = 16.dp
private val COMPACT_ICON = 16.dp
private val ICON_GAP = 8.dp
