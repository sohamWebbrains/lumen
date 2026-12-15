package com.lumen.music.core.motion

import androidx.compose.animation.core.animate
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

class ElasticOverscrollEffect(
    private val stretchEnabled: Boolean,
    private val hapticsEnabled: Boolean,
    private val bouncy: Boolean = true,
) : OverscrollEffect {
    private var pull by mutableStateOf(Offset.Zero)
    private var size = IntSize.Zero
    private var thresholdReached = false
    private val elasticNode = ElasticNode()

    val visualOffset: Offset
        get() =
            Offset(
                rubberBand(pull.x, size.width.toFloat()),
                rubberBand(pull.y, size.height.toFloat()),
            )

    override val isInProgress: Boolean
        get() = pull != Offset.Zero

    override val node: DelegatableNode
        get() = elasticNode

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        val relaxed = Offset(relax(delta.x, pull.x), relax(delta.y, pull.y))
        if (relaxed != Offset.Zero) pull += relaxed
        val afterRelax = delta - relaxed
        val consumedByScroll = performScroll(afterRelax)
        val leftover = afterRelax - consumedByScroll
        if (source == NestedScrollSource.UserInput && leftover != Offset.Zero) {
            pull += leftover
            checkThreshold()
            return delta
        }
        if (pull == Offset.Zero) thresholdReached = false
        return relaxed + consumedByScroll
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        val remaining = if (pull == Offset.Zero) performFling(velocity) else velocity
        val start = pull
        val bounceX = bounce(start.x, remaining.x)
        val bounceY = bounce(start.y, remaining.y)
        val spec = if (bouncy) LumenSprings.stretch<Float>() else LumenSprings.snappy()
        coroutineScope {
            if (start.x != 0f || abs(bounceX) > MIN_VELOCITY) {
                launch {
                    animate(start.x, 0f, bounceX, spec) { value, _ -> pull = pull.copy(x = value) }
                }
            }
            if (start.y != 0f || abs(bounceY) > MIN_VELOCITY) {
                launch {
                    animate(start.y, 0f, bounceY, spec) { value, _ -> pull = pull.copy(y = value) }
                }
            }
        }
        thresholdReached = false
    }

    private fun bounce(
        start: Float,
        velocity: Float,
    ): Float =
        when {
            !bouncy -> 0f
            start == 0f -> velocity * EDGE_BOUNCE
            else -> velocity
        }

    private fun relax(
        delta: Float,
        current: Float,
    ): Float {
        if (current == 0f || delta == 0f || sign(delta) == sign(current)) return 0f
        return if (abs(delta) >= abs(current)) -current else delta
    }

    private fun checkThreshold() {
        if (!hapticsEnabled || thresholdReached) return
        val visual = visualOffset
        val reached =
            abs(visual.y) > size.height * HAPTIC_FRACTION ||
                abs(visual.x) > size.width * HAPTIC_FRACTION
        if (reached && elasticNode.isAttached) {
            thresholdReached = true
            elasticNode.performThresholdHaptic()
        }
    }

    private inner class ElasticNode :
        Modifier.Node(),
        DrawModifierNode,
        LayoutAwareModifierNode,
        CompositionLocalConsumerModifierNode {
        override fun onRemeasured(size: IntSize) {
            this@ElasticOverscrollEffect.size = size
        }

        fun performThresholdHaptic() {
            currentValueOf(LocalView).performLumenHaptic(LumenHaptic.Threshold)
        }

        override fun ContentDrawScope.draw() {
            if (pull == Offset.Zero) {
                drawContent()
                return
            }
            val visual = visualOffset
            val width = size.width
            val height = size.height
            val scaleX = if (stretchEnabled) stretchScale(visual.x, width * STRETCH_RANGE) else 1f
            val scaleY = if (stretchEnabled) stretchScale(visual.y, height * STRETCH_RANGE) else 1f
            val pivot =
                Offset(
                    if (visual.x > 0f) 0f else width,
                    if (visual.y > 0f) 0f else height,
                )
            withTransform({
                translate(visual.x, visual.y)
                scale(scaleX, scaleY, pivot)
            }) {
                this@draw.drawContent()
            }
        }
    }

    private companion object {
        const val EDGE_BOUNCE = 0.35f
        const val MIN_VELOCITY = 50f
        const val HAPTIC_FRACTION = 0.12f
        const val STRETCH_RANGE = 0.3f
    }
}

data class LumenOverscrollFactory(
    val stretchEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bouncy: Boolean = true,
) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = ElasticOverscrollEffect(stretchEnabled, hapticsEnabled, bouncy)
}
