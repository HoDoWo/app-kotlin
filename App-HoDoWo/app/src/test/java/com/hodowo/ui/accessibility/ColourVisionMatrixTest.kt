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
    fun tintAtFullStrengthIsMonochromeInTheTintColour() {
        val matrix = matrixFor(ColourVisionMode.TINT, strength = 1f)
        val out = apply(matrix, white)
        assertArrayEquals(rgb(AMBER), out, 0.01f)
    }

    @Test
    fun tintStrengthIsClampedAndBlendsLinearly() {
        val half = apply(matrixFor(ColourVisionMode.TINT, strength = 0.5f), white)
        val tint = rgb(AMBER)
        for (channel in 0 until 3) assertEquals(0.5f + 0.5f * tint[channel], half[channel], 0.01f)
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

    private fun rgb(value: Int) = floatArrayOf(
        (value shr 16 and 0xFF) / 255f,
        (value shr 8 and 0xFF) / 255f,
        (value and 0xFF) / 255f
    )

    private companion object {
        const val AMBER = 0xFFFFC107.toInt()
    }
}
