package com.hodowo.ui

import androidx.compose.runtime.Composable
import com.hodowo.data.DeliveryWindow
import com.hodowo.data.euroSymbol
import com.hodowo.data.formatDecimal
import com.hodowo.data.formatDeliveryWindow
import com.hodowo.data.formatEuros
import com.hodowo.data.formatPriceCents
import com.hodowo.data.formatPriceInput
import kotlin.math.roundToInt

/*
 * Prices and dates written the way the app language writes them (#232, #236):
 * "€24.90" in English, "24,90 €" in Italian.
 */

/** A price in cents, e.g. from the cart or an order. */
@Composable
fun priceText(cents: Int, currency: String = "eur"): String = formatPriceCents(cents, currency, currentLocale())

/** A marketplace price in euros: no decimals when it is a whole amount ("€249"). */
@Composable
fun euroText(value: Double): String = formatEuros(value, currentLocale())

/** "Wed 11 Nov – Fri 13 Nov" in the app language. */
@Composable
fun deliveryWindowText(window: DeliveryWindow): String = formatDeliveryWindow(window, currentLocale())

/** An amount in [currency] (an ISO code such as "EUR"), e.g. the AI price estimate. */
@Composable
fun moneyText(value: Double, currency: String = "eur"): String =
    formatPriceCents((value * 100).roundToInt(), currency, currentLocale())

/** The euro sign shown in front of the price fields. */
@Composable
fun euroSign(): String = euroSymbol(currentLocale())

/** [value] for a price field: "85.50" in English, "85,50" in Spanish. */
@Composable
fun priceInputText(value: Double): String = formatPriceInput(value, currentLocale())

/** A rating or a distance: "4.5" in English, "4,5" in Spanish. */
@Composable
fun decimalText(value: Double, digits: Int = 1): String = formatDecimal(value, currentLocale(), digits)
