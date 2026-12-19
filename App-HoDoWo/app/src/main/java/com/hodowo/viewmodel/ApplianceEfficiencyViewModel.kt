package com.hodowo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hodowo.data.ApplianceEfficiency
import com.hodowo.data.ApplianceEfficiencyService
import com.hodowo.data.DEFAULT_PRICE_PER_KWH
import com.hodowo.data.EfficiencyPriceStore
import com.hodowo.data.InMemoryEfficiencyPriceStore
import com.hodowo.data.MAX_PRICE_PER_KWH
import com.hodowo.data.MIN_PRICE_PER_KWH
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

/** One registered appliance to look up; its brand and model feed the label query. */
data class ApplianceRef(
    val brand: String,
    val model: String,
    val category: String? = null
)

/** Stable key of a model inside the state map (case and surrounding spaces ignored). */
fun efficiencyKey(brand: String, model: String): String =
    "${brand.trim().lowercase(Locale.ROOT)}|${model.trim().lowercase(Locale.ROOT)}"

sealed interface EfficiencyResult {
    data object Loading : EfficiencyResult
    data class Loaded(val efficiency: ApplianceEfficiency) : EfficiencyResult
    data class Failed(val message: String) : EfficiencyResult
}

data class ApplianceEfficiencyUiState(
    val results: Map<String, EfficiencyResult> = emptyMap(),
    /** The user's tariff, used for the local yearly cost estimate. */
    val pricePerKwh: Double = DEFAULT_PRICE_PER_KWH
) {
    fun resultFor(brand: String?, model: String?): EfficiencyResult? {
        if (brand.isNullOrBlank() || model.isNullOrBlank()) return null
        return results[efficiencyKey(brand, model)]
    }
}

/**
 * Energy efficiency of the owned appliances (#22): looks up each model once,
 * keeps "no data" apart from errors and recalculates the yearly cost when the
 * user changes the price per kWh.
 */
class ApplianceEfficiencyViewModel(
    private val service: ApplianceEfficiencyService,
    private val priceStore: EfficiencyPriceStore = InMemoryEfficiencyPriceStore()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ApplianceEfficiencyUiState(
            pricePerKwh = priceStore.read()
                .takeIf { it.isFinite() && it in MIN_PRICE_PER_KWH..MAX_PRICE_PER_KWH }
                ?: DEFAULT_PRICE_PER_KWH
        )
    )
    val uiState: StateFlow<ApplianceEfficiencyUiState> = _uiState.asStateFlow()

    /** Loads every model that is not loaded yet (or all of them with [force]). */
    fun load(appliances: List<ApplianceRef>, force: Boolean = false) {
        val price = _uiState.value.pricePerKwh
        appliances
            .filter { it.brand.isNotBlank() && it.model.isNotBlank() }
            .distinctBy { efficiencyKey(it.brand, it.model) }
            .forEach { ref ->
                val key = efficiencyKey(ref.brand, ref.model)
                val existing = _uiState.value.results[key]
                if (!force && (existing is EfficiencyResult.Loaded || existing is EfficiencyResult.Loading)) return@forEach
                fetch(key, ref, price)
            }
    }

    fun retry(ref: ApplianceRef) {
        load(listOf(ref), force = true)
    }

    private fun fetch(key: String, ref: ApplianceRef, price: Double) {
        _uiState.update { it.copy(results = it.results + (key to EfficiencyResult.Loading)) }
        viewModelScope.launch {
            try {
                val data = service.lookup(ref.brand, ref.model, ref.category, price)
                _uiState.update { it.copy(results = it.results + (key to EfficiencyResult.Loaded(data))) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val message = e.message ?: "Could not load the efficiency data"
                _uiState.update { it.copy(results = it.results + (key to EfficiencyResult.Failed(message))) }
            }
        }
    }

    /** Reads the field as a decimal (comma or dot) and keeps it within 0..10 €/kWh. */
    fun onPriceChanged(text: String) {
        val parsed = text.trim().replace(',', '.').toDoubleOrNull() ?: return
        val price = sanitizePrice(parsed)
        priceStore.write(price)
        _uiState.update { it.copy(pricePerKwh = price) }
    }

    private fun sanitizePrice(value: Double): Double =
        if (value.isFinite()) value.coerceIn(MIN_PRICE_PER_KWH, MAX_PRICE_PER_KWH) else DEFAULT_PRICE_PER_KWH
}
