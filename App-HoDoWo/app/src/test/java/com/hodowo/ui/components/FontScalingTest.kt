package com.hodowo.ui.components

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Badges, pins and navigation labels must stay inside their room at 200 % text (#217). */
class FontScalingTest {

    @Test
    fun growthFollowsTheTextUpToTheLimit() {
        assertEquals(1f, growthScale(1f, MAX_BADGE_SCALE), 0f)
        assertEquals(1.2f, growthScale(1.2f, MAX_BADGE_SCALE), 0f)
        assertEquals(MAX_BADGE_SCALE, growthScale(2f, MAX_BADGE_SCALE), 0f)
        assertEquals(MAX_BADGE_SCALE, growthScale(3f, MAX_BADGE_SCALE), 0f)
    }

    @Test
    fun smallTextNeverShrinksABadge() {
        assertEquals(1f, growthScale(0.85f, MAX_BADGE_SCALE), 0f)
    }

    @Test
    fun fontSizeIsUntouchedBelowTheLimit() {
        assertEquals(14.sp, cappedFontSize(14.sp, 1f, MAX_BADGE_SCALE))
        assertEquals(14.sp, cappedFontSize(14.sp, MAX_BADGE_SCALE, MAX_BADGE_SCALE))
        assertEquals(14.sp, cappedFontSize(14.sp, 0.85f, MAX_BADGE_SCALE))
    }

    @Test
    fun drawnSizeStopsAtTheLimit() {
        listOf(2f, 3f).forEach { fontScale ->
            val drawn = cappedFontSize(14.sp, fontScale, MAX_BADGE_SCALE).value * fontScale
            assertEquals(14f * MAX_BADGE_SCALE, drawn, 0.001f)
        }
        val navLabel = cappedFontSize(11.sp, 2f, MAX_NAV_LABEL_SCALE).value * 2f
        assertEquals(11f * MAX_NAV_LABEL_SCALE, navLabel, 0.001f)
    }

    @Test
    fun unspecifiedSizeStaysUnspecified() {
        assertEquals(TextUnit.Unspecified, cappedFontSize(TextUnit.Unspecified, 2f, MAX_BADGE_SCALE))
    }

    @Test
    fun cardsGoTwoByTwoOnlyWithLargeText() {
        assertFalse(isLargeFontScale(1f))
        assertFalse(isLargeFontScale(1.45f))
        assertTrue(isLargeFontScale(LARGE_FONT_SCALE))
        assertTrue(isLargeFontScale(2f))
    }

    @Test
    fun limitsKeepTheirOrder() {
        assertTrue(MAX_NAV_LABEL_SCALE < MAX_BADGE_SCALE)
        assertTrue(MAX_BADGE_SCALE < MAX_BOX_SCALE)
    }
}
