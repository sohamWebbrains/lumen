package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.theme.EmptyOrbColors
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
    orb: (@Composable (Modifier) -> Unit)? = null,
    actionModifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = LumenTheme.dimens.screenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (orb != null) orb(Modifier.size(ORB_SIZE)) else GlassOrb(icon = icon, modifier = Modifier.size(ORB_SIZE))
        Spacer(Modifier.height(ORB_GAP))
        Text(title, style = LumenTheme.typography.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(TEXT_GAP))
        Text(body, style = LumenTheme.typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(ORB_GAP))
            BubbleButton(
                text = actionLabel,
                onClick = onAction,
                leadingIcon = actionIcon,
                height = ACTION_HEIGHT,
                modifier = actionModifier,
            )
        }
    }
}

@Composable
fun GlassOrb(
    icon: ImageVector?,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                Brush.radialGradient(
                    listOf(colors.accent.copy(alpha = HALO_ALPHA), Color.Transparent),
                    center = center,
                    radius = radius * HALO_SCALE,
                ),
                radius = radius * HALO_SCALE,
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        colors.accentGradientStart.copy(alpha = BODY_ALPHA),
                        colors.accentGradientEnd.copy(alpha = BODY_ALPHA),
                        colors.bgDeep.copy(alpha = EDGE_ALPHA),
                    ),
                    center = Offset(center.x - radius * LIGHT_SHIFT, center.y - radius * LIGHT_SHIFT),
                    radius = radius * 1.4f,
                ),
                radius = radius * BODY_SCALE,
            )
            drawCircle(Color.White.copy(alpha = RIM_ALPHA), radius = radius * BODY_SCALE, style = Stroke(1.5.dp.toPx()))
            drawCircle(
                Color.White.copy(alpha = SHINE_ALPHA),
                radius = radius * SHINE_SCALE,
                center = Offset(center.x - radius * SHINE_SHIFT, center.y - radius * SHINE_SHIFT),
            )
        }
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = ICON_ALPHA), modifier = Modifier.size(ICON_SIZE))
        }
    }
}

private val ORB_SIZE = 168.dp
private val ORB_GAP = 24.dp
private val TEXT_GAP = 8.dp
private val ICON_SIZE = 56.dp
private val ACTION_HEIGHT = 48.dp
private const val HALO_ALPHA = 0.35f
private const val HALO_SCALE = 1.0f
private const val BODY_ALPHA = 0.55f
private const val EDGE_ALPHA = 0.6f
private const val BODY_SCALE = 0.78f
private const val LIGHT_SHIFT = 0.3f
private const val RIM_ALPHA = 0.35f
private const val SHINE_ALPHA = 0.55f
private const val SHINE_SCALE = 0.12f
private const val SHINE_SHIFT = 0.38f
private const val ICON_ALPHA = 0.92f

@Composable
fun BubbleClusterOrb(modifier: Modifier = Modifier) {
    val colors = LumenTheme.colors
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(listOf(colors.accent.copy(alpha = HALO_ALPHA), Color.Transparent), center = center, radius = radius),
            radius = radius,
        )
        drawCircle(Brush.radialGradient(listOf(ClusterCore, ClusterEdge), center = center, radius = radius), radius = radius * BODY_SCALE)
        drawCircle(Color.White.copy(alpha = RIM_ALPHA), radius = radius * BODY_SCALE, style = Stroke(1.dp.toPx()))
        ClusterBubbles.forEach { bubble ->
            val bubbleCenter = Offset(center.x + radius * bubble.x, center.y + radius * bubble.y)
            val bubbleRadius = radius * bubble.size
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        bubble.tint.copy(alpha = BUBBLE_FILL),
                        bubble.tint.copy(alpha = BUBBLE_EDGE),
                        Color.White.copy(alpha = BUBBLE_RIM),
                    ),
                    center = bubbleCenter,
                    radius = bubbleRadius,
                ),
                radius = bubbleRadius,
                center = bubbleCenter,
            )
            drawCircle(Color.White.copy(alpha = RIM_ALPHA), radius = bubbleRadius, center = bubbleCenter, style = Stroke(1.dp.toPx()))
            drawCircle(
                Color.White.copy(alpha = SHINE_ALPHA),
                radius = bubbleRadius * BUBBLE_SHINE,
                center = Offset(bubbleCenter.x - bubbleRadius * SHINE_SHIFT, bubbleCenter.y - bubbleRadius * SHINE_SHIFT),
            )
        }
    }
}

private class ClusterBubble(
    val x: Float,
    val y: Float,
    val size: Float,
    val tint: Color,
)

private val ClusterCore = EmptyOrbColors.Core
private val ClusterEdge = EmptyOrbColors.Edge
private val ClusterBubbles =
    listOf(
        ClusterBubble(-0.16f, -0.12f, 0.36f, EmptyOrbColors.Violet),
        ClusterBubble(0.22f, 0.08f, 0.32f, EmptyOrbColors.Pink),
        ClusterBubble(-0.22f, 0.32f, 0.2f, EmptyOrbColors.Blue),
        ClusterBubble(0.34f, -0.36f, 0.12f, EmptyOrbColors.Lilac),
    )
private const val BUBBLE_FILL = 0.05f
private const val BUBBLE_EDGE = 0.32f
private const val BUBBLE_RIM = 0.55f
private const val BUBBLE_SHINE = 0.16f
