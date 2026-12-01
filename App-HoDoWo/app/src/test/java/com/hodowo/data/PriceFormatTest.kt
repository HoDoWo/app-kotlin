package com.hodowo.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Prices and delivery dates follow the app language (#232, #236). */
class PriceFormatTest {

    // The JDK separates amount and symbol with a no-break space: compare with plain spaces.
    private fun String.plain() = replace(' ', ' ').replace(' ', ' ')

    @Test
    fun centsInEnglishAndItalian() {
        assertEquals("€24.90", formatPriceCents(2490, "eur", Locale.US).plain())
        assertEquals("24,90 €", formatPriceCents(2490, "eur", Locale.ITALY).plain())
    }

    @Test
    fun unknownCurrencyFallsBackToTheOldFormat() {
        assertEquals("24.90 XYZ1", formatPriceCents(2490, "xyz1", Locale.ITALY))
    }

    @Test
    fun eurosDropDecimalsForWholeAmounts() {
        assertEquals("€249", formatEuros(249.0, Locale.US).plain())
        assertEquals("€24.50", formatEuros(24.5, Locale.US).plain())
        assertEquals("249 €", formatEuros(249.0, Locale.ITALY).plain())
        assertEquals("24,50 €", formatEuros(24.5, Locale.ITALY).plain())
    }

    @Test
    fun deliveryWindowUsesTheLanguageOfTheDays() {
        val window = DeliveryWindow("2026-11-11", "2026-11-13")
        assertEquals(formatDeliveryWindow(window), formatDeliveryWindow(window, Locale.ENGLISH))
        assertEquals("mer 11 nov – ven 13 nov", formatDeliveryWindow(window, Locale.ITALIAN).lowercase(Locale.ITALIAN))
        assertEquals("", formatDeliveryWindow(DeliveryWindow("bad", "date"), Locale.ITALIAN))
    }
}
