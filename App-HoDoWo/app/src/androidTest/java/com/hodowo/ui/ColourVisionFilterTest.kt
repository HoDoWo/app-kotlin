package com.hodowo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.UserPreferences
import com.hodowo.ui.accessibility.ColourVisionFilter
import com.hodowo.ui.accessibility.ColourVisionMatrix
import com.hodowo.ui.accessibility.TintSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * The colour-vision filter on real rendering (#219): what is drawn under
 * [ColourVisionFilter] comes out of the GPU with each mode's matrix applied.
 *
 * Run on a device: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class ColourVisionFilterTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun noFilterDrawsTheOriginalColour() {
        val pixel = render(ColourVisionMode.NONE)
        assertColour(ERROR_RED, pixel)
    }

    @Test
    fun everyModeDrawsWhatItsMatrixSays() {
        ColourVisionMode.entries.filter { it != ColourVisionMode.NONE }.forEach { mode ->
            val matrix = ColourVisionMatrix.forMode(mode, TINT, TINT_STRENGTH)!!
            val expected = ColourVisionMatrix.apply(matrix, ERROR_RED.red, ERROR_RED.green, ERROR_RED.blue)
            val pixel = render(mode)
            assertColour(Color(expected[0], expected[1], expected[2]), pixel, mode.name)
            assertNotEquals("$mode changes the colour", ERROR_RED, pixel)
        }
    }

    @Test
    fun aTintAboveTheReadableLimitIsDrawnAtTheLimit() {
        strength = 1f
        val matrix = ColourVisionMatrix.forMode(ColourVisionMode.TINT, TINT, TintSafety.maxStrength(TINT))!!
        val expected = ColourVisionMatrix.apply(matrix, ERROR_RED.red, ERROR_RED.green, ERROR_RED.blue)
        assertColour(Color(expected[0], expected[1], expected[2]), render(ColourVisionMode.TINT), "capped tint")
    }

    @Test
    fun grayscaleHasNoHue() {
        val pixel = render(ColourVisionMode.GRAYSCALE)
        assertTrue(abs(pixel.red - pixel.green) < TOLERANCE && abs(pixel.green - pixel.blue) < TOLERANCE)
    }

    private var mode by mutableStateOf(ColourVisionMode.NONE)
    private var strength by mutableStateOf(TINT_STRENGTH)
    private var started = false

    /** Draws the swatch under [newMode]; the content is set once and the mode changed after. */
    private fun render(newMode: ColourVisionMode): Color {
        mode = newMode
        if (!started) {
            started = true
            rule.setContent {
                ColourVisionFilter(UserPreferences(colourVisionMode = mode, colourTint = TINT, tintStrength = strength)) {
                    Box(Modifier.size(48.dp).background(ERROR_RED).testTag(SWATCH))
                }
            }
        }
        rule.waitForIdle()
        return centre(rule.onNodeWithTag(SWATCH).captureToImage())
    }

    private fun centre(image: ImageBitmap): Color = image.toPixelMap()[image.width / 2, image.height / 2]

    private fun assertColour(expected: Color, actual: Color, label: String = "") {
        assertEquals("$label red", expected.red, actual.red, TOLERANCE)
        assertEquals("$label green", expected.green, actual.green, TOLERANCE)
        assertEquals("$label blue", expected.blue, actual.blue, TOLERANCE)
    }

    private companion object {
        val ERROR_RED = Color(0xFFB3261E)
        /** The amber preset; 0.5 is inside its readable range, so nothing is capped (#224). */
        const val TINT = 0xFFFFCC80.toInt()
        const val TINT_STRENGTH = 0.5f
        // One 8-bit step of rounding, plus a little for the GPU.
        const val TOLERANCE = 2.5f / 255f
        const val SWATCH = "swatch"
    }
}
