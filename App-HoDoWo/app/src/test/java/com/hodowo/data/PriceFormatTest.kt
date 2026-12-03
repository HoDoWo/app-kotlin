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

    // ---------- en, es and ca (#236) ----------

    private val english = Locale.forLanguageTag("en")
    private val spanish = Locale.forLanguageTag("es")
    private val catalan = Locale.forLanguageTag("ca")

    @Test
    fun pricesInTheThreeLanguages() {
        assertEquals("€24.90", formatPriceCents(2490, "eur", english).plain())
        assertEquals("24,90 €", formatPriceCents(2490, "eur", spanish).plain())
        assertEquals("24,90 €", formatPriceCents(2490, "eur", catalan).plain())
    }

    @Test
    fun longPricesUseTheThousandsSeparatorOfTheLanguage() {
        assertEquals("€12,345.50", formatEuros(12345.5, english).plain())
        assertEquals("12.345,50 €", formatEuros(12345.5, spanish).plain())
        assertEquals("12.345,50 €", formatEuros(12345.5, catalan).plain())
    }

    @Test
    fun wholeEurosInTheThreeLanguages() {
        assertEquals("€249", formatEuros(249.0, english).plain())
        assertEquals("249 €", formatEuros(249.0, spanish).plain())
        assertEquals("249 €", formatEuros(249.0, catalan).plain())
    }

    @Test
    fun theEuroSignIsTheSameInEveryLanguage() {
        listOf(english, spanish, catalan).forEach { assertEquals("€", euroSymbol(it)) }
    }

    @Test
    fun priceFieldsUseTheDecimalSeparatorOfTheLanguage() {
        assertEquals("1234.50", formatPriceInput(1234.5, english))
        assertEquals("1234,50", formatPriceInput(1234.5, spanish))
        assertEquals("1234,50", formatPriceInput(1234.5, catalan))
    }

    @Test
    fun ratingsAndDistancesUseTheDecimalSeparatorOfTheLanguage() {
        assertEquals("4.5", formatDecimal(4.5, english))
        assertEquals("4,5", formatDecimal(4.5, spanish))
        assertEquals("3,5", formatDecimal(3.5, catalan))
    }

    @Test
    fun deliveryWindowInTheThreeLanguages() {
        val window = DeliveryWindow("2026-11-11", "2026-11-11")
        assertEquals("Wed 11 Nov", formatDeliveryWindow(window, english))
        assertEquals("mié 11 nov", formatDeliveryWindow(window, spanish))
        assertEquals("dc. 11 de nov.", formatDeliveryWindow(window, catalan))
    }
}
