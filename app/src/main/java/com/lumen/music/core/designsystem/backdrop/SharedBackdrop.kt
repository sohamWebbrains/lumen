package com.lumen.music.core.designsystem.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil

@Stable
class SharedBackdrop internal constructor(
    internal val layer: GraphicsLayer,
) {
    internal var origin by mutableStateOf(Offset.Zero)

    init {
        layer.compositingStrategy = CompositingStrategy.Offscreen
    }

    internal fun record(
        scope: DrawScope,
        draw: DrawScope.() -> Unit,
    ) = with(scope) {
        val small =
            IntSize(
                ceil(size.width / DOWNSCALE).toInt().coerceAtLeast(1),
                ceil(size.height / DOWNSCALE).toInt().coerceAtLeast(1),
            )
        val full = size
        layer.record(this, layoutDirection, small) {
            scale(1f / DOWNSCALE, pivot = Offset.Zero) {
                val previous = drawContext.size
                drawContext.size = full
                draw()
                drawContext.size = previous
            }
        }
    }

    internal fun drawInto(
        scope: DrawScope,
        position: Offset,
    ) = with(scope) {
        translate(origin.x - position.x, origin.y - position.y) {
            scale(DOWNSCALE, pivot = Offset.Zero) { drawLayer(layer) }
        }
    }

    private companion object {
        const val DOWNSCALE = 4f
    }
}

val LocalSharedBackdrop = staticCompositionLocalOf<SharedBackdrop?> { null }

@Composable
fun rememberSharedBackdrop(): SharedBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { SharedBackdrop(layer) }
}

internal fun Modifier.sharedBackdrop(backdrop: SharedBackdrop): Modifier = this then SharedBackdropElement(backdrop)

private data class SharedBackdropElement(
    private val backdrop: SharedBackdrop,
) : ModifierNodeElement<SharedBackdropNode>() {
    override fun create(): SharedBackdropNode = SharedBackdropNode(backdrop)

    override fun update(node: SharedBackdropNode) {
        node.backdrop = backdrop
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "sharedBackdrop"
    }
}

private class SharedBackdropNode(
    var backdrop: SharedBackdrop,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {
    private var position = Offset.Zero

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val next = coordinates.positionInRoot()
        if (next == position) return
        position = next
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        backdrop.drawInto(this, position)
        drawContent()
    }
}
