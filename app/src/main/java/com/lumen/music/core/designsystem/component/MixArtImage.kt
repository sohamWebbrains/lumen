package com.lumen.music.core.designsystem.component

import android.util.LruCache
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val LocalArtPrerendering = compositionLocalOf { true }

private data class MixArtKey(
    val spec: MixArtSpec,
    val size: IntSize,
)

private object MixArtImages {
    private const val MAX_BYTES = 24 * 1024 * 1024
    private const val BYTES_PER_PIXEL = 4
    private const val MAX_PIXELS = 1_500_000

    private val images =
        object : LruCache<MixArtKey, ImageBitmap>(MAX_BYTES) {
            override fun sizeOf(
                key: MixArtKey,
                value: ImageBitmap,
            ): Int = value.width * value.height * BYTES_PER_PIXEL
        }

    operator fun get(key: MixArtKey): ImageBitmap? = images[key]

    fun canHold(size: IntSize): Boolean = size.width > 0 && size.height > 0 && size.width * size.height <= MAX_PIXELS

    suspend fun render(key: MixArtKey): ImageBitmap =
        images[key] ?: withContext(Dispatchers.Default) {
            MixArtGenerator
                .bitmap(key.spec, key.size.width, key.size.height)
                .also { it.prepareToDraw() }
                .also { images.put(key, it) }
        }
}

fun Modifier.mixArt(
    spec: MixArtSpec,
    covered: Boolean = false,
): Modifier = this then MixArtElement(spec, covered)

private data class MixArtElement(
    private val spec: MixArtSpec,
    private val covered: Boolean,
) : ModifierNodeElement<MixArtNode>() {
    override fun create(): MixArtNode = MixArtNode(spec, covered)

    override fun update(node: MixArtNode) = node.update(spec, covered)

    override fun InspectorInfo.inspectableProperties() {
        name = "mixArt"
    }
}

private class MixArtNode(
    private var spec: MixArtSpec,
    private var covered: Boolean,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var image: ImageBitmap? = null
    private var imageSize = IntSize.Zero
    private var requested = IntSize.Zero
    private var rendering: Job? = null

    fun update(
        spec: MixArtSpec,
        covered: Boolean,
    ) {
        if (spec != this.spec) forget()
        this.spec = spec
        this.covered = covered
        invalidateDraw()
    }

    override fun onDetach() = forget()

    private fun forget() {
        rendering?.cancel()
        rendering = null
        image = null
        imageSize = IntSize.Zero
        requested = IntSize.Zero
    }

    override fun ContentDrawScope.draw() {
        if (!covered) {
            val pixels = IntSize(size.width.toInt(), size.height.toInt())
            val ready = imageFor(pixels)
            if (ready != null) drawImage(ready) else drawMixArt(spec)
        }
        drawContent()
    }

    private fun imageFor(size: IntSize): ImageBitmap? {
        if (!currentValueOf(LocalArtPrerendering) || !MixArtImages.canHold(size)) return null
        if (imageSize != size) {
            image = MixArtImages[MixArtKey(spec, size)]
            imageSize = size
        }
        if (image == null) request(size)
        return image
    }

    private fun request(size: IntSize) {
        if (requested == size) return
        requested = size
        rendering?.cancel()
        val key = MixArtKey(spec, size)
        rendering =
            coroutineScope.launch {
                delay(STEADY_SIZE_MILLIS)
                image = MixArtImages.render(key)
                imageSize = size
                invalidateDraw()
            }
    }

    private companion object {
        const val STEADY_SIZE_MILLIS = 80L
    }
}
