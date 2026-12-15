package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.rememberLiquidEdges

@Composable
fun SegmentedPills(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = PILLS_HEIGHT,
) {
    val colors = LumenTheme.colors
    val padPx = with(LocalDensity.current) { PILLS_PAD.toPx() }
    var widthPx by remember { mutableFloatStateOf(0f) }
    val itemWidth = if (options.isEmpty()) 0f else (widthPx - padPx * 2f) / options.size
    val start = padPx + itemWidth * selectedIndex
    val edges = rememberLiquidEdges(start, start + itemWidth)
    val fill = accentFill(colors)
    GlassSurface(
        modifier =
            modifier
                .height(height.withText())
                .onSizeChanged { widthPx = it.width.toFloat() },
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (edges.widthPx <= 0f) return@drawBehind
                    val pillHeight = size.height - padPx * 2f
                    val topLeft = Offset(edges.startPx, padPx)
                    val pillSize = Size(edges.widthPx, pillHeight)
                    val radius = CornerRadius(pillHeight / 2f)
                    drawRoundRect(fill, topLeft, pillSize, radius)
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent),
                            startY = padPx,
                            endY = padPx + pillHeight,
                        ),
                        topLeft,
                        pillSize,
                        radius,
                    )
                },
        )
        Row(Modifier.fillMaxSize().padding(PILLS_PAD)) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = null,
                                indication = BubblyIndication.Subtle,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = LumenTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.onAccent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val PILLS_HEIGHT = 40.dp
private val PILLS_PAD = 4.dp
private const val HIGHLIGHT_ALPHA = 0.25f
