package com.hodowo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.OrderStatus
import com.hodowo.ui.accessibility.ColourScience
import com.hodowo.ui.accessibility.ColourVisionMatrix
import com.hodowo.ui.components.fieldMessageIcon
import com.hodowo.ui.components.selectedChipIconVector
import com.hodowo.ui.components.selectionOutlineWidth
import com.hodowo.ui.components.starIcon
import com.hodowo.ui.theme.DarkColors
import com.hodowo.ui.theme.LightColors
import com.hodowo.ui.theme.OverlayBrand
import com.hodowo.ui.theme.extendedPalette
import com.hodowo.viewmodel.ListingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No state is told apart by colour alone (#229): each state fixed in #229 has a cue that
 * is not a colour (an icon, a tick, a thicker outline or ring), and that cue is the same
 * in every colour-vision mode, while the colours themselves can collapse.
 * The inventory is in docs/colour-only-inventory.md.
 */
class ColourOnlyCuesTest {

    @Test
    fun everyOrderStatusHasItsOwnIcon() {
        val icons = OrderStatus.entries.map { it.icon() }
        assertEquals("one icon per order status", OrderStatus.entries.size, icons.toSet().size)
    }

    @Test
    fun everyListingStatusHasItsOwnIcon() {
        val icons = ListingStatus.entries.map { it.icon() }
        assertEquals("one icon per listing status", ListingStatus.entries.size, icons.toSet().size)
    }

    @Test
    fun anEmptyStarHasAnotherShapeThanAFilledOne() {
        assertNotEquals(starIcon(filled = true), starIcon(filled = false))
    }

    @Test
    fun onlyASelectedChipHasATick() {
        assertNotNull(selectedChipIconVector(selected = true))
        assertNull(selectedChipIconVector(selected = false))
    }

    @Test
    fun onlyAnErrorMessageHasAnErrorIcon() {
        assertNotNull(fieldMessageIcon(isError = true))
        assertNull(fieldMessageIcon(isError = false))
    }

    @Test
    fun aSelectedItemHasAThickerOutline() {
        assertTrue(selectionOutlineWidth(selected = true) > selectionOutlineWidth(selected = false))
    }

    @Test
    fun theChosenGuidePinHasAThickerRingAndLine() {
        assertTrue(pinRingWidth(selected = true) > pinRingWidth(selected = false))
        assertTrue(pinLineWidth(selected = true) > pinLineWidth(selected = false))
    }

    @Test
    fun inEveryColourVisionModeEachFixedStateKeepsItsNonColourCue() {
        ColourVisionMode.entries.forEach { mode ->
            STATES.forEach { state ->
                // The cue does not depend on the mode: it is a shape, not a colour.
                assertEquals("${state.name} ($mode): one cue per state", state.cues.size, state.cues.toSet().size)
            }
        }
    }

    @Test
    fun someOfTheseStatesCollapseWithoutHueSoTheCueIsNeeded() {
        // Recorded so that the cues are not removed as "unnecessary": in at least one mode
        // the colours of a state pair become (almost) the same.
        val collapsing = MODES.flatMap { mode ->
            val matrix = ColourVisionMatrix.forMode(mode)
            STATES.filter { state ->
                val seen = state.colours.map { colour ->
                    val rgb = ColourScience.rgb(colour.toArgb() and RGB_MASK)
                    if (matrix == null) rgb else ColourScience.filtered(matrix, rgb)
                }
                seen.indices.any { i -> seen.indices.any { j -> i < j && ColourScience.deltaE(seen[i], seen[j]) < JUST_NOTICEABLE_X2 } }
            }.map { "${it.name} in $mode" }
        }
        assertTrue("some state pair collapses: $collapsing", collapsing.isNotEmpty())
    }

    /** A state group of #229: its colours (light theme unless said) and its non-colour cues. */
    private data class StateGroup(val name: String, val colours: List<Color>, val cues: List<Any?>)

    private companion object {
        const val JUST_NOTICEABLE_X2 = 5f
        const val RGB_MASK = 0xFFFFFF
        const val PILL_TINT = 0.12f
        val MODES = listOf(
            ColourVisionMode.NONE,
            ColourVisionMode.PROTANOPIA,
            ColourVisionMode.DEUTERANOPIA,
            ColourVisionMode.TRITANOPIA,
            ColourVisionMode.GRAYSCALE
        )

        private val light = extendedPalette(dark = false, highContrast = false)
        private val dark = extendedPalette(dark = true, highContrast = false)

        val STATES = listOf(
            StateGroup(
                "order status pill",
                listOf(LightColors.secondaryContainer, Color(0xFFFFDDB8), LightColors.errorContainer, LightColors.errorContainer, LightColors.surfaceContainerHigh),
                listOf(OrderStatus.PAID, OrderStatus.PENDING, OrderStatus.FAILED, OrderStatus.CANCELLED, OrderStatus.UNKNOWN).map { it.icon() }
            ),
            StateGroup(
                "listing status pill",
                listOf(
                    LightColors.primary.copy(alpha = PILL_TINT).compositeOver(Color.White),
                    LightColors.secondary.copy(alpha = PILL_TINT).compositeOver(Color.White)
                ),
                listOf(ListingStatus.ACTIVE.icon(), ListingStatus.SOLD.icon())
            ),
            StateGroup("rating star", listOf(light.rating, LightColors.outlineVariant), listOf(starIcon(true), starIcon(false))),
            StateGroup(
                "form message, dark",
                listOf(DarkColors.error, DarkColors.onSurfaceVariant),
                listOf(fieldMessageIcon(true), fieldMessageIcon(false))
            ),
            StateGroup(
                "selected step / thumbnail / chat",
                listOf(light.primaryFixed, LightColors.surfaceContainerLowest),
                listOf(selectionOutlineWidth(true), selectionOutlineWidth(false))
            ),
            StateGroup(
                "selected step, dark",
                listOf(dark.primaryFixed, DarkColors.surface),
                listOf(selectionOutlineWidth(true), selectionOutlineWidth(false))
            ),
            StateGroup(
                "filter chip",
                listOf(LightColors.primary.copy(alpha = PILL_TINT).compositeOver(Color.White), LightColors.surface),
                listOf(selectedChipIconVector(true), selectedChipIconVector(false))
            ),
            StateGroup(
                "guide pin",
                listOf(OverlayBrand, OverlayBrand.copy(alpha = 0.85f).compositeOver(Color.White)),
                listOf(pinRingWidth(true), pinRingWidth(false))
            )
        )
    }
}
