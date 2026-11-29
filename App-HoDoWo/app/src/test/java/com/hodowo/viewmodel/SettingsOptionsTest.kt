package com.hodowo.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsOptionsTest {

    @Test
    fun storedScalesMatchTheirOption() {
        assertEquals(TextSizeOption.DEFAULT, textSizeOptionFor(1f))
        assertEquals(TextSizeOption.LARGE, textSizeOptionFor(1.15f))
        assertEquals(TextSizeOption.SMALL, textSizeOptionFor(0.85f))
    }

    @Test
    fun aCustomScaleHasNoOptionAndShowsAsAPercentage() {
        assertNull(textSizeOptionFor(1.2f))
        assertEquals(120, textSizePercent(1.2f))
        assertEquals(85, textSizePercent(0.85f))
    }

    @Test
    fun languagesAreFoundByTag() {
        assertEquals("Italiano", languageOptionFor("it").nativeName)
        assertEquals("Català", languageOptionFor("ca").nativeName)
    }

    @Test
    fun theSystemLanguageComesFirstAndCatchesUnknownTags() {
        assertEquals("", APP_LANGUAGES.first().tag)
        assertEquals("", languageOptionFor("").tag)
        assertEquals("", languageOptionFor("xx").tag)
    }

    @Test
    fun theSliderGoesFrom85To200PercentIn5PercentSteps() {
        // 85, 90, …, 200 → 24 positions, 22 between the ends.
        assertEquals(22, TEXT_SCALE_SLIDER_STEPS)
    }

    @Test
    fun valuesSnapToTheNearestStep() {
        assertEquals(1f, snapTextScale(0.99f))
        assertEquals(1.15f, snapTextScale(1.16f))
        assertEquals(1.25f, snapTextScale(1.24f))
        assertEquals(1f, snapTextScale(0.85f + 3 * 0.05f))
    }

    @Test
    fun valuesOutsideTheRangeStopAtItsEnds() {
        assertEquals(MIN_TEXT_SCALE, snapTextScale(0.5f))
        assertEquals(MAX_TEXT_SCALE, snapTextScale(3f))
        assertEquals(MIN_TEXT_SCALE, snapTextScale(MIN_TEXT_SCALE))
        assertEquals(MAX_TEXT_SCALE, snapTextScale(MAX_TEXT_SCALE))
    }

    @Test
    fun resetIsOneHundredPercent() {
        assertEquals(100, textSizePercent(DEFAULT_TEXT_SCALE))
        assertEquals(DEFAULT_TEXT_SCALE, snapTextScale(Float.NaN))
        assertEquals(TextSizeOption.DEFAULT, textSizeOptionFor(DEFAULT_TEXT_SCALE))
    }

    @Test
    fun everyPresetIsOnTheSlider() {
        TextSizeOption.entries.forEach { assertEquals(it.scale, snapTextScale(it.scale)) }
    }
}
