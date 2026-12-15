package com.lumen.music.core.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Stable
class BubbleInState(
    val animate: Boolean = true,
) {
    private val revealed = mutableSetOf<Any>()
    private val openedAt = System.nanoTime()

    internal fun claim(key: Any): Boolean = revealed.add(key) && System.nanoTime() - openedAt < ENTRANCE_NANOS

    fun reset() {
        revealed.clear()
    }

    private companion object {
        const val ENTRANCE_NANOS = 700_000_000L
    }
}

@Composable
fun rememberBubbleInState(vararg keys: Any?): BubbleInState {
    val reduceMotion = LocalReduceMotion.current
    return remember(reduceMotion, *keys) { BubbleInState(animate = !reduceMotion) }
}

fun Modifier.staggeredBubbleIn(
    index: Int,
    state: BubbleInState,
    key: Any = index,
): Modifier = this then StaggeredBubbleInElement(index, state, key)

private class StaggeredBubbleInElement(
    private val index: Int,
    private val state: BubbleInState,
    private val key: Any,
) : ModifierNodeElement<StaggeredBubbleInNode>() {
    override fun create(): StaggeredBubbleInNode = StaggeredBubbleInNode(index, state, key)

    override fun update(node: StaggeredBubbleInNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "staggeredBubbleIn"
        properties["index"] = index
    }

    override fun equals(other: Any?): Boolean =
        other is StaggeredBubbleInElement && other.index == index && other.state === state && other.key == key

    override fun hashCode(): Int {
        var result = index
        result = 31 * result + state.hashCode()
        result = 31 * result + key.hashCode()
        return result
    }
}

private class StaggeredBubbleInNode(
    private val index: Int,
    private val state: BubbleInState,
    private val key: Any,
) : Modifier.Node(),
    LayoutModifierNode {
    private val progress = Animatable(1f)

    override fun onAttach() {
        if (!state.claim(key)) return
        if (!state.animate) return
        coroutineScope.launch {
            progress.snapTo(0f)
            delay(STAGGER_MILLIS * index.coerceAtMost(MAX_STAGGERED))
            progress.animateTo(1f, LumenSprings.bubble())
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val value = progress.value
                val scale = START_SCALE + (1f - START_SCALE) * value
                scaleX = scale
                scaleY = scale
                alpha = value.coerceIn(0f, 1f)
            }
        }
    }

    private companion object {
        const val STAGGER_MILLIS = 28L
        const val MAX_STAGGERED = 10
        const val START_SCALE = 0.92f
    }
}
