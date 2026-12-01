package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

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

    private fun filtered(colour: FloatArray) = ColourVisionMatrix.apply(filter, colour[0], colour[1], colour[2])

    /** What a protanope sees: the Machado simulation, which works on linear light. */
    private fun seenByProtanope(srgb: FloatArray): FloatArray {
        val linear = FloatArray(3) { toLinear(srgb[it]) }
        val sim = ColourVisionMatrix.PROTANOPIA_SIMULATION
        return FloatArray(3) { row ->
            val value = sim[row * 3] * linear[0] + sim[row * 3 + 1] * linear[1] + sim[row * 3 + 2] * linear[2]
            toSrgb(value.coerceIn(0f, 1f))
        }
    }

    /** CIE76 colour difference in CIELAB (D65). */
    private fun deltaE(a: FloatArray, b: FloatArray): Float {
        val la = lab(a)
        val lb = lab(b)
        return sqrt((0 until 3).sumOf { ((la[it] - lb[it]) * (la[it] - lb[it])).toDouble() }).toFloat()
    }

    private fun lab(srgb: FloatArray): FloatArray {
        val r = toLinear(srgb[0])
        val g = toLinear(srgb[1])
        val b = toLinear(srgb[2])
        val x = (0.4124f * r + 0.3576f * g + 0.1805f * b) / 0.9505f
        val y = 0.2126f * r + 0.7152f * g + 0.0722f * b
        val z = (0.0193f * r + 0.1192f * g + 0.9505f * b) / 1.089f
        val fx = labF(x)
        val fy = labF(y)
        val fz = labF(z)
        return floatArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun labF(t: Float): Float =
        if (t > LAB_EPSILON) cbrt(t) else t / (3 * LAB_DELTA * LAB_DELTA) + 4f / 29f

    private fun contrast(a: FloatArray, b: FloatArray): Float {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private fun luminance(srgb: FloatArray): Float =
        0.2126f * toLinear(srgb[0]) + 0.7152f * toLinear(srgb[1]) + 0.0722f * toLinear(srgb[2])

    private fun toLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

    private fun toSrgb(c: Float): Float =
        if (c <= 0.0031308f) c * 12.92f else (1.055 * c.toDouble().pow(1 / 2.4) - 0.055).toFloat()

    private companion object {
        const val MAX_COEFFICIENT = 1.25f
        const val MIN_DELTA_E = 30f
        const val WCAG_AA = 4.5f
        const val LAB_DELTA = 6f / 29f
        val LAB_EPSILON = LAB_DELTA * LAB_DELTA * LAB_DELTA

        fun rgb(value: Int) = floatArrayOf(
            (value shr 16 and 0xFF) / 255f,
            (value shr 8 and 0xFF) / 255f,
            (value and 0xFF) / 255f
        )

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
