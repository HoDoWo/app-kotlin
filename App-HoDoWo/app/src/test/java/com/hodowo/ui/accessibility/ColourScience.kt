package com.hodowo.ui.accessibility

import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Colour maths shared by the filter tests: what a viewer with a colour-vision
 * deficiency sees, colour difference and WCAG contrast. Mirrors
 * scripts/colour-vision/tune_correction.py (with CIE76 instead of CIEDE2000).
 */
internal object ColourScience {

    private const val LAB_DELTA = 6f / 29f
    private val LAB_EPSILON = LAB_DELTA * LAB_DELTA * LAB_DELTA

    fun rgb(value: Int) = floatArrayOf(
        (value shr 16 and 0xFF) / 255f,
        (value shr 8 and 0xFF) / 255f,
        (value and 0xFF) / 255f
    )

    /** [colour] through a 4×5 colour matrix, clamped like the GPU does. */
    fun filtered(matrix: FloatArray, colour: FloatArray) =
        ColourVisionMatrix.apply(matrix, colour[0], colour[1], colour[2])

    /** What the viewer sees: a Machado [simulation], which works on linear light. */
    fun seenThrough(simulation: FloatArray, srgb: FloatArray): FloatArray {
        val linear = FloatArray(3) { toLinear(srgb[it]) }
        return FloatArray(3) { row ->
            val value = simulation[row * 3] * linear[0] + simulation[row * 3 + 1] * linear[1] +
                simulation[row * 3 + 2] * linear[2]
            toSrgb(value.coerceIn(0f, 1f))
        }
    }

    /** CIE76 colour difference in CIELAB (D65). */
    fun deltaE(a: FloatArray, b: FloatArray): Float {
        val la = lab(a)
        val lb = lab(b)
        return sqrt((0 until 3).sumOf { ((la[it] - lb[it]) * (la[it] - lb[it])).toDouble() }).toFloat()
    }

    fun contrast(a: FloatArray, b: FloatArray): Float {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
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

    private fun luminance(srgb: FloatArray): Float =
        0.2126f * toLinear(srgb[0]) + 0.7152f * toLinear(srgb[1]) + 0.0722f * toLinear(srgb[2])

    private fun toLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

    private fun toSrgb(c: Float): Float =
        if (c <= 0.0031308f) c * 12.92f else (1.055 * c.toDouble().pow(1 / 2.4) - 0.055).toFloat()
}
