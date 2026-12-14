package com.lumen.music.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.HeartArtColors
import com.lumen.music.core.designsystem.theme.LumenTheme

@Composable
fun LikedHeartOrb(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val colors = LumenTheme.colors
    val sheen = rememberSheen(animated && !LumenTheme.reduceMotion)
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(
                listOf(colors.accent.copy(alpha = ORB_GLOW), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
        )
        drawCircle(
            Brush.radialGradient(listOf(OrbCore, OrbEdge), center = Offset(center.x, center.y * ORB_LIGHT_Y), radius = radius),
            radius = radius * ORB_BODY,
        )
        drawCircle(Color.White.copy(alpha = ORB_RIM), radius = radius * ORB_BODY, style = Stroke(1.dp.toPx()))
        val heartSize = size.minDimension * ORB_HEART
        translate(left = (size.width - heartSize) / 2f, top = (size.height - heartSize) / 2f - heartSize * ORB_HEART_LIFT) {
            drawGlassHeart(Size(heartSize, heartSize), sheen.value)
        }
    }
}

@Composable
fun LikedHeartTile(
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.xs,
) {
    Box(
        modifier
            .clip(shape)
            .background(Brush.radialGradient(listOf(TileCore, OrbEdge))),
    ) {
        Canvas(Modifier.fillMaxSize().padding(TILE_INSET)) { drawGlassHeart(size, STATIC_SHEEN) }
    }
}

@Composable
private fun rememberSheen(animated: Boolean): State<Float> {
    if (!animated) return remember { mutableFloatStateOf(STATIC_SHEEN) }
    val transition = rememberInfiniteTransition(label = "heartSheen")
    return transition.animateFloat(
        initialValue = SHEEN_START,
        targetValue = SHEEN_END,
        animationSpec = infiniteRepeatable(tween(SHEEN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "heartSheenOffset",
    )
}

private val HeartStart = Offset(0.5f, 0.9f)

private val HeartCurves =
    listOf(
        listOf(Offset(0.16f, 0.7f), Offset(0.0f, 0.48f), Offset(0.07f, 0.29f)),
        listOf(Offset(0.14f, 0.1f), Offset(0.4f, 0.06f), Offset(0.5f, 0.27f)),
        listOf(Offset(0.6f, 0.06f), Offset(0.86f, 0.1f), Offset(0.93f, 0.29f)),
        listOf(Offset(1.0f, 0.48f), Offset(0.84f, 0.7f), Offset(0.5f, 0.9f)),
    )

fun heartPath(size: Size): Path {
    val w = size.width
    val h = size.height
    return Path().apply {
        moveTo(w * HeartStart.x, h * HeartStart.y)
        HeartCurves.forEach { (a, b, c) -> cubicTo(w * a.x, h * a.y, w * b.x, h * b.y, w * c.x, h * c.y) }
        close()
    }
}

private fun DrawScope.drawGlassHeart(
    area: Size,
    sheen: Float,
) {
    val path = heartPath(area)
    drawOval(
        Brush.radialGradient(
            listOf(ReflectionGlow.copy(alpha = REFLECTION_ALPHA), Color.Transparent),
            center = Offset(area.width / 2f, area.height * REFLECTION_Y),
            radius = area.width * REFLECTION_RADIUS,
        ),
        topLeft = Offset(area.width * REFLECTION_INSET, area.height * (REFLECTION_Y - REFLECTION_HEIGHT / 2f)),
        size = Size(area.width * (1f - REFLECTION_INSET * 2f), area.height * REFLECTION_HEIGHT),
    )
    drawPath(path, Brush.linearGradient(HeartBody, start = Offset.Zero, end = Offset(area.width, area.height)))
    clipPath(path) {
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent),
                center = Offset(area.width * HIGHLIGHT_X, area.height * HIGHLIGHT_Y),
                radius = area.width * HIGHLIGHT_RADIUS,
            ),
            radius = area.width * HIGHLIGHT_RADIUS,
            center = Offset(area.width * HIGHLIGHT_X, area.height * HIGHLIGHT_Y),
        )
        drawCircle(
            Brush.radialGradient(
                listOf(InnerCyan.copy(alpha = INNER_ALPHA), Color.Transparent),
                center = Offset(area.width * INNER_X, area.height * INNER_Y),
                radius = area.width * INNER_RADIUS,
            ),
            radius = area.width * INNER_RADIUS,
            center = Offset(area.width * INNER_X, area.height * INNER_Y),
        )
        val band = area.width * SHEEN_WIDTH
        val x = area.width * sheen
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = SHEEN_ALPHA), Color.Transparent),
                start = Offset(x - band, 0f),
                end = Offset(x + band, area.height),
            ),
        )
    }
    drawPath(path, Color.White.copy(alpha = RIM_ALPHA), style = Stroke(area.width * RIM_WIDTH))
}

private val OrbCore = HeartArtColors.OrbCore
private val OrbEdge = HeartArtColors.OrbEdge
private val TileCore = HeartArtColors.TileCore
private val ReflectionGlow = HeartArtColors.Reflection
private val InnerCyan = HeartArtColors.InnerCyan
private val HeartBody = HeartArtColors.Body
private val TILE_INSET = 6.dp
private const val ORB_GLOW = 0.32f
private const val ORB_BODY = 0.96f
private const val ORB_RIM = 0.18f
private const val ORB_LIGHT_Y = 0.8f
private const val ORB_HEART = 0.62f
private const val ORB_HEART_LIFT = 0.04f
private const val STATIC_SHEEN = 0.35f
private const val SHEEN_START = -0.4f
private const val SHEEN_END = 1.4f
private const val SHEEN_MILLIS = 3200
private const val SHEEN_WIDTH = 0.18f
private const val SHEEN_ALPHA = 0.42f
private const val HIGHLIGHT_ALPHA = 0.6f
private const val HIGHLIGHT_X = 0.3f
private const val HIGHLIGHT_Y = 0.28f
private const val HIGHLIGHT_RADIUS = 0.32f
private const val INNER_ALPHA = 0.55f
private const val INNER_X = 0.66f
private const val INNER_Y = 0.6f
private const val INNER_RADIUS = 0.3f
private const val RIM_ALPHA = 0.55f
private const val RIM_WIDTH = 0.018f
private const val REFLECTION_ALPHA = 0.5f
private const val REFLECTION_Y = 0.98f
private const val REFLECTION_RADIUS = 0.5f
private const val REFLECTION_INSET = 0.12f
private const val REFLECTION_HEIGHT = 0.14f
