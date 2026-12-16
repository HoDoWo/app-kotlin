package com.hodowo.ui.accessibility

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.UserPreferences

/**
 * The colour filter in use (#219), or null when there is none. Dialogs, bottom sheets
 * and menus are drawn in their own window, outside [ColourVisionFilter]: they read
 * this through [Modifier.windowColourVisionFilter] so they match the screen.
 */
val LocalColourVisionFilter = compositionLocalOf<ColorFilter?> { null }

/** How many screens have paused the app-wide filter ([PauseColourVisionFilter]). */
private val LocalColourVisionPauses = staticCompositionLocalOf<MutableIntState?> { null }

/**
 * Turns the app-wide filter off while the caller is shown (#225). The colour-vision
 * preview needs it: its "without filter" sample must really be unfiltered, and the
 * "with filter" sample applies the candidate filter itself with
 * [Modifier.colourVisionFilter], which would otherwise be applied on top of the
 * stored one. Dialogs follow, since [LocalColourVisionFilter] is null too.
 */
@Composable
fun PauseColourVisionFilter() {
    val pauses = LocalColourVisionPauses.current ?: return
    DisposableEffect(pauses) {
        pauses.intValue++
        onDispose { pauses.intValue-- }
    }
}

/**
 * The Compose colour filter for [mode], or null for none. The tint strength is limited
 * to [TintSafety.maxStrength] here, so a stored value from before the cap (or for a
 * deeper colour) can never take text below WCAG AA (#224).
 */
fun colourVisionColorFilter(mode: ColourVisionMode, tintArgb: Int, tintStrength: Float): ColorFilter? {
    val strength = if (mode == ColourVisionMode.TINT) TintSafety.safeStrength(tintArgb, tintStrength) else tintStrength
    return ColourVisionMatrix.forMode(mode, tintArgb, strength)
        ?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
}

/**
 * The single place the colour-vision filter is applied (#219): everything [content]
 * draws, including Coil images, the CameraX preview (a TextureView, see CameraScreen)
 * and the guide overlays, goes through one offscreen layer with the colour matrix.
 * It works the same from minSdk 24 (no RenderEffect needed), and with no filter
 * there is no layer at all, so the default costs nothing.
 *
 * Not covered, by design of Android: content drawn on its own surface (the AR camera
 * feed of SceneView, a SurfaceView) and the system bars. See docs/colour-vision.md.
 */
@Composable
fun ColourVisionFilter(preferences: UserPreferences, content: @Composable () -> Unit) {
    val stored = remember(preferences.colourVisionMode, preferences.colourTint, preferences.tintStrength) {
        colourVisionColorFilter(preferences.colourVisionMode, preferences.colourTint, preferences.tintStrength)
    }
    val pauses = remember { mutableIntStateOf(0) }
    val filter = if (pauses.intValue > 0) null else stored
    CompositionLocalProvider(LocalColourVisionFilter provides filter, LocalColourVisionPauses provides pauses) {
        // propagateMinConstraints: the app below is laid out exactly as without the Box.
        Box(Modifier.fillMaxSize().colourVisionFilter(filter), propagateMinConstraints = true) {
            content()
        }
    }
}

/**
 * Draws this element through [filter] (nothing changes when it is null). Inside the
 * main window the content is already filtered: applying it again would filter twice,
 * unless the screen has called [PauseColourVisionFilter].
 */
fun Modifier.colourVisionFilter(filter: ColorFilter?): Modifier =
    if (filter == null) {
        this
    } else {
        val paint = Paint().apply { colorFilter = filter }
        drawWithContent {
            drawContext.canvas.saveLayer(Rect(Offset.Zero, size), paint)
            drawContent()
            drawContext.canvas.restore()
        }
    }

/**
 * The colour-vision filter for content in its own window: dialogs, bottom sheets,
 * menus (#219). It reads [LocalColourVisionFilter] itself, so it is a plain modifier
 * and a change of mode redraws the dialog at once. Never use it in the main window.
 */
fun Modifier.windowColourVisionFilter(): Modifier = this then WindowColourVisionFilterElement

private data object WindowColourVisionFilterElement : ModifierNodeElement<WindowColourVisionFilterNode>() {
    override fun create() = WindowColourVisionFilterNode()
    override fun update(node: WindowColourVisionFilterNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "windowColourVisionFilter"
    }
}

private class WindowColourVisionFilterNode :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val paint = Paint()

    override fun ContentDrawScope.draw() {
        // Read during draw, so a new filter invalidates this node's drawing only.
        val filter = currentValueOf(LocalColourVisionFilter)
        if (filter == null) {
            drawContent()
            return
        }
        paint.colorFilter = filter
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), paint)
        drawContent()
        drawContext.canvas.restore()
    }
}
