package com.hodowo.data

import android.content.Context

/** Remembers the price per kWh the user enters for the running-cost estimate (#22). */
interface EfficiencyPriceStore {
    fun read(): Double
    fun write(price: Double)
}

/** In-memory store for tests and previews. */
class InMemoryEfficiencyPriceStore(
    private var price: Double = DEFAULT_PRICE_PER_KWH
) : EfficiencyPriceStore {
    override fun read(): Double = price

    override fun write(price: Double) {
        this.price = price
    }
}

/** SharedPreferences store; out-of-range or missing values fall back to the default tariff. */
class SharedPreferencesEfficiencyPriceStore(context: Context) : EfficiencyPriceStore {
    private val prefs = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    override fun read(): Double = prefs.getFloat(KEY, DEFAULT_PRICE_PER_KWH.toFloat())
        .toDouble()
        .takeIf { it.isFinite() && it in MIN_PRICE_PER_KWH..MAX_PRICE_PER_KWH }
        ?: DEFAULT_PRICE_PER_KWH

    override fun write(price: Double) {
        prefs.edit().putFloat(KEY, price.coerceIn(MIN_PRICE_PER_KWH, MAX_PRICE_PER_KWH).toFloat()).apply()
    }

    companion object {
        const val NAME = "efficiency"
        const val KEY = "price_per_kwh"
    }
}

const val MIN_PRICE_PER_KWH = 0.0
const val MAX_PRICE_PER_KWH = 10.0
