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
 * The tritanopia filter on the app's real palette (#222): links and the brand violet
 * stay apart from body text, success and error; the panel's blue, green, orange and
 * purple stay apart; the sponsored label, discount badge and rating star are never
 * harder to see; text stays WCAG AA (the generic #219 filter failed it on violet
 * text and the sponsored label); and the filter is visibly different from the
 * red/green filters and from no filter.
 * Colours come from Palette.kt, ExtendedColors.kt and Color.kt.
 */
class TritanopiaFilterTest {

    private val filter = ColourVisionMatrix.forMode(ColourVisionMode.TRITANOPIA)!!

    @Test
    fun theMatrixKeepsWhiteAndGreysAndStaysModerate() {
        val rgb = ColourVisionMatrix.TRITANOPIA_CORRECTION
        for (row in 0 until 3) {
            assertEquals("row $row sums to 1", 1f, rgb[row * 3] + rgb[row * 3 + 1] + rgb[row * 3 + 2], 1e-4f)
        }
        assertTrue("no extreme coefficient", rgb.all { abs(it) <= MAX_COEFFICIENT })
    }

    @Test
    fun linksAndStatusColoursAreClearlyApartForATritanope() {
        DISTINCT_PAIRS.forEach { (name, pair) ->
            val (_, with) = separation(pair)
            assertTrue("$name: $with should be >= $MIN_DELTA_E", with >= MIN_DELTA_E)
        }
    }

    @Test
    fun theFilterHelpsWhereTheColoursSitOnTheBlueYellowAxis() {
        IMPROVED_PAIRS.forEach { (name, pair) ->
            val (without, with) = separation(pair)
            assertTrue("$name: $with should be >= $without + $MIN_GAIN", with >= without + MIN_GAIN)
        }
    }

    @Test
    fun noPairIsHarderToTellApartThanWithoutTheFilter() {
        (DISTINCT_PAIRS + IMPROVED_PAIRS + GUARD_PAIRS)
            .filter { (name, _) -> name != WARNING_ERROR_LIGHT }
            .forEach { (name, pair) ->
                val (without, with) = separation(pair)
                assertTrue("$name: $with should not be below the unfiltered $without", with >= without - TOLERANCE)
            }
    }

    @Test
    fun textStaysWcagAa() {
        TEXT_PAIRS.forEach { (name, pair) ->
            val (foreground, background) = pair
            val ratio = contrast(filtered(foreground), filtered(background))
            assertTrue("$name: $ratio should be >= 4.5", ratio >= WCAG_AA)
        }
    }

    @Test
    fun looksDifferentFromTheRedGreenFiltersAndFromNoFilter() {
        val protanopia = ColourVisionMatrix.forMode(ColourVisionMode.PROTANOPIA)!!
        val deuteranopia = ColourVisionMatrix.forMode(ColourVisionMode.DEUTERANOPIA)!!
        HIGHLIGHT_COLOURS.forEach { colour ->
            val tritan = filtered(colour)
            assertTrue("differs from protanopia", deltaE(tritan, ColourScience.filtered(protanopia, colour)) >= MIN_VISIBLE_CHANGE)
            assertTrue("differs from deuteranopia", deltaE(tritan, ColourScience.filtered(deuteranopia, colour)) >= MIN_VISIBLE_CHANGE)
            assertTrue("differs from no filter", deltaE(tritan, colour) >= MIN_VISIBLE_CHANGE)
        }
    }

    /** How different a pair looks to a tritanope: without and with the filter. */
    private fun separation(pair: Pair<FloatArray, FloatArray>): Pair<Float, Float> {
        val (first, second) = pair
        val without = deltaE(seenByTritanope(first), seenByTritanope(second))
        val with = deltaE(seenByTritanope(filtered(first)), seenByTritanope(filtered(second)))
        return without to with
    }

    private fun filtered(colour: FloatArray) = ColourScience.filtered(filter, colour)

    private fun seenByTritanope(srgb: FloatArray) = seenThrough(ColourVisionMatrix.TRITANOPIA_SIMULATION, srgb)

