package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode

/**
 * The colour-vision engine (#219): one 4×5 colour matrix per [ColourVisionMode], in the
 * row-major layout of `android.graphics.ColorMatrix` and Compose `ColorMatrix`
 * (rows R, G, B, A; columns R, G, B, A, offset). Pure Kotlin, so it is unit tested
 * on the JVM; [ColourVisionFilter] turns it into a filter over the whole app.
 *
 * Protanopia, deuteranopia and tritanopia are *correction* filters (daltonisation):
 * the information a person with that deficiency cannot see is moved into channels
 * they can, so red/green (or blue/yellow) states stay apart. All three are tuned for
 * the app's palette ([PROTANOPIA_CORRECTION], #220; [DEUTERANOPIA_CORRECTION], #221;
 * [TRITANOPIA_CORRECTION], #222); grayscale is done in #223 and the tint in #224.
 */
object ColourVisionMatrix {

    /** Number of floats in a 4×5 colour matrix. */
    const val SIZE = 20

    /** Rec. 709 luminance weights, the same that WCAG contrast uses. */
    internal val LUMA = floatArrayOf(0.2126f, 0.7152f, 0.0722f)

    /**
     * Machado, Oliveira & Fernandes (2009) simulation matrices at full severity:
     * how a person with each deficiency sees an sRGB colour.
     */
    internal val PROTANOPIA_SIMULATION = floatArrayOf(
        0.152286f, 1.052583f, -0.204868f,
        0.114503f, 0.786281f, 0.099216f,
        -0.003882f, -0.048116f, 1.051998f
    )
    internal val DEUTERANOPIA_SIMULATION = floatArrayOf(
        0.367322f, 0.860646f, -0.227968f,
        0.280085f, 0.672501f, 0.047413f,
        -0.011820f, 0.042940f, 0.968881f
    )
    internal val TRITANOPIA_SIMULATION = floatArrayOf(
        1.255528f, -0.076749f, -0.178779f,
        -0.078411f, 0.930809f, 0.147602f,
        0.004733f, 0.691367f, 0.303900f
    )

    /**
     * Protanopia correction tuned for the app's palette (#220), on sRGB values as the
     * GPU applies it. Red and green are kept almost as they are and the red/green
     * difference a protanope cannot see is moved into blue, which they can.
     *
     * Found by `scripts/colour-vision/tune_correction.py protanopia`: it maximises how different
     * the app's confusable pairs (error against success and against neutral text and
     * outlines, the panel legend) and generic red/green
     * confusion pairs (Ishihara-like) look through the Machado simulation, with every
     * row summing to 1 (white and greys unchanged), WCAG AA kept for error and success
     * text, mean drift of the 24 ColorChecker colours at most 8 dE2000 (photos stay
     * natural) and coefficients within ±1.25. See docs/colour-vision.md for results.
     */
    internal val PROTANOPIA_CORRECTION = floatArrayOf(
        0.6612f, -0.1778f, 0.5166f,
        0.1328f, 0.9169f, -0.0497f,
        -0.7423f, 0.8871f, 0.8552f
    )

    /**
     * Deuteranopia correction tuned for the app's palette (#221), on sRGB values as the
     * GPU applies it. Red is kept, green is rebuilt from red and green, and part of the
     * red/green difference a deuteranope cannot see goes into blue.
     *
     * Found by `scripts/colour-vision/tune_correction.py deuteranopia`, with the same
     * pairs and limits as [PROTANOPIA_CORRECTION] plus the orange warning (tertiary)
     * against error and success: those are maximised too, except warning/error in the
     * light theme, which is only kept at least as distinct as without the filter.
     * Warning text keeps WCAG AA as well. See docs/colour-vision.md for results.
     */
    internal val DEUTERANOPIA_CORRECTION = floatArrayOf(
        0.8967f, 0.0074f, 0.0959f,
        0.4764f, 0.3733f, 0.1503f,
        -0.2283f, 0.3440f, 0.8843f
    )

