package com.lumen.music.core.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class BubbleDepth(
    val scaleX: Float,
    val scaleY: Float,
) {
    Subtle(0.98f, 0.96f),
    Regular(0.96f, 0.92f),
    Deep(0.92f, 0.88f),
}

class BubblyPressNode(
    private var interactionSource: InteractionSource,
    private var depth: BubbleDepth,
    private var haptics: Boolean,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private val scaleX = Animatable(1f)
    private val scaleY = Animatable(1f)
    private var collectJob: Job? = null
    private var pressJob: Job? = null

    override val shouldAutoInvalidate: Boolean = false

    override fun onAttach() {
        startCollecting()
    }

    fun update(
        interactionSource: InteractionSource,
        depth: BubbleDepth,
        haptics: Boolean,
    ) {
        this.depth = depth
        this.haptics = haptics
        if (this.interactionSource != interactionSource) {
            this.interactionSource = interactionSource
            collectJob?.cancel()
            if (isAttached) startCollecting()
        }
    }

    private fun startCollecting() {
        collectJob =
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> onPress()
                        is PressInteraction.Release -> onRelease()
                        is PressInteraction.Cancel -> onRelease()
                    }
                }
            }
    }

    private fun onPress() {
        if (haptics) currentValueOf(LocalView).performLumenHaptic(LumenHaptic.Tick)
        val reduce = currentValueOf(LocalReduceMotion)
        val targetX = if (reduce) REDUCED_SCALE else depth.scaleX
        val targetY = if (reduce) REDUCED_SCALE else depth.scaleY
        pressJob =
            coroutineScope.launch {
                launch { scaleX.animateTo(targetX, LumenSprings.snappy()) }
                launch { scaleY.animateTo(targetY, LumenSprings.snappy()) }
            }
    }

    private fun onRelease() {
        val reduce = currentValueOf(LocalReduceMotion)
        val previous = pressJob
        coroutineScope.launch {
            previous?.join()
            val spec = if (reduce) LumenSprings.snappy<Float>() else LumenSprings.bubble()
            launch { scaleX.animateTo(1f, spec) }
            launch { scaleY.animateTo(1f, spec) }
        }
    }

    override fun ContentDrawScope.draw() {
        val sx = scaleX.value
        val sy = scaleY.value
        if (sx == 1f && sy == 1f) {
            drawContent()
        } else {
            scale(sx, sy) { this@draw.drawContent() }
        }
    }

    private companion object {
        const val REDUCED_SCALE = 0.98f
    }
}

class BubblyIndication(
    private val depth: BubbleDepth = BubbleDepth.Regular,
    private val haptics: Boolean = true,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = BubblyPressNode(interactionSource, depth, haptics)

    override fun equals(other: Any?): Boolean = other is BubblyIndication && other.depth == depth && other.haptics == haptics

    override fun hashCode(): Int = 31 * depth.hashCode() + haptics.hashCode()

    companion object {
        val Subtle = BubblyIndication(BubbleDepth.Subtle)
        val Regular = BubblyIndication(BubbleDepth.Regular)
        val Deep = BubblyIndication(BubbleDepth.Deep)
    }
}

private class BubblyPressElement(
    private val interactionSource: InteractionSource,
    private val depth: BubbleDepth,
    private val haptics: Boolean,
) : ModifierNodeElement<BubblyPressNode>() {
    override fun create(): BubblyPressNode = BubblyPressNode(interactionSource, depth, haptics)

    override fun update(node: BubblyPressNode) {
        node.update(interactionSource, depth, haptics)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "bubblyPress"
        properties["depth"] = depth
    }

    override fun equals(other: Any?): Boolean =
        other is BubblyPressElement &&
            other.interactionSource == interactionSource &&
            other.depth == depth &&
            other.haptics == haptics

    override fun hashCode(): Int {
        var result = interactionSource.hashCode()
        result = 31 * result + depth.hashCode()
        result = 31 * result + haptics.hashCode()
        return result
    }
}

fun Modifier.bubblyPress(
    interactionSource: InteractionSource,
    depth: BubbleDepth = BubbleDepth.Regular,
    haptics: Boolean = true,
): Modifier = this then BubblyPressElement(interactionSource, depth, haptics)

fun Modifier.bubblyClickable(
    onClick: () -> Unit,
    depth: BubbleDepth = BubbleDepth.Regular,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
): Modifier =
    clickable(
        interactionSource = interactionSource,
        indication = BubblyIndication(depth),
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = onClick,
    )
