package com.hodowo.viewmodel

import com.hodowo.data.EnergyService
import com.hodowo.data.LEVEL_CHEAP
import com.hodowo.data.OffPeak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** The off-peak card of Home (#16). */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeOffPeakTest {

    private val dispatcher = StandardTestDispatcher()
    private val sample = OffPeak(
        country = "ES", tariff = "2.0TD", source = "schedule", band = "valle", level = LEVEL_CHEAP, until = 1L,
        nextCheapFrom = null, cheapestFrom = null, cheapestTo = null, cheapestAvgEurKwh = null,
        schedule = emptyList(), prices = emptyList(), tips = emptyList()
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun theCardShowsTheAnswerForTheUsersCountry() = runTest(dispatcher) {
        val asked = mutableListOf<String>()
        val energy = object : EnergyService {
            override suspend fun offPeak(country: String): OffPeak {
                asked += country
                return sample
            }
        }
        val vm = HomeViewModel(aiService = DemoHoDoWoAiService(), energy = energy, country = { "IT" })

        vm.refresh()
        advanceUntilIdle()

        assertEquals(listOf("IT"), asked)
        assertEquals(sample, vm.uiState.value.offPeak)
    }

    @Test
    fun aFailureKeepsTheLastAnswer() = runTest(dispatcher) {
        var fail = false
        val energy = object : EnergyService {
            override suspend fun offPeak(country: String): OffPeak = if (fail) throw IOException("offline") else sample
        }
        val vm = HomeViewModel(aiService = DemoHoDoWoAiService(), energy = energy)
        vm.refresh()
        advanceUntilIdle()

        fail = true
        vm.refresh()
        advanceUntilIdle()

        assertEquals(sample, vm.uiState.value.offPeak)
    }

    @Test
    fun withoutABackendThereIsNoCard() = runTest(dispatcher) {
        val vm = HomeViewModel(aiService = DemoHoDoWoAiService())

        vm.refresh()
        advanceUntilIdle()

        assertNull(vm.uiState.value.offPeak)
    }
}
