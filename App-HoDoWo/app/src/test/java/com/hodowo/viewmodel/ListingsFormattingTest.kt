package com.hodowo.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What sellers type in the price fields, in English, Spanish or Catalan (#236). */
class ListingsFormattingTest {
    @Test fun wholeNumber() = assertEquals(70.0, parsePriceInput("70")!!, 0.0)
    @Test fun englishDecimals() = assertEquals(12.5, parsePriceInput("12.5")!!, 0.0)
    @Test fun spanishAndCatalanDecimals() = assertEquals(12.5, parsePriceInput("12,50")!!, 0.0)
    @Test fun euroSignIsIgnored() = assertEquals(85.0, parsePriceInput("€ 85,00")!!, 0.0)
    @Test fun oldDollarLabelIsRead() = assertEquals(85.0, parsePriceInput("$85.00")!!, 0.0)
    @Test fun spanishThousands() = assertEquals(1234.5, parsePriceInput("1.234,50")!!, 0.0)
    @Test fun englishThousands() = assertEquals(1234.5, parsePriceInput("1,234.50")!!, 0.0)
    @Test fun threeDigitsAfterASeparatorAreThousands() = assertEquals(1234.0, parsePriceInput("1.234")!!, 0.0)
    @Test fun aTrailingSeparatorIsIgnored() = assertEquals(85.0, parsePriceInput("85,")!!, 0.0)
    @Test fun blankIsNotAPrice() = assertNull(parsePriceInput("  "))
    @Test fun textIsNotAPrice() = assertNull(parsePriceInput("free"))
}
