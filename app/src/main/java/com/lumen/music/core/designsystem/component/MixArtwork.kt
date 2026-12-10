@file:Suppress("MagicNumber")

package com.lumen.music.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.lumen.music.core.designsystem.theme.ArtPalette
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlin.random.Random

@Immutable
data class MixRibbon(
    val start: Offset,
    val control1: Offset,
    val control2: Offset,
    val end: Offset,
    val width: Float,
    val alpha: Float,
)

@Immutable
data class MixArtSpec(
    val palette: ArtPalette,
    val secondary: ArtPalette,
    val orbCenter: Offset,
    val orbRadius: Float,
    val highlight: Offset,
    val ribbons: List<MixRibbon>,
)

object MixArtGenerator {
    private const val MIN_RIBBONS = 5
    private const val MAX_RIBBONS = 9

    fun spec(
        seed: String,
        palette: ArtPalette,
        secondary: ArtPalette = palette,
        orbCenterX: Float = 0.5f,
    ): MixArtSpec {
        val random = Random(seed.hashCode())
        val center = Offset(orbCenterX + random.jitter(0.04f), 0.5f + random.jitter(0.05f))
        val radius = 0.46f + random.nextFloat() * 0.08f
        val ribbons =
            List(MIN_RIBBONS + random.nextInt(MAX_RIBBONS - MIN_RIBBONS)) { index ->
                val lane = index / MAX_RIBBONS.toFloat()
                MixRibbon(
                    start = Offset(-0.1f, 0.1f + lane + random.jitter(0.15f)),
                    control1 = Offset(0.3f + random.jitter(0.2f), random.nextFloat() * 1.2f - 0.1f),
                    control2 = Offset(0.7f + random.jitter(0.2f), random.nextFloat() * 1.2f - 0.1f),
                    end = Offset(1.1f, 0.2f + lane + random.jitter(0.25f)),
                    width = 0.02f + random.nextFloat() * 0.07f,
                    alpha = 0.4f + random.nextFloat() * 0.5f,
                )
            }
        return MixArtSpec(
            palette = palette,
            secondary = secondary,
            orbCenter = center,
            orbRadius = radius,
            highlight = Offset(-0.38f + random.jitter(0.08f), -0.42f + random.jitter(0.08f)),
            ribbons = ribbons,
        )
    }

    fun bitmap(
        spec: MixArtSpec,
        widthPx: Int,
        heightPx: Int,
    ): ImageBitmap {
        val image = ImageBitmap(widthPx, heightPx)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(widthPx.toFloat(), heightPx.toFloat())) {
            drawMixArt(spec)
        }
        return image
    }

    private fun Random.jitter(amount: Float): Float = (nextFloat() * 2f - 1f) * amount
}

fun DrawScope.drawMixArt(spec: MixArtSpec) {
    val palette = spec.palette
    drawRect(
        Brush.linearGradient(
            listOf(palette.deep, Color.Black.copy(alpha = 0.92f).compositeOver(palette.deep)),
            Offset.Zero,
            Offset(size.width, size.height),
        ),
    )
    val center = Offset(spec.orbCenter.x * size.width, spec.orbCenter.y * size.height)
    val span = maxOf(size.width, size.height)
    val radius = spec.orbRadius * span * 0.85f
    drawCircle(
        Brush.radialGradient(listOf(palette.mid.copy(alpha = 0.55f), Color.Transparent), center, radius * 1.6f),
        radius * 1.6f,
        center,
    )
    drawCircle(
        Brush.radialGradient(
            0f to palette.light.copy(alpha = 0.9f),
            0.35f to palette.mid,
            0.8f to palette.deep,
            1f to palette.deep.copy(alpha = 0.6f),
            center = center + Offset(spec.highlight.x * radius, spec.highlight.y * radius),
            radius = radius * 1.7f,
        ),
        radius,
        center,
    )
    clipPath(Path().apply { addOval(Rect(center, radius)) }) {
        spec.ribbons.forEachIndexed { index, ribbon ->
            drawRibbon(
                ribbon,
                if (index % 2 ==
                    0
                ) {
                    palette
                } else {
                    spec.secondary
                },
                center,
                radius,
                span,
            )
        }
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, palette.deep.copy(alpha = 0.55f)), center.y, center.y + radius))
    }
    drawOrbRim(spec, center, radius, span)
}

private fun DrawScope.drawRibbon(
    ribbon: MixRibbon,
    tone: ArtPalette,
    center: Offset,
    radius: Float,
    span: Float,
) {
    val path =
        Path().apply {
            moveTo(ribbon.start.x * size.width, ribbon.start.y * size.height)
            cubicTo(
                ribbon.control1.x * size.width,
                ribbon.control1.y * size.height,
                ribbon.control2.x * size.width,
                ribbon.control2.y * size.height,
                ribbon.end.x * size.width,
                ribbon.end.y * size.height,
            )
        }
    drawPath(
        path,
        Brush.linearGradient(
            listOf(tone.light.copy(alpha = ribbon.alpha), tone.mid.copy(alpha = ribbon.alpha * 0.6f), Color.Transparent),
            Offset(center.x - radius, center.y - radius),
            Offset(center.x + radius, center.y + radius),
        ),
        style = Stroke(width = ribbon.width * span * 0.9f, cap = StrokeCap.Round),
    )
    drawPath(
        path,
        Color.White.copy(alpha = ribbon.alpha * 0.35f),
        style = Stroke(width = ribbon.width * span * 0.16f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawOrbRim(
    spec: MixArtSpec,
    center: Offset,
    radius: Float,
    span: Float,
) {
    val palette = spec.palette
    drawCircle(
        Brush.linearGradient(
            listOf(palette.light.copy(alpha = 0.7f), Color.Transparent, palette.light.copy(alpha = 0.35f)),
            Offset(center.x - radius, center.y - radius),
            Offset(center.x + radius, center.y + radius),
        ),
        radius,
        center,
        style = Stroke(width = span * 0.008f),
    )
    val spot = center + Offset(spec.highlight.x * radius * 0.9f, spec.highlight.y * radius * 0.9f)
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), spot, radius * 0.32f),
        radius * 0.32f,
        spot,
    )
}

@Composable
fun MixArtwork(
    spec: MixArtSpec,
    modifier: Modifier = Modifier,
    shape: Shape = LumenTheme.shapes.md,
) {
    Box(modifier.clip(shape)) {
        Canvas(Modifier.matchParentSize()) { drawMixArt(spec) }
    }
}

@Composable
fun rememberMixArtSpec(
    seed: String,
    palette: ArtPalette,
    secondary: ArtPalette = palette,
    orbCenterX: Float = 0.5f,
): MixArtSpec = remember(seed, palette, secondary, orbCenterX) { MixArtGenerator.spec(seed, palette, secondary, orbCenterX) }
