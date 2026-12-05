package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode
import com.hodowo.ui.accessibility.ColourScience.contrast
import com.hodowo.ui.accessibility.ColourScience.deltaE
import com.hodowo.ui.accessibility.ColourScience.rgb
import com.hodowo.ui.accessibility.ColourScience.seenThrough
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The protanopia filter on the app's real palette (#220): error against success and
 * against neutral text, and the panel legend, look clearly different to a protanope,
 * and text stays WCAG AA.
 * Colours come from Palette.kt and ExtendedColors.kt.
 */
class ProtanopiaFilterTest {

    private val filter = ColourVisionMatrix.forMode(ColourVisionMode.PROTANOPIA)!!

    @Test
    fun theMatrixKeepsWhiteAndGreysAndStaysModerate() {
        val rgb = ColourVisionMatrix.PROTANOPIA_CORRECTION
        for (row in 0 until 3) {
            assertEquals("row $row sums to 1", 1f, rgb[row * 3] + rgb[row * 3 + 1] + rgb[row * 3 + 2], 1e-4f)
        }
        assertTrue("no extreme coefficient", rgb.all { abs(it) <= MAX_COEFFICIENT })
    }

    @Test
    fun confusablePairsAreClearlyApartForAProtanope() {
        CONFUSABLE_PAIRS.forEach { (name, pair) ->
            val (first, second) = pair
            val without = deltaE(seenByProtanope(first), seenByProtanope(second))
            val with = deltaE(seenByProtanope(filtered(first)), seenByProtanope(filtered(second)))
            assertTrue("$name: $with should be >= $MIN_DELTA_E", with >= MIN_DELTA_E)
            assertTrue("$name: $with should not be below the unfiltered $without", with >= without)
        }
    }

    @Test
    fun errorAndSuccessTextStayWcagAa() {
        TEXT_PAIRS.forEach { (name, pair) ->
            val (foreground, background) = pair
            val ratio = contrast(filtered(foreground), filtered(background))
            assertTrue("$name: $ratio should be >= 4.5", ratio >= WCAG_AA)
        }
    }

    private fun filtered(colour: FloatArray) = ColourScience.filtered(filter, colour)

    private fun seenByProtanope(srgb: FloatArray) = seenThrough(ColourVisionMatrix.PROTANOPIA_SIMULATION, srgb)

    private companion object {
        const val MAX_COEFFICIENT = 1.25f
        const val MIN_DELTA_E = 30f
        const val WCAG_AA = 4.5f

        val CONFUSABLE_PAIRS = listOf(
            "error/success light" to (rgb(0xBA1A1A) to rgb(0x1B8A3A)),
            "error/success dark" to (rgb(0xFFB4AB) to rgb(0x7DDC93)),
            "error container/success light" to (rgb(0xFFDAD6) to rgb(0x1B8A3A)),
            "panel dial/display light" to (rgb(0xE65100) to rgb(0x2E7D32)),
            "panel dial/display dark" to (rgb(0xFFB74D) to rgb(0xA5D6A7)),
            "panel button/switch light" to (rgb(0x1976D2) to rgb(0x8E24AA)),
            "panel button/switch dark" to (rgb(0x90CAF9) to rgb(0xCE93D8)),
            "error/outline light" to (rgb(0xBA1A1A) to rgb(0x707881)),
            "error/onSurfaceVariant light" to (rgb(0xBA1A1A) to rgb(0x3F4850)),
            "error/onSurfaceVariant dark" to (rgb(0xFFB4AB) to rgb(0xBFC7D2)),
            "error/onSurface dark" to (rgb(0xFFB4AB) to rgb(0xDDE3EE))
        )

        val TEXT_PAIRS = listOf(
            "error on white" to (rgb(0xBA1A1A) to rgb(0xFFFFFF)),
            "success on white" to (rgb(0x1B8A3A) to rgb(0xFFFFFF)),
            "on error container" to (rgb(0x93000A) to rgb(0xFFDAD6)),
            "error on dark surface" to (rgb(0xFFB4AB) to rgb(0x141218)),
            "success on dark surface" to (rgb(0x7DDC93) to rgb(0x141218)),
            "white on brand" to (rgb(0xFFFFFF) to rgb(0x583AE2))
        )
    }
}
