package com.lumen.music.core.designsystem.backdrop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import com.lumen.music.core.designsystem.theme.GlassContrast
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.LocalReduceMotion
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val BACKDROP_PALETTE_MILLIS = 700
private const val ORB_LOOP_MILLIS = 40_000
private const val DRIFT_FRAME_MILLIS = 33L
private const val STATIC_TIME = 0.3f

private class Orb(
    val anchorX: Float,
    val anchorY: Float,
    val driftX: Float,
    val driftY: Float,
    val radius: Float,
    val speed: Int,
    val phase: Float,
    val slot: Int,
)

private val Orbs =
    listOf(
        Orb(0.82f, 0.12f, 0.10f, 0.05f, 0.55f, 1, 0.00f, 0),
        Orb(0.10f, 0.42f, 0.08f, 0.10f, 0.50f, 2, 0.35f, 1),
        Orb(0.70f, 0.78f, 0.12f, 0.06f, 0.60f, 1, 0.60f, 2),
        Orb(0.30f, 0.95f, 0.10f, 0.04f, 0.40f, 2, 0.15f, 3),
        Orb(0.50f, 0.30f, 0.14f, 0.08f, 0.28f, 1, 0.80f, 0),
    )

@Composable
fun LumenBackdrop(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    shared: SharedBackdrop = rememberSharedBackdrop(),
) {
    val colors = LumenTheme.colors
    val palette = LocalArtworkPalette.current
    val reduceMotion = LocalReduceMotion.current
    val hazeState = LocalHazeState.current
    val animation = tween<Color>(BACKDROP_PALETTE_MILLIS)
    val slotColors =
        listOf(palette.vibrant, palette.darkVibrant, palette.lightVibrant, palette.muted).map { source ->
            if (colors.isDark) source else lerp(source, Color.White, LIGHT_MIX)
        }
    val first by animateColorAsState(slotColors[0], animation, label = "backdropVibrant")
    val second by animateColorAsState(slotColors[1], animation, label = "backdropDark")
    val third by animateColorAsState(slotColors[2], animation, label = "backdropLight")
    val fourth by animateColorAsState(slotColors[3], animation, label = "backdropMuted")
    val time = rememberOrbTime(reduceMotion, animated)
    val orbAlphas =
        remember(palette, colors) {
            val alpha = if (colors.isDark) DARK_ORB_ALPHA else LIGHT_ORB_ALPHA
            slotColors.map { GlassContrast.readableWash(it, alpha, colors) }
        }
    val sourceModifier = if (hazeState != null) Modifier.hazeSource(hazeState, zIndex = 0f) else Modifier
    Canvas(
        modifier
            .fillMaxSize()
            .then(sourceModifier)
            .onGloballyPositioned { shared.origin = it.positionInRoot() }
            .testTag(BACKDROP_TAG),
    ) {
        shared.record(this) {
            drawRect(Brush.verticalGradient(0f to colors.bgDeep, MESH_SPLIT to colors.bgBase, 1f to colors.bgBase))
            colors.meshBlobs.forEachIndexed { index, blob ->
                val center = Offset(size.width * MeshX[index], size.height * MeshY[index])
                drawGlow(blob.copy(alpha = if (colors.isDark) DARK_MESH_ALPHA else LIGHT_MESH_ALPHA), center, size.width * MESH_RADIUS)
            }
            val orbColors = listOf(first, second, third, fourth)
            val t = time.value
            Orbs.forEach { orb ->
                val angle = 2f * PI.toFloat() * (t * orb.speed + orb.phase)
                val center =
                    Offset(
                        size.width * (orb.anchorX + orb.driftX * sin(angle)),
                        size.height * (orb.anchorY + orb.driftY * cos(angle)),
                    )
                val color = orbColors[orb.slot]
                drawGlow(color.copy(alpha = orbAlphas[orb.slot]), center, size.width * orb.radius)
            }
        }
        shared.drawInto(this, shared.origin)
    }
}

@Composable
private fun rememberOrbTime(
    reduceMotion: Boolean,
    animated: Boolean,
): State<Float> {
    val time = remember { mutableFloatStateOf(if (reduceMotion) STATIC_TIME else 0f) }
    if (animated && !reduceMotion) {
        LaunchedEffect(Unit) {
            val loop = ORB_LOOP_MILLIS.toLong()
            val offset = (time.floatValue * loop).toLong()
            val start = withInfiniteAnimationFrameMillis { it }
            while (isActive) {
                delay(DRIFT_FRAME_MILLIS)
                withInfiniteAnimationFrameMillis { now -> time.floatValue = ((now - start + offset) % loop) / loop.toFloat() }
            }
        }
    }
    return time
}

private fun DrawScope.drawGlow(
    color: Color,
    center: Offset,
    radius: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

const val BACKDROP_TAG = "lumen_backdrop"
private const val MESH_SPLIT = 0.55f
private const val MESH_RADIUS = 0.9f
private const val LIGHT_MIX = 0.6f
private const val DARK_MESH_ALPHA = 0.45f
private const val LIGHT_MESH_ALPHA = 0.85f
private const val DARK_ORB_ALPHA = 0.38f
private const val LIGHT_ORB_ALPHA = 0.55f
private val MeshX = floatArrayOf(0.95f, 0.0f, 0.6f)
private val MeshY = floatArrayOf(0.05f, 0.55f, 1.0f)
