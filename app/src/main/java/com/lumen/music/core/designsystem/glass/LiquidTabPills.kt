package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.rememberLiquidEdges

@Composable
fun LiquidTabPills(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    height: Dp = TAB_HEIGHT,
    tagPrefix: String? = null,
) {
    val colors = LumenTheme.colors
    val bounds = remember { mutableStateMapOf<Int, ClosedFloatingPointRange<Float>>() }
    val target = bounds[selectedIndex]
    val edges = rememberLiquidEdges(target?.start ?: 0f, target?.endInclusive ?: 0f)
    val fill = accentFill(colors)
    val scroll = rememberScrollState()
    val style = LumenTheme.typography.body.copy(fontSize = TAB_TEXT.sp)
    LaunchedEffect(selectedIndex, target) {
        val range = target ?: return@LaunchedEffect
        val viewport = scroll.viewportSize.toFloat()
        val wanted =
            when {
                range.start < scroll.value -> range.start
                range.endInclusive > scroll.value + viewport -> range.endInclusive - viewport
                else -> null
            }
        if (wanted != null) scroll.animateScrollTo(wanted.toInt().coerceAtLeast(0))
    }
    Box(modifier.horizontalScroll(scroll).padding(contentPadding)) {
        PillRow(options, height) { _, label ->
            GlassSurface(modifier = Modifier.matchParentSize(), shape = LumenTheme.shapes.pill, tone = GlassTone.Thin, shadow = false)
            Text(label, style = style, color = Color.Transparent, maxLines = 1, modifier = Modifier.padding(horizontal = TAB_PADDING))
        }
        Spacer(
            Modifier
                .matchParentSize()
                .drawBehind {
                    if (edges.widthPx <= 0f) return@drawBehind
                    val radius = CornerRadius(size.height / 2f)
                    val topLeft = Offset(edges.startPx, 0f)
                    val pill = Size(edges.widthPx, size.height)
                    drawRoundRect(fill, topLeft, pill, radius)
                    drawRoundRect(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent)),
                        topLeft,
                        pill,
                        radius,
                    )
                },
        )
        PillRow(
            options = options,
            height = height,
            itemModifier = { index ->
                Modifier
                    .onPlaced { coordinates ->
                        val x = coordinates.positionInParent().x
                        bounds[index] = x..(x + coordinates.size.width)
                    }.selectable(
                        selected = index == selectedIndex,
                        interactionSource = null,
                        indication = BubblyIndication.Regular,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    ).then(if (tagPrefix != null) Modifier.testTag(tagPrefix + index) else Modifier)
            },
        ) { index, label ->
            val tint by animateColorAsState(
                if (index == selectedIndex) colors.onAccent else colors.textPrimary,
                LumenTheme.motion.settle(),
                label = "tabText",
            )
            Text(label, style = style, color = tint, maxLines = 1, modifier = Modifier.padding(horizontal = TAB_PADDING))
        }
    }
}

@Composable
private fun PillRow(
    options: List<String>,
    height: Dp,
    itemModifier: (Int) -> Modifier = { Modifier },
    item: @Composable BoxScope.(Int, String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(TAB_GAP), verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { index, label ->
            Box(itemModifier(index).height(height.withText()), contentAlignment = Alignment.Center) {
                item(index, label)
            }
        }
    }
}

private val TAB_HEIGHT = 30.dp
private val TAB_PADDING = 13.dp
private val TAB_GAP = 7.dp
private const val TAB_TEXT = 15
private const val HIGHLIGHT_ALPHA = 0.25f
