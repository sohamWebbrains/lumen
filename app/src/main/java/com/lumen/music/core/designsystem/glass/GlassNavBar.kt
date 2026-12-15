package com.lumen.music.core.designsystem.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.rememberLiquidEdges

@Composable
fun GlassNavBar(
    items: List<NavBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val dimens = LumenTheme.dimens
    val density = LocalDensity.current
    var widthPx by remember { mutableFloatStateOf(0f) }
    val slot = if (items.isEmpty()) 0f else widthPx / items.size
    val bubbleWidth = minOf(with(density) { dimens.navBubbleWidth.toPx() }, slot - with(density) { BUBBLE_INSET.toPx() })
    val start = slot * selectedIndex + (slot - bubbleWidth) / 2f
    val edges = rememberLiquidEdges(start, start + bubbleWidth)
    val bubbleHeightPx = with(density) { dimens.navBubbleHeight.toPx() }
    val fill = accentFill(colors)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = dimens.navBarSideMargin, end = dimens.navBarSideMargin, bottom = dimens.navBarBottomMargin)
                .height(dimens.navBarHeight)
                .onSizeChanged { widthPx = it.width.toFloat() },
    ) {
        GlassSurface(Modifier.matchParentSize(), shape = LumenTheme.shapes.pill, tone = GlassTone.Thick)
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    if (edges.widthPx <= 0f) return@drawBehind
                    val top = (size.height - bubbleHeightPx) / 2f
                    val bubbleSize = Size(edges.widthPx, bubbleHeightPx)
                    val radius = CornerRadius(bubbleHeightPx / 2f)
                    drawRoundRect(fill, Offset(edges.startPx, top), bubbleSize, radius)
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent),
                            startY = top,
                            endY = top + bubbleHeightPx,
                        ),
                        Offset(edges.startPx, top),
                        bubbleSize,
                        radius,
                    )
                    drawRoundRect(
                        Color.White.copy(alpha = RIM_ALPHA),
                        Offset(edges.startPx, top),
                        bubbleSize,
                        radius,
                        style = Stroke(1.dp.toPx()),
                    )
                },
        )
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val tint = if (selected) colors.onAccent else colors.textSecondary
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = null,
                                indication = BubblyIndication.Regular,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(ICON_SIZE),
                    )
                    Text(
                        text = item.label,
                        style = LumenTheme.typography.navLabel,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val BUBBLE_INSET = 8.dp
private val ICON_SIZE = 24.dp
private const val HIGHLIGHT_ALPHA = 0.28f
private const val RIM_ALPHA = 0.30f
