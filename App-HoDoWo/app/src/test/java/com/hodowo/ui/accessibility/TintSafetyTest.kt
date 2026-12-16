package com.hodowo.ui.accessibility

import com.hodowo.data.ColourVisionMode
import com.hodowo.data.UserPreferences
import com.hodowo.ui.accessibility.ColourScience.contrast
import com.hodowo.ui.accessibility.ColourScience.rgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

/**
 * The colour tint keeps text readable (#224): at the strongest strength allowed for a
 * colour, every text of the app is still WCAG AA on its background in all four themes,
 * the limit is tight, and the presets and every custom hue leave a useful range.
 */
class TintSafetyTest {

    @Test
    fun presetsAllowMostOfTheRange() {
        TintSafety.Preset.entries.forEach { preset ->
            val max = TintSafety.maxStrength(preset.argb)
            assertTrue("$preset allows $max", max >= MIN_PRESET_RANGE)
        }
    }

    @Test
    fun everyCustomHueAllowsAUsefulRange() {
        for (hue in 0 until 360 step 15) {
            val max = TintSafety.maxStrength(TintSafety.customTint(hue.toFloat()))
            assertTrue("hue $hue allows $max", max >= MIN_CUSTOM_RANGE)
        }
    }

    @Test
    fun atTheLimitEveryTextStaysAaInEveryTheme() {
        tintsToCheck().forEach { tint ->
            val strength = TintSafety.maxStrength(tint)
            val matrix = ColourVisionMatrix.forMode(ColourVisionMode.TINT, tint, strength) ?: return@forEach
            TintSafety.TEXT_PAIRS.forEach { (foreground, background) ->
                val before = contrast(foreground, background)
                val after = contrast(ColourScience.filtered(matrix, foreground), ColourScience.filtered(matrix, background))
                assertTrue(
                    "tint ${hex(tint)} at $strength: $after < ${min(WCAG_AA, before)}",
                    after >= min(WCAG_AA, before) - 1e-3f
                )
            }
        }
    }

    @Test
    fun theLimitIsTight() {
        tintsToCheck().forEach { tint ->
            val max = TintSafety.maxStrength(tint)
            if (max < 1f) assertFalse("tint ${hex(tint)} above $max", TintSafety.isReadable(tint, max + 0.02f))
        }
    }

    @Test
    fun theTightestPairsOfThePaletteAreChecked() {
        // The light theme's container text is just above AA (4.54-4.57) and sets most limits.
        val pairs = TintSafety.TEXT_PAIRS.map { (fg, bg) -> contrast(fg, bg) }
        assertTrue("the checked pairs include one below 4.6", pairs.any { it < 4.6f })
        assertTrue("at least 50 text pairs over the four themes", TintSafety.TEXT_PAIRS.size >= 50)
    }

    @Test
    fun theDefaultTintIsTheAmberPresetWithinItsLimit() {
        val defaults = UserPreferences()
        assertEquals(TintSafety.Preset.AMBER, TintSafety.presetOf(defaults.colourTint))
        assertTrue(defaults.tintStrength <= TintSafety.maxStrength(defaults.colourTint))
        // The previous default, saturated #FFC107, allows a narrower range than the pale
        // amber preset (at 30 % it took container text below AA until the audit, #228).
        assertTrue(TintSafety.maxStrength(0xFFFFC107.toInt()) < TintSafety.maxStrength(defaults.colourTint))
    }

    @Test
    fun safeStrengthKeepsTheValueInsideTheLimit() {
        val amber = TintSafety.Preset.AMBER.argb
        val max = TintSafety.maxStrength(amber)
        assertEquals(0.2f, TintSafety.safeStrength(amber, 0.2f), 0f)
        assertEquals(max, TintSafety.safeStrength(amber, 1f), 0f)
        assertEquals(0f, TintSafety.safeStrength(amber, -1f), 0f)
        assertEquals(0f, TintSafety.safeStrength(amber, Float.NaN), 0f)
    }

    @Test
    fun customTintsArePaleAndKeepTheirHue() {
        for (hue in 0 until 360 step 15) {
            val tint = TintSafety.customTint(hue.toFloat())
            val channels = rgb(tint and 0xFFFFFF)
            assertEquals("hue $hue at full brightness", 1f, channels.max(), 0.01f)
            assertEquals("hue $hue pale", 1f - TintSafety.CUSTOM_SATURATION, channels.min(), 0.01f)
            val back = TintSafety.hueOf(tint)
            val difference = min(abs(back - hue), 360f - abs(back - hue))
            assertTrue("hue $hue came back as $back", difference <= 2f)
        }
    }

    @Test
    fun presetsAreRecognisedAndCustomColoursAreNot() {
        TintSafety.Preset.entries.forEach { assertEquals(it, TintSafety.presetOf(it.argb)) }
        assertNull(TintSafety.presetOf(TintSafety.customTint(200f)))
    }

    private fun tintsToCheck(): List<Int> =
        TintSafety.Preset.entries.map { it.argb } + (0 until 360 step 30).map { TintSafety.customTint(it.toFloat()) }

    private fun hex(argb: Int) = "#%06X".format(argb and 0xFFFFFF)

    private companion object {
        const val WCAG_AA = 4.5f
        const val MIN_PRESET_RANGE = 0.7f
        const val MIN_CUSTOM_RANGE = 0.3f
    }
}
