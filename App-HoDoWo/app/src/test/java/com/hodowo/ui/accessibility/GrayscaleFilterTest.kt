package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode
import com.hodowo.ui.accessibility.ColourScience.contrast
import com.hodowo.ui.accessibility.ColourScience.deltaE
import com.hodowo.ui.accessibility.ColourScience.rgb
import com.hodowo.ui.icon
import com.hodowo.ui.outlinePattern
import com.hodowo.viewmodel.ControlType
import com.hodowo.viewmodel.PartCompatibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The grayscale mode (#223) on the app's real palette: every colour loses its hue, text
 * stays WCAG AA, and the states whose colours become the same grey are told apart by
 * something other than colour. Colours come from Palette.kt and ExtendedColors.kt.
 */
class GrayscaleFilterTest {

    private val filter = ColourVisionMatrix.forMode(ColourVisionMode.GRAYSCALE)!!

    @Test
    fun everyColourBecomesAGrey() {
        (STATUS_COLOURS + BRAND_COLOURS).forEach { colour ->
            val (r, g, b) = filtered(colour).toList()
            assertEquals("red = green", r, g, 1e-5f)
            assertEquals("green = blue", g, b, 1e-5f)
        }
    }

    @Test
    fun whiteBlackAndGreysAreUnchanged() {
        listOf(0xFFFFFF, 0x000000, 0x757575, 0x333333).map(::rgb).forEach { grey ->
            val out = filtered(grey)
            (0 until 3).forEach { assertEquals(grey[it], out[it], 1e-3f) }
        }
    }

    @Test
    fun textStaysWcagAaInLightAndDarkThemes() {
        TEXT_PAIRS.forEach { (name, pair) ->
            val (foreground, background) = pair
            val ratio = contrast(filtered(foreground), filtered(background))
            assertTrue("$name: $ratio should be >= 4.5", ratio >= WCAG_AA)
        }
    }

    /**
     * Why grayscale needs more than colour: in the dark theme error, success and warning
     * become nearly the same grey, and so do the panel's dial and display. If one of
     * these pairs ever gets clearly apart, this test fails and the docs can be updated.
     */
    @Test
    fun theseStatesCollapseInGrayscaleSoTheyNeedAnotherCue() {
        COLLAPSING_PAIRS.forEach { (name, pair) ->
            val (first, second) = pair
            val difference = deltaE(filtered(first), filtered(second))
            assertTrue("$name: $difference should be < $JUST_NOTICEABLE_X2", difference < JUST_NOTICEABLE_X2)
        }
    }

    @Test
    fun everyPanelControlKindHasItsOwnOutlinePattern() {
        val patterns = ControlType.entries.map { it.outlinePattern()?.toList() }
        assertEquals("one pattern per kind", ControlType.entries.size, patterns.toSet().size)
    }

    @Test
    fun everyCompatibilityStateHasItsOwnIcon() {
        val icons = PartCompatibility.entries.map { it.icon() }
        assertEquals("one icon per state", PartCompatibility.entries.size, icons.toSet().size)
    }

    @Test
    fun grayscaleIsVisiblyDifferentFromNoFilter() {
        STATUS_COLOURS.forEach { colour ->
            assertTrue("differs from no filter", deltaE(filtered(colour), colour) >= MIN_VISIBLE_CHANGE)
        }
    }

    private fun filtered(colour: FloatArray) = ColourScience.filtered(filter, colour)

    private companion object {
        const val WCAG_AA = 4.5f
        const val JUST_NOTICEABLE_X2 = 5f
        const val MIN_VISIBLE_CHANGE = 10f

        val STATUS_COLOURS = listOf(0xBA1A1A, 0x146E35, 0x825100, 0xFFB4AB, 0x7DDC93, 0xFFB95F).map(::rgb)
        val BRAND_COLOURS = listOf(0x583AE2, 0xC8BFFF, 0xE5DEFF).map(::rgb)

        val TEXT_PAIRS = listOf(
            "error on white" to (rgb(0xBA1A1A) to rgb(0xFFFFFF)),
            "success on white" to (rgb(0x146E35) to rgb(0xFFFFFF)),
            "warning on light surface" to (rgb(0x825100) to rgb(0xF8F9FF)),
            "on error container" to (rgb(0x93000A) to rgb(0xFFDAD6)),
            "error on dark surface" to (rgb(0xFFB4AB) to rgb(0x141218)),
            "success on dark surface" to (rgb(0x7DDC93) to rgb(0x141218)),
            "warning on dark surface" to (rgb(0xFFB95F) to rgb(0x0E141B)),
            "white on brand" to (rgb(0xFFFFFF) to rgb(0x583AE2))
        )

        val COLLAPSING_PAIRS = listOf(
            "error/success dark" to (rgb(0xFFB4AB) to rgb(0x7DDC93)),
            "warning/error dark" to (rgb(0xFFB95F) to rgb(0xFFB4AB)),
            "warning/success dark" to (rgb(0xFFB95F) to rgb(0x7DDC93)),
            "panel dial/display light" to (rgb(0xE65100) to rgb(0x2E7D32)),
            "panel dial/display dark" to (rgb(0xFFB74D) to rgb(0xA5D6A7))
        )
    }
}
