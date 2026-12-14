package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.CloudArtColors

@Composable
fun OfflineCloudOrb(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.radialGradient(listOf(OrbCore, OrbEdge), center = center, radius = radius), radius = radius)
        drawCircle(Color.White.copy(alpha = ORB_RIM), radius = radius - 1.dp.toPx() / 2f, style = Stroke(1.dp.toPx()))
        drawReflection(radius)
        drawCloud(cloudPath(center, radius), radius)
        drawSlash(radius)
    }
}

private fun cloudPath(
    center: Offset,
    radius: Float,
): Path {
    fun bubble(
        x: Float,
        y: Float,
        r: Float,
    ) = Path().apply { addOval(Rect(Offset(center.x + x * radius, center.y + y * radius), r * radius)) }

    val base =
        Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(
                        center.x - BASE_HALF * radius,
                        center.y - BASE_TOP * radius,
                        center.x + BASE_HALF * radius,
                        center.y + BASE_BOTTOM * radius,
                    ),
                    CornerRadius(BASE_CORNER * radius),
                ),
            )
        }
    return listOf(bubble(LEFT_X, LEFT_Y, LEFT_R), bubble(TOP_X, TOP_Y, TOP_R), bubble(RIGHT_X, RIGHT_Y, RIGHT_R))
        .fold(base) { cloud, part -> Path.combine(PathOperation.Union, cloud, part) }
}

private fun DrawScope.drawCloud(
    cloud: Path,
    radius: Float,
) {
    val bounds = cloud.getBounds()
    drawPath(cloud, Brush.linearGradient(listOf(CloudPink, CloudViolet, CloudCyan), bounds.topLeft, bounds.bottomRight), alpha = CLOUD_FILL)
    clipPath(cloud) {
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = SHINE), Color.Transparent),
                center = Offset(center.x - radius * SHINE_X, center.y - radius * SHINE_Y),
                radius = radius * SHINE_R,
            ),
            radius = radius * SHINE_R,
            center = Offset(center.x - radius * SHINE_X, center.y - radius * SHINE_Y),
        )
        drawCircle(
            Brush.radialGradient(
                listOf(CloudCyan.copy(alpha = GLOW), Color.Transparent),
                center = Offset(center.x + radius * GLOW_X, center.y + radius * GLOW_Y),
                radius = radius * GLOW_R,
            ),
            radius = radius * GLOW_R,
            center = Offset(center.x + radius * GLOW_X, center.y + radius * GLOW_Y),
        )
        drawPath(
            cloud,
            Brush.linearGradient(listOf(CloudPink, CloudViolet, CloudCyan), bounds.topRight, bounds.bottomLeft),
            alpha = INNER_RIM,
            style = Stroke(radius * INNER_RIM_WIDTH),
        )
    }
    drawPath(
        cloud,
        Brush.linearGradient(listOf(Color.White, CloudPink, CloudCyan), bounds.topLeft, bounds.bottomRight),
        alpha = CLOUD_RIM,
        style = Stroke(radius * RIM_WIDTH),
    )
}

private fun DrawScope.drawSlash(radius: Float) {
    val start = Offset(center.x - radius * SLASH_X, center.y + radius * SLASH_BOTTOM)
    val end = Offset(center.x + radius * SLASH_END_X, center.y - radius * SLASH_TOP)
    val width = radius * SLASH_WIDTH
    drawLine(OrbEdge.copy(alpha = SLASH_SHADE), start, end, width * SLASH_SHADE_SCALE, StrokeCap.Round)
    drawLine(Brush.linearGradient(listOf(CloudViolet, CloudPink, SlashLight), start, end), start, end, width, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = SLASH_SHINE), start, end, width * SLASH_SHINE_SCALE, StrokeCap.Round)
}

private fun DrawScope.drawReflection(radius: Float) {
    val half = Size(radius * FLOOR_WIDTH, radius * FLOOR_HEIGHT)
    val middle = Offset(center.x, center.y + radius * FLOOR_Y)
    drawOval(
        Brush.radialGradient(listOf(CloudViolet.copy(alpha = FLOOR_ALPHA), Color.Transparent), middle, half.width),
        topLeft = Offset(middle.x - half.width, middle.y - half.height),
        size = Size(half.width * 2, half.height * 2),
    )
}

private val OrbCore = CloudArtColors.OrbCore
private val OrbEdge = CloudArtColors.OrbEdge
private val CloudPink = CloudArtColors.Pink
private val CloudViolet = CloudArtColors.Violet
private val CloudCyan = CloudArtColors.Cyan
private val SlashLight = CloudArtColors.Slash
private const val ORB_RIM = 0.24f
private const val BASE_HALF = 0.66f
private const val BASE_TOP = 0.02f
private const val BASE_BOTTOM = 0.4f
private const val BASE_CORNER = 0.21f
private const val LEFT_X = -0.48f
private const val LEFT_Y = 0.12f
private const val LEFT_R = 0.28f
private const val TOP_X = 0.02f
private const val TOP_Y = -0.18f
private const val TOP_R = 0.42f
private const val RIGHT_X = 0.52f
private const val RIGHT_Y = 0.12f
private const val RIGHT_R = 0.28f
private const val CLOUD_FILL = 0.34f
private const val CLOUD_RIM = 0.85f
private const val RIM_WIDTH = 0.018f
private const val INNER_RIM = 0.45f
private const val INNER_RIM_WIDTH = 0.12f
private const val SHINE = 0.5f
private const val SHINE_X = 0.12f
private const val SHINE_Y = 0.42f
private const val SHINE_R = 0.34f
private const val GLOW = 0.6f
private const val GLOW_X = 0.3f
private const val GLOW_Y = 0.32f
private const val GLOW_R = 0.42f
private const val SLASH_X = 0.46f
private const val SLASH_BOTTOM = 0.48f
private const val SLASH_END_X = 0.56f
private const val SLASH_TOP = 0.52f
private const val SLASH_WIDTH = 0.1f
private const val SLASH_SHADE = 0.55f
private const val SLASH_SHADE_SCALE = 1.5f
private const val SLASH_SHINE = 0.55f
private const val SLASH_SHINE_SCALE = 0.28f
private const val FLOOR_WIDTH = 0.6f
private const val FLOOR_HEIGHT = 0.07f
private const val FLOOR_Y = 0.6f
private const val FLOOR_ALPHA = 0.6f
