package com.lumen.music.core.designsystem.glass

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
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
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pop = rememberChipPop(selected, interactionSource)
    val fill = accentFill(colors)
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
                ).height(LumenTheme.dimens.chipHeight),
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
            modifier = Modifier.padding(horizontal = CHIP_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = selected && showCheck,
                enter = scaleIn(motion.bubble()) + expandHorizontally(spring()),
                exit = scaleOut() + fadeOut() + shrinkHorizontally(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(LumenIcons.Check, contentDescription = null, modifier = Modifier.size(CHECK_SIZE), tint = colors.onAccent)
                    Spacer(Modifier.width(CHECK_GAP))
                }
            }
            Text(
                text = label,
                style = LumenTheme.typography.bodyStrong,
                color = if (selected) colors.onAccent else colors.textPrimary,
            )
        }
    }
}

private val CHIP_PADDING = 16.dp
private val CHECK_SIZE = 16.dp
private val CHECK_GAP = 4.dp