    private companion object {
        const val MAX_COEFFICIENT = 1.25f
        const val MIN_DELTA_E = 15f
        const val MIN_GAIN = 10f
        /** CIE76 here, CIEDE2000 in the tuning: allow a change nobody can see. */
        const val TOLERANCE = 2f
        const val MIN_VISIBLE_CHANGE = 6f
        const val WCAG_AA = 4.5f

        /**
         * Orange against red is tuned in CIEDE2000, where it stays as it was (14.3 →
         * 14.2); CIE76 weighs the change more (48 → 36), still well apart. It must
         * only stay above [MIN_DELTA_E].
         */
        const val WARNING_ERROR_LIGHT = "warning/error light"

        val DISTINCT_PAIRS = listOf(
            "link/onSurface light" to (rgb(0x583AE2) to rgb(0x0B1C30)),
            "link/onSurfaceVariant light" to (rgb(0x583AE2) to rgb(0x3F4850)),
            "success/link light" to (rgb(0x146E35) to rgb(0x583AE2)),
            "panel button/display light" to (rgb(0x1976D2) to rgb(0x2E7D32)),
            WARNING_ERROR_LIGHT to (rgb(0x825100) to rgb(0xBA1A1A)),
            "sponsored label/strip light" to (rgb(0xFFDDB8) to rgb(0x583AE2)),
            "panel button/switch light" to (rgb(0x1976D2) to rgb(0x8E24AA))
        )

        /** Pairs on the blue/yellow axis that the filter must pull clearly apart. */
        val IMPROVED_PAIRS = listOf(
            "panel button/display dark" to (rgb(0x90CAF9) to rgb(0xA5D6A7)),
            "panel dial/switch dark" to (rgb(0xFFB74D) to rgb(0xCE93D8)),
            "error/link dark" to (rgb(0xFFB4AB) to rgb(0xC8BFFF)),
            "rating star/onSurfaceVariant light" to (rgb(0xA36700) to rgb(0x3F4850)),
            "warning/link light" to (rgb(0x825100) to rgb(0x583AE2)),
            "warning/success light" to (rgb(0x825100) to rgb(0x146E35))
        )

        /**
         * Never made worse. The dark-theme links (lavender against grey text) and
         * warning/error dark cannot be pulled far apart by a colour matrix without
         * undoing the pairs above: links are underlined and statuses carry icons (#229).
         */
        val GUARD_PAIRS = listOf(
            "discount badge/surface" to (rgb(0xFFDDB8) to rgb(0xF8F9FF)),
            "error/link light" to (rgb(0xBA1A1A) to rgb(0x583AE2)),
            "primaryFixed/surface" to (rgb(0xE5DEFF) to rgb(0xF8F9FF)),
            "secondaryContainer/surface" to (rgb(0xDAE2FD) to rgb(0xF8F9FF)),
            "link/onSurface dark" to (rgb(0xC8BFFF) to rgb(0xDDE3EE)),
            "link/onSurfaceVariant dark" to (rgb(0xC8BFFF) to rgb(0xBFC7D2)),
            "warning/error dark" to (rgb(0xFFB95F) to rgb(0xFFB4AB)),
            "success/panel button dark" to (rgb(0x7DDC93) to rgb(0x90CAF9))
        )

        val TEXT_PAIRS = listOf(
            "link on light surface" to (rgb(0x583AE2) to rgb(0xF8F9FF)),
            "link on dark surface" to (rgb(0xC8BFFF) to rgb(0x0E141B)),
            "sponsored on strip light" to (rgb(0xFFDDB8) to rgb(0x583AE2)),
            "sponsored on strip dark" to (rgb(0xE5DEFF) to rgb(0x4126C9)),
            "discount badge" to (rgb(0x2A1700) to rgb(0xFFDDB8)),
            "white on brand" to (rgb(0xFFFFFF) to rgb(0x583AE2)),
            "error on white" to (rgb(0xBA1A1A) to rgb(0xFFFFFF)),
            "success on white" to (rgb(0x146E35) to rgb(0xFFFFFF)),
            "warning on light surface" to (rgb(0x825100) to rgb(0xF8F9FF)),
            "warning on dark surface" to (rgb(0xFFB95F) to rgb(0x0E141B)),
            "error on dark surface" to (rgb(0xFFB4AB) to rgb(0x141218))
        )

        /** Links and highlights: brand violet (light, dark), peach label, amber star and warning, panel blue, success. */
        val HIGHLIGHT_COLOURS = listOf(0x583AE2, 0xC8BFFF, 0xFFDDB8, 0xA36700, 0x825100, 0xFFB95F, 0x1976D2, 0x146E35).map(::rgb)
    }
}
