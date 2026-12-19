package com.hodowo.viewmodel

import com.hodowo.data.ApplianceEfficiency
import com.hodowo.data.ApplianceEfficiencyService
import com.hodowo.data.DEFAULT_PRICE_PER_KWH
import com.hodowo.data.InMemoryEfficiencyPriceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Unit tests for [ApplianceEfficiencyViewModel] (#22). */
@OptIn(ExperimentalCoroutinesApi::class)
class ApplianceEfficiencyViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val service = FakeEfficiencyService()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(store: InMemoryEfficiencyPriceStore = InMemoryEfficiencyPriceStore()) =
        ApplianceEfficiencyViewModel(service, store)

    @Test
    fun loadFetchesEachModelOnceAndKeysIgnoreCase() = runTest(dispatcher) {
        val vm = viewModel()
        val refs = listOf(
            ApplianceRef("Bosch", "WAN 28"),
            ApplianceRef(" bosch ", "wan 28"),
            ApplianceRef("LG", "F4")
        )

        vm.load(refs)
        advanceUntilIdle()

        assertEquals(2, service.calls.size)
        assertEquals(listOf("Bosch", "LG"), service.calls.map { it.first })
        assertTrue(vm.uiState.value.resultFor("BOSCH", "WAN 28") is EfficiencyResult.Loaded)
        assertTrue(vm.uiState.value.resultFor("lg", "f4") is EfficiencyResult.Loaded)
    }

    @Test
    fun secondLoadDoesNotRefetchLoadedModels() = runTest(dispatcher) {
        val vm = viewModel()
        vm.load(listOf(ApplianceRef("Bosch", "WAN 28")))
        advanceUntilIdle()
        vm.load(listOf(ApplianceRef("Bosch", "WAN 28")))
        advanceUntilIdle()

        assertEquals(1, service.calls.size)
        assertNull(vm.uiState.value.resultFor(null, "WAN 28"))
        assertNull(vm.uiState.value.resultFor("Bosch", " "))
    }

    @Test
    fun notFoundIsStoredAsAClearNoDataResult() = runTest(dispatcher) {
        service.respond = { brand, model, _ -> efficiency(brand, model, found = false) }
        val vm = viewModel()

        vm.load(listOf(ApplianceRef("Acme", "X1")))
        advanceUntilIdle()

        val result = vm.uiState.value.resultFor("Acme", "X1")
        assertTrue(result is EfficiencyResult.Loaded)
        assertFalse((result as EfficiencyResult.Loaded).efficiency.found)
        assertNull(result.efficiency.energyClass)
    }

    @Test
    fun failureIsStoredAndRetryForcesALookup() = runTest(dispatcher) {
        service.error = IOException("offline")
        val vm = viewModel()

        vm.load(listOf(ApplianceRef("Bosch", "WAN 28")))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.resultFor("Bosch", "WAN 28") is EfficiencyResult.Failed)

        service.error = null
        vm.retry(ApplianceRef("Bosch", "WAN 28"))
        advanceUntilIdle()
        assertEquals(2, service.calls.size)
        assertTrue(vm.uiState.value.resultFor("Bosch", "WAN 28") is EfficiencyResult.Loaded)
    }

    @Test
    fun priceChangeIsStoredClampedAndUsedForNextLookup() = runTest(dispatcher) {
        val store = InMemoryEfficiencyPriceStore(0.20)
        val vm = viewModel(store)
        assertEquals(0.20, vm.uiState.value.pricePerKwh, 0.0001)

        vm.onPriceChanged("0,25")
        assertEquals(0.25, vm.uiState.value.pricePerKwh, 0.0001)
        assertEquals(0.25, store.read(), 0.0001)

        vm.onPriceChanged("50")
        assertEquals(10.0, vm.uiState.value.pricePerKwh, 0.0001)
        vm.onPriceChanged("not a number")
        assertEquals(10.0, vm.uiState.value.pricePerKwh, 0.0001)

        vm.load(listOf(ApplianceRef("Bosch", "WAN 28")))
        advanceUntilIdle()
        assertEquals(10.0, service.calls.single().third!!, 0.0001)
    }

    @Test
    fun storedPriceIsSanitizedOnStart() = runTest(dispatcher) {
        val vm = viewModel(InMemoryEfficiencyPriceStore(-5.0))
        assertEquals(DEFAULT_PRICE_PER_KWH, vm.uiState.value.pricePerKwh, 0.0001)
    }

    private fun efficiency(brand: String, model: String, found: Boolean = true) = ApplianceEfficiency(
        found = found,
        brand = brand,
        model = model,
        category = if (found) "washing machine" else null,
        energyClass = if (found) "A" else null,
        annualKwh = if (found) 92.0 else null,
        waterL = if (found) 8500.0 else null,
        noiseDb = if (found) 72.0 else null,
        bestClass = if (found) "A+++" else null,
        pricePerKwh = DEFAULT_PRICE_PER_KWH,
        estimatedYearlyCost = if (found) 13.8 else null
    )

    private class FakeEfficiencyService : ApplianceEfficiencyService {
        val calls = mutableListOf<Triple<String, String, Double?>>()
        var error: IOException? = null
        var respond: (String, String, Double?) -> ApplianceEfficiency = { brand, model, _ ->
            ApplianceEfficiency(
                found = true,
                brand = brand,
                model = model,
                category = "washing machine",
                energyClass = "A",
                annualKwh = 92.0,
                waterL = 8500.0,
                noiseDb = 72.0,
                bestClass = "A+++",
                pricePerKwh = 0.15,
                estimatedYearlyCost = 13.8
            )
        }

        override suspend fun lookup(
            brand: String,
            model: String,
            category: String?,
            pricePerKwh: Double?
        ): ApplianceEfficiency {
            calls += Triple(brand, model, pricePerKwh)
            error?.let { throw it }
            return respond(brand, model, pricePerKwh)
        }
    }
}
