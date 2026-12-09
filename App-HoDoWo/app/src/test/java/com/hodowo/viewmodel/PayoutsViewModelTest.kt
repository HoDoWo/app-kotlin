package com.hodowo.viewmodel

import com.hodowo.data.PayoutBalance
import com.hodowo.data.PayoutMethod
import com.hodowo.data.PayoutMethodException
import com.hodowo.data.PayoutsService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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

@OptIn(ExperimentalCoroutinesApi::class)
class PayoutsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val service: PayoutsService = mockk()
    private val method = PayoutMethod("Marc Ribas", "ES91 **** **** **** **** 1332", "1332", "ES", "verified")

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { service.balance() } returns PayoutBalance(availableCents = 12000, pendingCents = 0)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun withoutAnAccountTheFormIsOpen() = runTest(dispatcher) {
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.editing)
        assertFalse(vm.uiState.value.canWithdraw)
    }

    @Test
    fun loadErrorSetsLoadFailed() = runTest(dispatcher) {
        coEvery { service.balance() } throws IOException("offline")
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.loadFailed)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun holderAndIbanChangesAreSanitizedAndTruncated() = runTest(dispatcher) {
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("a".repeat(100))
        assertEquals(80, vm.uiState.value.holder.length)

        vm.onIbanChange("es91 2100 0418 4502 0005 1332!@#")
        assertEquals("ES91 2100 0418 4502 0005 1332", vm.uiState.value.iban)
    }

    @Test
    fun editAndCancelEditToggleState() = runTest(dispatcher) {
        coEvery { service.balance() } returns PayoutBalance(availableCents = 12000, method = method)
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.edit()
        assertTrue(vm.uiState.value.editing)
        assertEquals("Marc Ribas", vm.uiState.value.holder)

        vm.cancelEdit()
        assertFalse(vm.uiState.value.editing)
    }

    @Test
    fun aWrongIbanIsRefusedBeforeCallingTheServer() = runTest(dispatcher) {
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("Marc Ribas")
        vm.onIbanChange("ES91 2100 0418 4502 0005 1333")

        vm.save()
        advanceUntilIdle()

        assertEquals("checksum", vm.uiState.value.ibanError)
        coVerify(exactly = 0) { service.saveMethod(any(), any()) }
    }

    @Test
    fun aHolderWithDigitsIsRefused() = runTest(dispatcher) {
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("M4rc")
        vm.onIbanChange("ES91 2100 0418 4502 0005 1332")

        vm.save()

        assertEquals("invalid", vm.uiState.value.holderError)
    }

    @Test
    fun aValidIbanIsSavedAndMoneyCanBeWithdrawn() = runTest(dispatcher) {
        coEvery { service.saveMethod("Marc Ribas", any()) } returns method
        coEvery { service.withdraw() } returns PayoutBalance(withdrawnCents = 12000, method = method)
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()
        vm.onHolderChange("Marc Ribas")
        vm.onIbanChange("es91 2100 0418 4502 0005 1332")

        vm.save()
        advanceUntilIdle()

        val saved = vm.uiState.value
        assertEquals(method, saved.balance.method)
        assertFalse(saved.editing)
        assertNull(saved.ibanError)
        assertTrue(saved.canWithdraw)

        vm.withdraw()
        advanceUntilIdle()
        assertEquals(12000, vm.uiState.value.balance.withdrawnCents)
        assertEquals(PayoutsViewModel.MESSAGE_WITHDRAWN, vm.uiState.value.message)

        vm.consumeMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun theServerReasonIsShownUnderTheField() = runTest(dispatcher) {
        coEvery { service.saveMethod(any(), any()) } throws PayoutMethodException("iban", "country")
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("Marc Ribas")
        vm.onIbanChange("ES91 2100 0418 4502 0005 1332")

        vm.save()
        advanceUntilIdle()

        assertEquals("country", vm.uiState.value.ibanError)

        coEvery { service.saveMethod(any(), any()) } throws PayoutMethodException("holder", "invalid")
        vm.save()
        advanceUntilIdle()

        assertEquals("invalid", vm.uiState.value.holderError)

        coEvery { service.saveMethod(any(), any()) } throws IOException("network error")
        vm.save()
        advanceUntilIdle()

        assertEquals(PayoutsViewModel.MESSAGE_FAILED, vm.uiState.value.message)
    }

    @Test
    fun removeMethodRemovesAccount() = runTest(dispatcher) {
        coEvery { service.deleteMethod() } returns Unit
        val vm = PayoutsViewModel(service)

        vm.removeMethod()
        advanceUntilIdle()

        assertNull(vm.uiState.value.balance.method)
        assertTrue(vm.uiState.value.editing)

        coEvery { service.deleteMethod() } throws IOException("error")
        vm.removeMethod()
        advanceUntilIdle()

        assertEquals(PayoutsViewModel.MESSAGE_FAILED, vm.uiState.value.message)
    }

    @Test
    fun withdrawFailureSetsMessageFailed() = runTest(dispatcher) {
        coEvery { service.balance() } returns PayoutBalance(availableCents = 12000, method = method)
        coEvery { service.withdraw() } throws IOException("error")
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.withdraw()
        advanceUntilIdle()

        assertEquals(PayoutsViewModel.MESSAGE_FAILED, vm.uiState.value.message)
        assertFalse(vm.uiState.value.isWithdrawing)
    }

    @Test
    fun aCloseNameOffersTheAccountName() = runTest(dispatcher) {
        coEvery { service.saveMethod("Marc Ribes", any()) } throws
            PayoutMethodException("holder", "close_match", accountName = "Marc Ribas")
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("Marc Ribes")
        vm.onIbanChange("ES91 2100 0418 4502 0005 1332")

        vm.save()
        advanceUntilIdle()
        assertEquals("close_match", vm.uiState.value.holderError)
        assertEquals("Marc Ribas", vm.uiState.value.suggestedHolder)

        vm.useSuggestedHolder()
        assertEquals("Marc Ribas", vm.uiState.value.holder)
        assertNull(vm.uiState.value.holderError)
        assertNull(vm.uiState.value.suggestedHolder)
        vm.useSuggestedHolder()
        assertEquals("Marc Ribas", vm.uiState.value.holder)
    }

    @Test
    fun someoneElsesNameIsRefusedWithoutSuggestion() = runTest(dispatcher) {
        coEvery { service.saveMethod("Laia Puig", any()) } throws PayoutMethodException("holder", "name_mismatch")
        val vm = PayoutsViewModel(service)
        vm.onHolderChange("Laia Puig")
        vm.onIbanChange("ES91 2100 0418 4502 0005 1332")

        vm.save()
        advanceUntilIdle()

        assertEquals("name_mismatch", vm.uiState.value.holderError)
        assertNull(vm.uiState.value.suggestedHolder)
    }

    @Test
    fun aRenamedAccountMustAddTheIbanAgain() = runTest(dispatcher) {
        coEvery { service.balance() } returns PayoutBalance(availableCents = 12000, method = method)
        coEvery { service.withdraw() } throws PayoutMethodException("holder", "name_changed")
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.withdraw()
        advanceUntilIdle()

        assertEquals(PayoutsViewModel.MESSAGE_NAME_CHANGED, vm.uiState.value.message)
        assertTrue(vm.uiState.value.editing)
        assertEquals("", vm.uiState.value.holder)
    }

    @Test
    fun anotherRefusalWhenWithdrawingIsAFailure() = runTest(dispatcher) {
        coEvery { service.balance() } returns PayoutBalance(availableCents = 12000, method = method)
        coEvery { service.withdraw() } throws PayoutMethodException("iban", "format")
        val vm = PayoutsViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.withdraw()
        advanceUntilIdle()

        assertEquals(PayoutsViewModel.MESSAGE_FAILED, vm.uiState.value.message)
        assertFalse(vm.uiState.value.editing)
    }
}
