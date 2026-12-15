package com.lumen.music.feature.equalizer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.theme.LumenColors
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.isLargeText
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.domain.audio.EqCurve
import com.lumen.music.domain.audio.EqMath

@Composable
internal fun ResponsePlot(
    bands: List<Float>,
    modifier: Modifier = Modifier,
) {
    Row(modifier.padding(vertical = if (isLargeText()) LABEL_OVERHANG else 0.dp)) {
        GridLabels()
        ResponseCurve(bands, Modifier.weight(1f).height(CURVE_HEIGHT))
    }
}

@Composable
private fun GridLabels() {
    val labels = listOf("+${EqMath.BAND_LIMIT_DB.toInt()}", "0", "$MINUS${EqMath.BAND_LIMIT_DB.toInt()}")
    Box(Modifier.width(ResponsePlotGutter.withText()).height(CURVE_HEIGHT).clearAndSetSemantics {}) {
        labels.forEachIndexed { index, label ->
            val center = CURVE_INSET + (CURVE_HEIGHT - CURVE_INSET * 2) * index / (labels.size - 1)
            Box(Modifier.offset(y = center - GRID_LABEL / 2).height(GRID_LABEL).wrapContentHeight(unbounded = true)) {
                Text(
                    label,
                    style = LumenTheme.typography.captionSmall,
                    color = LumenTheme.colors.textSecondary,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ResponseCurve(
    bands: List<Float>,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    val motion = LumenTheme.motion
    val points =
        bands.map { gain ->
            val shown by animateFloatAsState(gain, motion.stretch(), label = "curvePoint")
            shown
        }
    Canvas(modifier) {
        drawGrid(points.size, colors)
        drawCurve(points, colors)
    }
}

private fun DrawScope.columnX(
    position: Float,
    count: Int,
): Float = size.width * (position + CENTER) / count

private fun DrawScope.gainY(gain: Float): Float {
    val inset = CURVE_INSET.toPx()
    val share = (gain.coerceIn(-EqMath.BAND_LIMIT_DB, EqMath.BAND_LIMIT_DB) + EqMath.BAND_LIMIT_DB) / (EqMath.BAND_LIMIT_DB * 2f)
    return size.height - inset - (size.height - inset * 2f) * share
}

private fun DrawScope.drawGrid(
    count: Int,
    colors: LumenColors,
) {
    val line = colors.trackInactive
    val width = GRID_WIDTH.toPx()
    listOf(EqMath.BAND_LIMIT_DB, 0f, -EqMath.BAND_LIMIT_DB).forEach { gain ->
        drawLine(line, Offset(0f, gainY(gain)), Offset(size.width, gainY(gain)), width)
    }
    repeat(count) { index ->
        val x = columnX(index.toFloat(), count)
        drawLine(line, Offset(x, 0f), Offset(x, size.height), width)
    }
}

private fun DrawScope.drawCurve(
    points: List<Float>,
    colors: LumenColors,
) {
    if (points.size < 2) return
    val path = Path()
    val samples = (points.size - 1) * SAMPLES
    for (sample in 0..samples) {
        val position = sample.toFloat() / SAMPLES
        val x = columnX(position, points.size)
        val y = gainY(EqCurve.valueAt(points, position))
        if (sample == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    CurveGlow.forEach { (width, alpha) ->
        drawPath(
            path,
            colors.accentGlow.copy(alpha = alpha),
            style = Stroke(width.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
    drawPath(path, colors.active, style = Stroke(CURVE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    points.forEachIndexed { index, gain ->
        drawCircle(colors.eyebrow, POINT.toPx(), Offset(columnX(index.toFloat(), points.size), gainY(gain)))
    }
}

internal val ResponsePlotGutter = 22.dp
private const val CENTER = 0.5f
private const val SAMPLES = 16
private val CurveGlow = listOf(9.dp to 0.10f, 5.dp to 0.18f)
private val CURVE_HEIGHT = 152.dp
private val CURVE_INSET = 14.dp
private val CURVE_WIDTH = 2.dp
private val GRID_WIDTH = 0.75.dp
private val GRID_LABEL = 18.dp
private val LABEL_OVERHANG = 10.dp
private val POINT = 3.5.dp