    /**
     * Tritanopia correction tuned for the app's palette (#222), on sRGB values as the
     * GPU applies it. Blue is kept; the blue/yellow difference a tritanope cannot see
     * goes into red (blue lowers it, green raises it), and red is taken out of green,
     * so the brand violet, amber highlights, blue and green move apart.
     *
     * Found by `scripts/colour-vision/tune_correction.py tritanopia`, with tritanopia's
     * own pairs: links and the brand violet against text, success and error, the
     * sponsored label, discount badge and rating star, and the panel legend. It replaces
     * #219's generic blue/yellow daltonisation, which made violet text and the
     * sponsored label fail WCAG AA (2.95 and 2.04) and shifted the brand colours by
     * 45 dE2000. Lavender links against grey text in the dark theme stay close: no
     * matrix separates them without undoing the rest, so links are underlined.
     * See docs/colour-vision.md for results.
     */
    internal val TRITANOPIA_CORRECTION = floatArrayOf(
        1.2232f, 0.1907f, -0.4139f,
        -0.2898f, 1.2221f, 0.0677f,
        -0.0892f, 0.0382f, 1.0510f
    )

    private val IDENTITY_3 = floatArrayOf(
        1f, 0f, 0f,
        0f, 1f, 0f,
        0f, 0f, 1f
    )

    /**
     * The matrix for [mode], or null for [ColourVisionMode.NONE] so callers draw
     * without any extra layer. [tintArgb] and [tintStrength] (0..1) are only used by
     * [ColourVisionMode.TINT].
     */
    fun forMode(mode: ColourVisionMode, tintArgb: Int = 0, tintStrength: Float = 0f): FloatArray? =
        when (mode) {
            ColourVisionMode.NONE -> null
            ColourVisionMode.PROTANOPIA -> toColorMatrix(PROTANOPIA_CORRECTION)
            ColourVisionMode.DEUTERANOPIA -> toColorMatrix(DEUTERANOPIA_CORRECTION)
            ColourVisionMode.TRITANOPIA -> toColorMatrix(TRITANOPIA_CORRECTION)
            ColourVisionMode.GRAYSCALE -> toColorMatrix(grayscale())
            ColourVisionMode.TINT -> tint(tintArgb, tintStrength)?.let(::toColorMatrix)
        }

    /** Applies a 4×5 [matrix] to one opaque sRGB colour (channels 0..1), clamped like the GPU does. */
    fun apply(matrix: FloatArray, red: Float, green: Float, blue: Float): FloatArray {
        require(matrix.size == SIZE) { "A colour matrix has $SIZE values, not ${matrix.size}" }
        val rgb = floatArrayOf(red, green, blue)
        return FloatArray(3) { row ->
            val base = row * 5
            // The offset column is in 0..255 units in Android's ColorMatrix.
            val value = matrix[base] * rgb[0] + matrix[base + 1] * rgb[1] + matrix[base + 2] * rgb[2] +
                matrix[base + 3] + matrix[base + 4] / 255f
            value.coerceIn(0f, 1f)
        }
    }

    /** Every channel becomes the luminance, so lightness (and contrast) is kept. */
    internal fun grayscale(): FloatArray = FloatArray(9) { LUMA[it % 3] }

    /**
     * The colour tint (#224): (1 − s) · colour + s · luminance · tint / luminance(tint).
     * Every colour moves towards the tint's hue but keeps its luminance, and WCAG
     * contrast depends only on luminance, so text keeps its contrast until a channel
     * clips at 1 (near-white backgrounds). [TintSafety] caps the strength where that
     * would take any text below AA. Null when there is nothing to blend (strength 0)
     * or the tint has no light to normalise by (black).
     */
    internal fun tint(tintArgb: Int, strength: Float): FloatArray? {
        val s = strength.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: return null
        if (s == 0f) return null
        val tint = floatArrayOf(
            (tintArgb shr 16 and 0xFF) / 255f,
            (tintArgb shr 8 and 0xFF) / 255f,
            (tintArgb and 0xFF) / 255f
        )
        val tintLuminance = LUMA[0] * tint[0] + LUMA[1] * tint[1] + LUMA[2] * tint[2]
        if (tintLuminance <= 0f) return null
        return FloatArray(9) { index ->
            val row = index / 3
            val column = index % 3
            (1 - s) * IDENTITY_3[index] + s * tint[row] / tintLuminance * LUMA[column]
        }
    }

    /** A 3×3 RGB matrix as a 4×5 colour matrix that keeps alpha and adds no offset. */
    internal fun toColorMatrix(rgb: FloatArray): FloatArray = floatArrayOf(
        rgb[0], rgb[1], rgb[2], 0f, 0f,
        rgb[3], rgb[4], rgb[5], 0f, 0f,
        rgb[6], rgb[7], rgb[8], 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}
