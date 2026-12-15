package com.lumen.music.testutil

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

object AccessibilityAudit {
    fun controls(rule: ComposeTestRule): List<String> {
        val root = rule.onRoot().fetchSemanticsNode()
        val minimum = with(rule.density) { MIN_TARGET.toPx() } - TOLERANCE
        val dense = with(rule.density) { DENSE_TARGET.toPx() } - TOLERANCE
        val controls = root.flatten().filter { it.isControl() && it.isOnScreen(root) }
        return controls.flatMap { control ->
            val touchWidth = control.touchBoundsInRoot.width / control.scale()
            val effective = if (control.isPaddedTarget()) PADDED_TARGET else control.effectiveHeight(controls) / control.scale()
            listOfNotNull(
                "no label: ${control.describe()}".takeIf { control.spokenLabel().isBlank() },
                "narrow (${touchWidth.inDp(rule)}): ${control.describe()}".takeIf { touchWidth < minimum && !control.touchesEdge(root) },
                "short (${effective.inDp(rule)}): ${control.describe()}"
                    .takeIf { effective < dense && !control.touchesEdge(root) },
            )
        }
    }

    fun clippedText(rule: ComposeTestRule): List<String> {
        val root = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        return root.flatten().filter { it.isOnScreen(root) }.mapNotNull { node ->
            val layout = node.textLayout() ?: return@mapNotNull null
            val text = layout.layoutInput.text.text
            val overflow = layout.layoutInput.overflow
            val visible = node.boundsInRoot
            val cut =
                when {
                    text.isBlank() -> null
                    layout.ranOutOfHeight() -> "too tall"
                    layout.multiParagraph.height > layout.size.height + TOLERANCE -> "cut vertically"
                    overflow != TextOverflow.Ellipsis && layout.widestLine() > layout.size.width + TOLERANCE -> "cut horizontally"
                    visible.height < node.size.height - TOLERANCE && !node.scrolledOff(root) -> "cut by its container"
                    else -> null
                }
            cut?.let { "$it: \"$text\" [${node.tag()}]" }
        }
    }

    private fun SemanticsNode.flatten(): List<SemanticsNode> = listOf(this) + children.flatMap { it.flatten() }

    private fun SemanticsNode.isControl(): Boolean =
        SemanticsActions.OnClick in config || SemanticsActions.SetProgress in config || SemanticsProperties.ToggleableState in config

    private fun SemanticsNode.isPaddedTarget(): Boolean = SemanticsActions.SetText in config

    private fun SemanticsNode.isOnScreen(root: SemanticsNode): Boolean =
        boundsInRoot.width > 0f && boundsInRoot.height > 0f && boundsInRoot.overlaps(root.boundsInRoot)

    private fun SemanticsNode.spokenLabel(): String =
        listOfNotNull(
            config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
            config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
            config.getOrNull(SemanticsProperties.EditableText)?.text,
            config.getOrNull(SemanticsActions.OnClick)?.label,
        ).joinToString(" ").trim()

    private fun SemanticsNode.effectiveHeight(others: List<SemanticsNode>): Float {
        val mine = touchBoundsInRoot
        val own = unclipped()
        val neighbours = others.filter { it.id != id && !it.contains(this) && !contains(it) && sharesLayerWith(it) }.map { it.unclipped() }
        val overlapping = neighbours.filter { it.left < own.right && it.right > own.left }
        val top = overlapping.filter { it.bottom <= own.top + 1f }.maxOfOrNull { (it.bottom + own.top) / 2 } ?: mine.top
        val bottom = overlapping.filter { it.top >= own.bottom - 1f }.minOfOrNull { (it.top + own.bottom) / 2 } ?: mine.bottom
        return minOf(mine.bottom, bottom) - maxOf(mine.top, top)
    }

    private fun SemanticsNode.unclipped(): Rect =
        Rect(
            positionInRoot.x,
            positionInRoot.y,
            positionInRoot.x + size.width * scale(),
            positionInRoot.y + size.height * scale(),
        )

    private fun SemanticsNode.scale(): Float {
        val coordinates = layoutInfo.coordinates
        if (coordinates.size.height == 0) return 1f
        val drawn = coordinates.findRootCoordinates().localBoundingBoxOf(coordinates, clipBounds = false)
        return (drawn.height / coordinates.size.height).takeIf { it > 0f } ?: 1f
    }

    private fun SemanticsNode.sharesLayerWith(other: SemanticsNode): Boolean {
        val mine = scroller()
        val theirs = other.scroller()
        if (mine?.id == theirs?.id) return true
        val isOverMine = mine != null && mine.boundsInRoot.overlaps(other.boundsInRoot)
        val isUnderMine = theirs != null && theirs.boundsInRoot.overlaps(boundsInRoot)
        return !isOverMine && !isUnderMine
    }

    private fun SemanticsNode.scroller(): SemanticsNode? =
        generateSequence(parent) { it.parent }.lastOrNull { SemanticsProperties.VerticalScrollAxisRange in it.config }

    private fun SemanticsNode.contains(other: SemanticsNode): Boolean {
        val mine = unclipped().inflate(1f)
        val theirs = other.unclipped()
        return mine.left <= theirs.left && mine.right >= theirs.right && mine.top <= theirs.top && mine.bottom >= theirs.bottom
    }

    private fun SemanticsNode.touchesEdge(root: SemanticsNode): Boolean = scrolledOff(root)

    private fun SemanticsNode.scrolledOff(root: SemanticsNode): Boolean {
        val visible = boundsInRoot
        val full = unclipped()
        if (full.left < 0f || full.top < 0f || full.right > root.size.width || full.bottom > root.size.height) return true
        return generateSequence(parent) { it.parent }
            .filter { SemanticsActions.ScrollBy in it.config }
            .any { scroller ->
                val window = scroller.boundsInRoot
                full.top < window.top || full.bottom > window.bottom || full.left < window.left || full.right > window.right ||
                    visible.isEmpty
            }
    }

    private fun SemanticsNode.textLayout(): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.firstOrNull()
    }

    private fun TextLayoutResult.ranOutOfHeight(): Boolean =
        didOverflowHeight && lineCount < layoutInput.maxLines && layoutInput.overflow != TextOverflow.Ellipsis

    private fun TextLayoutResult.widestLine(): Float = (0 until lineCount).maxOfOrNull { getLineRight(it) - getLineLeft(it) } ?: 0f

    private fun SemanticsNode.tag(): String =
        generateSequence(this) { it.parent }.mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }.firstOrNull().orEmpty()

    private fun SemanticsNode.describe(): String = "\"${spokenLabel()}\" [${tag()}]"

    private fun Float.inDp(rule: ComposeTestRule): String = with(rule.density) { "${toDp().value.toInt()}dp" }

    private val MIN_TARGET = 48.dp
    private val DENSE_TARGET = 44.dp
    private const val PADDED_TARGET = Float.MAX_VALUE
    private const val TOLERANCE = 1.5f
}
