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
 * The deuteranopia filter on the app's real palette (#221): green success, red error
 * and orange warning, error against neutral text, and the panel legend look clearly
 * different to a deuteranope; text stays WCAG AA; and the filter is visibly
 * different from protanopia and from no filter.
 * Colours come from Palette.kt and ExtendedColors.kt.
 */
class DeuteranopiaFilterTest {

    private val filter = ColourVisionMatrix.forMode(ColourVisionMode.DEUTERANOPIA)!!

    @Test
    fun theMatrixKeepsWhiteAndGreysAndStaysModerate() {
        val rgb = ColourVisionMatrix.DEUTERANOPIA_CORRECTION
        for (row in 0 until 3) {
            assertEquals("row $row sums to 1", 1f, rgb[row * 3] + rgb[row * 3 + 1] + rgb[row * 3 + 2], 1e-4f)
        }
        assertTrue("no extreme coefficient", rgb.all { abs(it) <= MAX_COEFFICIENT })
    }

    @Test
    fun confusablePairsAreClearlyApartAndNeverCloserThanWithoutTheFilter() {
        CONFUSABLE_PAIRS.forEach { (name, pair) ->
            val (without, with) = separation(pair)
            assertTrue("$name: $with should be >= $MIN_DELTA_E", with >= MIN_DELTA_E)
            assertTrue("$name: $with should not be below the unfiltered $without", with >= without)
        }
    }

    @Test
    fun warningStaysApartFromErrorAndSuccess() {
        WARNING_PAIRS.forEach { (name, pair) ->
            val (_, with) = separation(pair)
            assertTrue("$name: $with should be >= $MIN_DELTA_E", with >= MIN_DELTA_E)
        }
        // Nearly one colour for everyone (#825100 against #BA1A1A): it may not reach
        // MIN_DELTA_E, but the filter must make it clearly easier to tell apart.
        val (without, with) = separation(rgb(0x825100) to rgb(0xBA1A1A))
        assertTrue("warning/error light: $with should be >= $without + $MIN_GAIN", with >= without + MIN_GAIN)
    }

    @Test
    fun statusAndBrandTextStayWcagAa() {
        TEXT_PAIRS.forEach { (name, pair) ->
            val (foreground, background) = pair
            val ratio = contrast(filtered(foreground), filtered(background))
            assertTrue("$name: $ratio should be >= 4.5", ratio >= WCAG_AA)
        }
    }

    @Test
    fun looksDifferentFromProtanopiaAndFromNoFilter() {
        val protanopia = ColourVisionMatrix.forMode(ColourVisionMode.PROTANOPIA)!!
        STATUS_COLOURS.forEach { colour ->
            val deutan = filtered(colour)
            val protan = ColourScience.filtered(protanopia, colour)
            assertTrue("differs from protanopia", deltaE(deutan, protan) >= MIN_VISIBLE_CHANGE)
            assertTrue("differs from no filter", deltaE(deutan, colour) >= MIN_VISIBLE_CHANGE)
        }
    }

    /** How different a pair looks to a deuteranope: without and with the filter. */
    private fun separation(pair: Pair<FloatArray, FloatArray>): Pair<Float, Float> {
        val (first, second) = pair
        val without = deltaE(seenByDeuteranope(first), seenByDeuteranope(second))
        val with = deltaE(seenByDeuteranope(filtered(first)), seenByDeuteranope(filtered(second)))
        return without to with
    }

    private fun filtered(colour: FloatArray) = ColourScience.filtered(filter, colour)

    private fun seenByDeuteranope(srgb: FloatArray) = seenThrough(ColourVisionMatrix.DEUTERANOPIA_SIMULATION, srgb)

    private companion object {
        const val MAX_COEFFICIENT = 1.25f
        const val MIN_DELTA_E = 25f
        const val MIN_GAIN = 8f
        const val MIN_VISIBLE_CHANGE = 10f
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

        /** Orange warning is the theme's tertiary colour. */
        val WARNING_PAIRS = listOf(
            "warning/success light" to (rgb(0x825100) to rgb(0x1B8A3A)),
            "warning/success dark" to (rgb(0xFFB95F) to rgb(0x7DDC93)),
            "warning/error dark" to (rgb(0xFFB95F) to rgb(0xFFB4AB))
        )

        val TEXT_PAIRS = listOf(
            "error on white" to (rgb(0xBA1A1A) to rgb(0xFFFFFF)),
            "success on white" to (rgb(0x1B8A3A) to rgb(0xFFFFFF)),
            "on error container" to (rgb(0x93000A) to rgb(0xFFDAD6)),
            "error on dark surface" to (rgb(0xFFB4AB) to rgb(0x141218)),
            "success on dark surface" to (rgb(0x7DDC93) to rgb(0x141218)),
            "warning on light surface" to (rgb(0x825100) to rgb(0xF8F9FF)),
            "warning on dark surface" to (rgb(0xFFB95F) to rgb(0x0E141B)),
            "white on brand" to (rgb(0xFFFFFF) to rgb(0x583AE2))
        )

        val STATUS_COLOURS = listOf(0xBA1A1A, 0x1B8A3A, 0x825100, 0xFFB4AB, 0x7DDC93, 0xFFB95F).map(::rgb)
    }
}
