package com.hodowo.ui.components

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Visible keyboard focus (#227). With a hardware keyboard, a D-pad or switch access, the
 * element that has the focus gets a ring: a thick line in the brand colour with a thin
 * line in the surface colour inside, so it shows on light, dark and coloured backgrounds.
 */
@Immutable
data class FocusRingColors(val ring: Color, val inner: Color)

/** The colours of the ring, from the theme; provided by [ProvideFocusRing]. */
val LocalFocusRingColors = staticCompositionLocalOf { FocusRingColors(ring = Color(0xFF1A56DB), inner = Color.White) }

private val RingWidth = 3.dp
private val InnerWidth = 1.dp
private val RowCornerRadius = 12.dp
private val PillUpTo = 56.dp

/**
 * Gives every `clickable`, `selectable` and `toggleable` that uses the default indication
 * a focus ring, on top of the theme's ripple. Material components that pass their own
 * ripple (buttons, icon buttons, text fields) keep Material's focus state; add
 * [focusRing] to the ones whose state layer alone is too faint.
 */
@Composable
fun ProvideFocusRing(content: @Composable () -> Unit) {
    val colors = FocusRingColors(ring = MaterialTheme.colorScheme.primary, inner = MaterialTheme.colorScheme.surface)
    val base = LocalIndication.current
    val indication = remember(base) { FocusRingIndication(base) }
    CompositionLocalProvider(LocalFocusRingColors provides colors, LocalIndication provides indication, content = content)
}

/** The theme's indication (the ripple) plus the focus ring. */
class FocusRingIndication(private val base: Indication?) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        FocusRingIndicationNode(interactionSource, (base as? IndicationNodeFactory)?.create(interactionSource))

    override fun equals(other: Any?): Boolean = other is FocusRingIndication && other.base == base
    override fun hashCode(): Int = base.hashCode()
}

private class FocusRingIndicationNode(
    private val interactionSource: InteractionSource,
    baseNode: DelegatableNode?
) : DelegatingNode(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var focused = false

    init {
        baseNode?.let { delegate(it) }
    }

    override fun onAttach() {
        coroutineScope.launch {
            var focusCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focusCount++
                    is FocusInteraction.Unfocus -> focusCount = (focusCount - 1).coerceAtLeast(0)
                }
                val now = focusCount > 0
                if (now != focused) {
                    focused = now
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (focused) drawFocusRing(currentValueOf(LocalFocusRingColors), shape = null)
    }
}

/**
 * A focus ring for one element, for Material components that use their own ripple
 * (IconButton, Surface with onClick...). Put it before the component's own modifiers.
 * [shape] is the shape of the ring; by default a pill that follows the element.
 */
fun Modifier.focusRing(shape: Shape = CircleShape): Modifier = this then FocusRingElement(shape)

private data class FocusRingElement(val shape: Shape) : ModifierNodeElement<FocusRingNode>() {
    override fun create() = FocusRingNode(shape)
    override fun update(node: FocusRingNode) {
        node.shape = shape
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusRing"
        properties["shape"] = shape
    }
}

private class FocusRingNode(var shape: Shape) :
    Modifier.Node(), FocusEventModifierNode, DrawModifierNode, CompositionLocalConsumerModifierNode {
    private var focused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (focusState.isFocused != focused) {
            focused = focusState.isFocused
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (focused) drawFocusRing(currentValueOf(LocalFocusRingColors), shape)
    }
}

/** Draws the ring inside the bounds, so a clip of the element does not hide it. */
private fun DrawScope.drawFocusRing(colors: FocusRingColors, shape: Shape?) {
    val ring = RingWidth.toPx()
    val inner = InnerWidth.toPx()
    strokeShape(shape, colors.ring, inset = ring / 2, width = ring)
    strokeShape(shape, colors.inner, inset = ring + inner / 2, width = inner)
}

private fun DrawScope.strokeShape(shape: Shape?, color: Color, inset: Float, width: Float) {
    val inner = Size((size.width - 2 * inset).coerceAtLeast(0f), (size.height - 2 * inset).coerceAtLeast(0f))
    if (shape == null) {
        // Unknown shape (the default indication): a pill on small controls (they are
        // usually clipped round), rounded corners on rows and cards.
        val radius = if (inner.minDimension <= PillUpTo.toPx()) inner.minDimension / 2 else RowCornerRadius.toPx()
        drawRoundRect(color, Offset(inset, inset), inner, CornerRadius(radius, radius), style = Stroke(width))
        return
    }
    val outline = shape.createOutline(inner, layoutDirection, this)
    translate(inset, inset) {
        when (outline) {
            is Outline.Rectangle -> drawRect(color, outline.rect.topLeft, outline.rect.size, style = Stroke(width))
            else -> drawPath(Path().apply { addOutline(outline) }, color, style = Stroke(width))
        }
    }
}
