package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.motion.rememberChipPop
import kotlin.math.hypot

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showCheck: Boolean = true,
    enabled: Boolean = true,
    chipSize: GlassChipSize = GlassChipSize.Regular,
    leadingIcon: ImageVector? = null,
) {
    val colors = LumenTheme.colors
    val large = chipSize == GlassChipSize.Large
    val metrics = chipMetrics(chipSize)
    val padding = metrics.padding
    val motion = LumenTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pop = rememberChipPop(selected, interactionSource)
    val fill = accentFill(colors)
    val trim by animateDpAsState(if (large && selected && showCheck) LARGE_SELECTED_TRIM else 0.dp, spring(), label = "chipTrim")
    GlassSurface(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = pop.scale
                    scaleY = pop.scale
                }.toggleable(
                    value = selected,
                    interactionSource = interactionSource,
                    indication = BubblyIndication.Regular,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onSelectedChange,
                ).height(metrics.height.withText()),
        shape = LumenTheme.shapes.pill,
        tone = GlassTone.Thin,
        shadow = false,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val reveal = pop.reveal
                    if (reveal <= 0f) return@drawBehind
                    val origin = pop.origin ?: Offset(size.width / 2f, size.height / 2f)
                    val farthest =
                        maxOf(
                            hypot(origin.x, origin.y),
                            hypot(size.width - origin.x, origin.y),
                            hypot(origin.x, size.height - origin.y),
                            hypot(size.width - origin.x, size.height - origin.y),
                        )
                    drawCircle(fill, radius = farthest * reveal, center = origin)
                },
        )
        Row(
            modifier = Modifier.padding(horizontal = padding - trim),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = selected && showCheck,
                enter = scaleIn(motion.bubble()) + expandHorizontally(spring()),
                exit = scaleOut() + fadeOut() + shrinkHorizontally(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(LumenIcons.Check, contentDescription = null, modifier = Modifier.size(metrics.checkSize), tint = colors.onAccent)
                    Spacer(Modifier.width(if (large) LARGE_CHECK_GAP else CHECK_GAP))
                }
            }
            if (leadingIcon != null && !(selected && showCheck)) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(metrics.checkSize),
                    tint = if (selected) colors.onAccent else colors.textPrimary,
                )
                Spacer(Modifier.width(if (large) LARGE_CHECK_GAP else LEADING_GAP))
            }
            Text(
                text = label,
                style = metrics.textStyle,
                color = if (selected) colors.onAccent else colors.textPrimary,
            )
        }
    }
}

private data class ChipMetrics(
    val height: Dp,
    val padding: Dp,
    val checkSize: Dp,
    val textStyle: TextStyle,
)

@Composable
private fun chipMetrics(chipSize: GlassChipSize): ChipMetrics =
    when (chipSize) {
        GlassChipSize.Large -> {
            ChipMetrics(LARGE_HEIGHT, LARGE_PADDING, LARGE_CHECK_SIZE, LumenTheme.typography.chipLarge)
        }

        GlassChipSize.Compact -> {
            ChipMetrics(
                COMPACT_HEIGHT,
                COMPACT_PADDING,
                CHECK_SIZE,
                LumenTheme.typography.body.copy(fontSize = COMPACT_TEXT.sp),
            )
        }

        GlassChipSize.Regular -> {
            ChipMetrics(LumenTheme.dimens.chipHeight, CHIP_PADDING, CHECK_SIZE, LumenTheme.typography.bodyStrong)
        }
    }

private val CHIP_PADDING = 16.dp
private val CHECK_SIZE = 16.dp
private val CHECK_GAP = 4.dp
private val LEADING_GAP = 8.dp
private val LARGE_HEIGHT = 52.dp
private val COMPACT_HEIGHT = 30.dp
private val COMPACT_PADDING = 14.dp
private const val COMPACT_TEXT = 14
private val LARGE_PADDING = 26.dp
private val LARGE_CHECK_SIZE = 18.dp
private val LARGE_CHECK_GAP = 6.dp
private val LARGE_SELECTED_TRIM = 8.dp
