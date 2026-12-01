package com.hodowo.ui

import androidx.compose.runtime.Composable
import com.hodowo.data.DeliveryWindow
import com.hodowo.data.formatDeliveryWindow
import com.hodowo.data.formatEuros
import com.hodowo.data.formatPriceCents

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
