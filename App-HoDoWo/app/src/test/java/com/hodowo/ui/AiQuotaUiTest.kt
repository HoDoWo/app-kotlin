package com.hodowo.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The countdown shown in chat and AR must never display a negative time. */
class AiQuotaUiTest {

    @Test
    fun countdownIsRoundedUpAndNeverNegative() {
        assertEquals(0L, secondsUntil(null))
        assertEquals(1L, secondsUntil(1_000L, nowMillis = 0L))
        assertEquals(601L, secondsUntil(601_000L, nowMillis = 999L))
        assertEquals(0L, secondsUntil(1_000L, nowMillis = 5_000L))
    }

    @Test
    fun countdownIsFormattedAsMinutesAndSeconds() {
        assertEquals("0:05", formatCountdown(5))
        assertEquals("1:00", formatCountdown(60))
        assertEquals("10:00", formatCountdown(600))
        assertEquals("0:00", formatCountdown(-3))
    }
}
