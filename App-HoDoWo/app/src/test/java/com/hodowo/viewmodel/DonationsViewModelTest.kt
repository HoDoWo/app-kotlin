package com.hodowo.viewmodel

import com.hodowo.data.Donation
import com.hodowo.data.DonationException
import com.hodowo.data.DonationIntent
import com.hodowo.data.DonationsService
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Unit tests for [DonationsViewModel] (#20): donation flow, PaymentSheet results and history. */
@OptIn(ExperimentalCoroutinesApi::class)
class DonationsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val service = FakeDonationsService()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(key: String = "pk_test_123") = DonationsViewModel(service, key)

    @Test
    fun donateOpensThePaymentSheetWithTheClientSecret() = runTest(dispatcher) {
        val vm = viewModel()

        vm.donate(500)
        advanceUntilIdle()

        assertEquals(listOf(500), service.created)
        assertEquals(PaymentRequest("pi_secret", "pk_test_123"), vm.uiState.value.paymentToPresent)
        assertFalse(vm.uiState.value.isPreparing)

        vm.onPaymentPresented()
        assertNull(vm.uiState.value.paymentToPresent)
    }

    @Test
    fun completedPaymentShowsTheThanksAndReloadsHistory() = runTest(dispatcher) {
        service.history = listOf(Donation("d1", 500, "eur", "paid", 1L, 2L))
        val vm = viewModel()
        vm.donate(500)
        advanceUntilIdle()
        vm.onPaymentPresented()

        vm.onPaymentResult(PaymentOutcome.Completed)
        advanceUntilIdle()

        assertEquals(500, vm.uiState.value.completedDonation?.amountCents)
        assertEquals(1, service.listCalls)
        assertEquals(listOf("d1"), vm.uiState.value.donations.map { it.donationId })
        assertTrue(vm.uiState.value.historyLoaded)

        vm.dismissThankYou()
        assertNull(vm.uiState.value.completedDonation)
    }

    @Test
    fun cancelledPaymentChargesNothingAndShowsAMessage() = runTest(dispatcher) {
        val vm = viewModel()
        vm.donate(200)
        advanceUntilIdle()
        vm.onPaymentPresented()

        vm.onPaymentResult(PaymentOutcome.Canceled)

        assertEquals(DonationMessage.Cancelled, vm.uiState.value.message)
        assertNull(vm.uiState.value.completedDonation)
        vm.consumeMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun failedPaymentCarriesTheDetail() = runTest(dispatcher) {
        val vm = viewModel()
        vm.donate(200)
        advanceUntilIdle()
        vm.onPaymentPresented()

        vm.onPaymentResult(PaymentOutcome.Failed("card declined"))

        assertEquals(DonationMessage.Failed("card declined"), vm.uiState.value.message)
        assertNull(vm.uiState.value.completedDonation)
    }

    @Test
    fun invalidAmountIsRejectedWithoutCallingTheBackend() = runTest(dispatcher) {
        val vm = viewModel()

        vm.donate(50)
        vm.donate(50_001)
        advanceUntilIdle()

        assertTrue(service.created.isEmpty())
        assertEquals(DonationMessage.InvalidAmount, vm.uiState.value.message)
    }

    @Test
    fun missingPublishableKeyDoesNotOpenTheSheet() = runTest(dispatcher) {
        val vm = viewModel(key = "")

        vm.donate(500)
        advanceUntilIdle()

        assertEquals(DonationMessage.NotConfigured, vm.uiState.value.message)
        assertNull(vm.uiState.value.paymentToPresent)
        assertNull(vm.uiState.value.completedDonation)
    }

    @Test
    fun backendRefusalIsShownAsAnError() = runTest(dispatcher) {
        service.createError = DonationException("donations are not configured")
        val vm = viewModel()

        vm.donate(500)
        advanceUntilIdle()

        assertEquals(DonationMessage.Error("donations are not configured"), vm.uiState.value.message)
        assertFalse(vm.uiState.value.isPreparing)
    }

    @Test
    fun connectionErrorIsShownAsAnError() = runTest(dispatcher) {
        service.createError = IOException("offline")
        val vm = viewModel()

        vm.donate(500)
        advanceUntilIdle()

        assertEquals(DonationMessage.Error("offline"), vm.uiState.value.message)
    }

    @Test
    fun historyLoadsOnceAndCanBeForcedAfterAPayment() = runTest(dispatcher) {
        val vm = viewModel()

        vm.loadHistory()
        advanceUntilIdle()
        vm.loadHistory()
        advanceUntilIdle()
        assertEquals(1, service.listCalls)

        vm.loadHistory(force = true)
        advanceUntilIdle()
        assertEquals(2, service.listCalls)
        assertTrue(vm.uiState.value.historyLoaded)
    }

    @Test
    fun historyFailureKeepsTheErrorAndCanBeRetried() = runTest(dispatcher) {
        service.listError = IOException("Could not load your donations")
        val vm = viewModel()

        vm.loadHistory()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.historyError)
        assertFalse(vm.uiState.value.historyLoaded)

        service.listError = null
        service.history = listOf(Donation("d1", 200, "eur", "paid", 1L, 2L))
        vm.loadHistory()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.donations.size)
        assertNull(vm.uiState.value.historyError)
        assertTrue(vm.uiState.value.historyLoaded)
    }

    private class FakeDonationsService : DonationsService {
        val created = mutableListOf<Int>()
        var createError: Throwable? = null
        var listError: Throwable? = null
        var history: List<Donation> = emptyList()
        var listCalls = 0

        override suspend fun createDonation(amountCents: Int): DonationIntent {
            created += amountCents
            createError?.let { throw it }
            return DonationIntent("d1", amountCents, "eur", "pi_secret")
        }

        override suspend fun listDonations(): List<Donation> {
            listCalls++
            listError?.let { throw it }
            return history
        }
    }
}
