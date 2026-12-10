package com.lumen.music.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun CircleAvatar(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = AVATAR_SIZE,
    glowRing: Boolean = false,
    selected: Boolean = false,
) {
    val colors = LumenTheme.colors
    val circle = LumenTheme.shapes.circle
    val ringBrush =
        Brush.sweepGradient(
            listOf(colors.accentGradientStart, colors.accentGlow, colors.accentGradientEnd, colors.accentGradientStart),
        )
    val ring =
        if (glowRing) {
            Modifier
                .dropShadow(circle, Shadow(radius = GLOW_RADIUS, color = colors.accent.copy(alpha = GLOW_ALPHA)))
                .border(RING_WIDTH, ringBrush, circle)
                .padding(RING_GAP)
        } else {
            Modifier.border(1.dp, colors.glassBorder, circle)
        }
    Box(modifier.size(size)) {
        Box(Modifier.fillMaxSize().then(ring)) {
            ArtworkImage(
                model = model,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                shape = circle,
            )
        }
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(LumenTheme.motion.bubble()),
            exit = scaleOut(),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Box(
                Modifier
                    .size(BADGE_SIZE)
                    .background(colors.accentGradient, circle)
                    .border(BADGE_BORDER, Color.White.copy(alpha = BADGE_BORDER_ALPHA), circle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    LumenIcons.Check,
                    contentDescription = stringResource(R.string.cd_selected),
                    tint = colors.onAccent,
                    modifier = Modifier.size(BADGE_ICON),
                )
            }
        }
    }
}

private val AVATAR_SIZE = 84.dp
private val RING_WIDTH = 2.5.dp
private val RING_GAP = 3.dp
private val GLOW_RADIUS = 16.dp
private const val GLOW_ALPHA = 0.45f
private val BADGE_SIZE = 24.dp
private val BADGE_ICON = 14.dp
private val BADGE_BORDER = 1.5.dp
private const val BADGE_BORDER_ALPHA = 0.7f
