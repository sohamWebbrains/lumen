package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = LumenTheme.shapes.lg,
    tone: GlassTone = GlassTone.Regular,
    depth: BubbleDepth = BubbleDepth.Subtle,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val clickModifier = if (onClick != null) Modifier.bubblyClickable(onClick = onClick, depth = depth) else Modifier
    GlassSurface(
        modifier = modifier.then(clickModifier),
        shape = shape,
        tone = tone,
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun GlassRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    artwork: (@Composable BoxScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val dimens = LumenTheme.dimens
    val colors = LumenTheme.colors
    val typography = LumenTheme.typography
    GlassCard(
        modifier =
            modifier
                .fillMaxWidth()
                .height(dimens.rowHeight),
        onClick = onClick,
        shape = LumenTheme.shapes.md,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ROW_PADDING),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Row(Modifier.weight(1f).height(dimens.rowHeight), verticalAlignment = Alignment.CenterVertically) {
                if (artwork != null) {
                    Box(Modifier.size(dimens.rowArt), content = artwork)
                    Spacer(Modifier.width(ROW_GAP))
                }
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = title,
                        style = typography.rowTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = typography.caption,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(ROW_GAP))
                trailing()
            }
        }
    }
}

private val ROW_PADDING = 10.dp
private val ROW_GAP = 12.dp
