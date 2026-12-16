package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class ColourVisionMatrixTest {

    private val white = floatArrayOf(1f, 1f, 1f)
    private val black = floatArrayOf(0f, 0f, 0f)
    private val grey = floatArrayOf(0.5f, 0.5f, 0.5f)
    private val errorRed = rgb(0xB3261E)
    private val successGreen = rgb(0x2E7D32)

    @Test
    fun noneHasNoMatrixSoNoLayerIsDrawn() {
        assertNull(ColourVisionMatrix.forMode(ColourVisionMode.NONE))
    }

    @Test
    fun everyOtherModeIsAFullColourMatrixThatKeepsAlpha() {
        ColourVisionMode.entries.filter { it != ColourVisionMode.NONE }.forEach { mode ->
            val matrix = matrixFor(mode)
            assertEquals("$mode size", ColourVisionMatrix.SIZE, matrix.size)
            assertArrayEquals("$mode alpha row", floatArrayOf(0f, 0f, 0f, 1f, 0f), matrix.copyOfRange(15, 20), 0f)
            assertTrue("$mode has finite values", matrix.all { it.isFinite() })
        }
    }

    @Test
    fun everyModeKeepsWhiteWhiteAndBlackBlackExceptTheTint() {
        listOf(
            ColourVisionMode.PROTANOPIA,
            ColourVisionMode.DEUTERANOPIA,
            ColourVisionMode.TRITANOPIA,
            ColourVisionMode.GRAYSCALE
        ).forEach { mode ->
            val matrix = matrixFor(mode)
            assertArrayEquals("$mode white", white, apply(matrix, white), 0.02f)
            assertArrayEquals("$mode black", black, apply(matrix, black), 0f)
        }
    }

    @Test
    fun grayscaleUsesLuminanceSoEveryChannelIsEqual() {
        val out = apply(matrixFor(ColourVisionMode.GRAYSCALE), errorRed)
        assertEquals(out[0], out[1], 1e-6f)
        assertEquals(out[1], out[2], 1e-6f)
        val luma = 0.2126f * errorRed[0] + 0.7152f * errorRed[1] + 0.0722f * errorRed[2]
        assertEquals(luma, out[0], 1e-5f)
    }

    @Test
    fun redGreenCorrectionsKeepErrorAndSuccessFurtherApartForTheViewer() {
        // What a protanope / deuteranope sees, before and after the correction.
        listOf(
            ColourVisionMode.PROTANOPIA to ColourVisionMatrix.PROTANOPIA_SIMULATION,
            ColourVisionMode.DEUTERANOPIA to ColourVisionMatrix.DEUTERANOPIA_SIMULATION
        ).forEach { (mode, simulation) ->
            val seen = ColourVisionMatrix.toColorMatrix(simulation)
            val before = distance(apply(seen, errorRed), apply(seen, successGreen))
            val corrected = matrixFor(mode)
            val after = distance(
                apply(seen, apply(corrected, errorRed)),
                apply(seen, apply(corrected, successGreen))
            )
            assertTrue("$mode: $after should be > $before", after > before)
        }
    }

    @Test
    fun theThreeCorrectionsAreDifferentFromEachOther() {
        val protan = matrixFor(ColourVisionMode.PROTANOPIA)
        val deutan = matrixFor(ColourVisionMode.DEUTERANOPIA)
        val tritan = matrixFor(ColourVisionMode.TRITANOPIA)
        assertTrue(maxDifference(protan, deutan) > 0.05f)
        assertTrue(maxDifference(protan, tritan) > 0.05f)
        assertTrue(maxDifference(deutan, tritan) > 0.05f)
    }

    @Test
    fun tintAtZeroStrengthIsNoFilter() {
        assertNull(ColourVisionMatrix.forMode(ColourVisionMode.TINT, AMBER, 0f))
        assertNull(ColourVisionMatrix.forMode(ColourVisionMode.TINT, AMBER, Float.NaN))
    }

    @Test
    fun tintAtFullStrengthGivesEveryColourTheTintHueAtItsOwnLuminance() {
        val matrix = matrixFor(ColourVisionMode.TINT, strength = 1f)
        val tint = rgb(AMBER)
        val tintLuminance = luma(tint)
        val out = apply(matrix, grey)
        for (channel in 0 until 3) assertEquals(0.5f * tint[channel] / tintLuminance, out[channel], 0.01f)
    }

    @Test
    fun tintKeepsTheLuminanceOfColoursThatDoNotClip() {
        val matrix = matrixFor(ColourVisionMode.TINT, strength = 0.8f)
        listOf(grey, errorRed, rgb(0x3F4850), rgb(0x583AE2)).forEach { colour ->
            val out = apply(matrix, colour)
            if (out.all { it > 0f && it < 1f }) assertEquals(luma(colour), luma(out), 1e-4f)
        }
    }

    @Test
    fun aBlackTintHasNoHueAndIsNoFilter() {
        assertNull(ColourVisionMatrix.forMode(ColourVisionMode.TINT, 0xFF000000.toInt(), 0.5f))
    }

    @Test
    fun tintStrengthIsClampedAndBlendsLinearly() {
        val half = apply(matrixFor(ColourVisionMode.TINT, strength = 0.5f), grey)
        val tint = rgb(AMBER)
        val tintLuminance = luma(tint)
        for (channel in 0 until 3) assertEquals(0.25f + 0.25f * tint[channel] / tintLuminance, half[channel], 0.01f)
        assertArrayEquals(
            matrixFor(ColourVisionMode.TINT, strength = 1f),
            matrixFor(ColourVisionMode.TINT, strength = 7f),
            0f
        )
    }

    @Test
    fun applyClampsLikeTheGpu() {
        val boost = ColourVisionMatrix.toColorMatrix(floatArrayOf(2f, 0f, 0f, 0f, 2f, 0f, 0f, 0f, -1f))
        assertArrayEquals(floatArrayOf(1f, 1f, 0f), apply(boost, white), 0f)
    }

    private fun matrixFor(mode: ColourVisionMode, strength: Float = 0.3f): FloatArray =
        assertNotNullAndGet(ColourVisionMatrix.forMode(mode, AMBER, strength))

    private fun assertNotNullAndGet(matrix: FloatArray?): FloatArray {
        assertNotNull(matrix)
        return matrix!!
    }

    private fun apply(matrix: FloatArray, colour: FloatArray) =
        ColourVisionMatrix.apply(matrix, colour[0], colour[1], colour[2])

    private fun distance(a: FloatArray, b: FloatArray): Float =
        (0 until 3).sumOf { ((a[it] - b[it]) * (a[it] - b[it])).toDouble() }.toFloat()

    private fun maxDifference(a: FloatArray, b: FloatArray): Float =
        a.indices.fold(0f) { acc, i -> max(acc, abs(a[i] - b[i])) }

    /** The luminance the tint keeps: Rec. 709 weights on the values the GPU sees. */
    private fun luma(colour: FloatArray) =
        ColourVisionMatrix.LUMA[0] * colour[0] + ColourVisionMatrix.LUMA[1] * colour[1] + ColourVisionMatrix.LUMA[2] * colour[2]

    private fun rgb(value: Int) = floatArrayOf(
        (value shr 16 and 0xFF) / 255f,
        (value shr 8 and 0xFF) / 255f,
        (value and 0xFF) / 255f
    )

    private companion object {
        /** The amber preset (#224). */
        const val AMBER = 0xFFFFCC80.toInt()
    }
}
