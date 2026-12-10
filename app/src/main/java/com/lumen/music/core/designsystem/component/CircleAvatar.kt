package com.lumen.music.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
    placeholder: MixArtSpec? = null,
) {
    val colors = LumenTheme.colors
    val circle = LumenTheme.shapes.circle
    val ring by animateFloatAsState(
        targetValue = if (glowRing) 1f else 0f,
        animationSpec = if (LumenTheme.reduceMotion) snap() else tween(RING_SWEEP_MILLIS, easing = FastOutSlowInEasing),
        label = "avatarRing",
    )
    val ringColors = listOf(colors.accentGradientStart, colors.accentGlow, colors.accentGradientEnd, colors.accentGradientStart)
    val glowColor = colors.accent
    val restingRing = colors.glassBorderTop
    Box(modifier.size(size)) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (ring <= 0f) return@drawBehind
                    val radius = this.size.minDimension / 2f
                    val glowRadius = radius + GLOW_RADIUS.toPx()
                    drawCircle(
                        Brush.radialGradient(
                            0f to glowColor.copy(alpha = GLOW_ALPHA * ring),
                            radius / glowRadius to glowColor.copy(alpha = GLOW_ALPHA * ring),
                            1f to Color.Transparent,
                            radius = glowRadius,
                        ),
                        radius = glowRadius,
                    )
                }.drawWithContent {
                    drawContent()
                    val stroke = RING_WIDTH.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                    drawCircle(
                        restingRing.copy(alpha = restingRing.alpha * (1f - ring)),
                        radius = this.size.minDimension / 2f - inset,
                        style = Stroke(1.dp.toPx()),
                    )
                    if (ring > 0f) {
                        rotate(START_ANGLE) {
                            drawArc(
                                brush = Brush.sweepGradient(ringColors),
                                startAngle = 0f,
                                sweepAngle = FULL_TURN * ring,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                }.padding(RING_WIDTH + RING_GAP),
        ) {
            ArtworkImage(
                model = model,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                shape = circle,
                placeholder = placeholder,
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
private val GLOW_RADIUS = 14.dp
private const val GLOW_ALPHA = 0.38f
private const val RING_SWEEP_MILLIS = 420
private const val START_ANGLE = -90f
private const val FULL_TURN = 360f
private val BADGE_SIZE = 24.dp
private val BADGE_ICON = 14.dp
private val BADGE_BORDER = 1.5.dp
private const val BADGE_BORDER_ALPHA = 0.7f
