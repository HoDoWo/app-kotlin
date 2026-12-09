package com.hodowo.viewmodel

import com.hodowo.data.Order
import com.hodowo.data.OrderStatus
import com.hodowo.data.PickupCodeException
import com.hodowo.data.SalesService
import com.hodowo.data.Shipment
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SalesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val service: SalesService = mockk()

    private val shipment = Shipment(
        carrier = "hodo_home", carrierName = "HoDo Home (TEST)", service = "home", parcelSize = "medium",
        trackingNumber = "HDH0000000001TS", status = "label_created", events = emptyList(), point = null,
        recipientName = "Laia", canShip = true
    )
    private val sale = Order(
        orderId = "o1", checkoutId = "c1", sellerName = "Marc", items = emptyList(), subtotalCents = 12000,
        shippingMethod = "ship:hodo_home", shippingCents = 599, deliveryFrom = null, deliveryTo = null,
        pickupZip = null, paymentMethod = "card", totalCents = 12599, currency = "eur", status = OrderStatus.PAID,
        simulated = true, createdAt = 1, paidAt = 1, shipment = shipment
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { service.listSales() } returns listOf(sale)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun droppingOffUpdatesTheSale() = runTest(dispatcher) {
        val shipped = sale.copy(shipment = shipment.copy(status = "dropped_off", canShip = false))
        coEvery { service.markShipped("o1") } returns shipped
        val vm = SalesViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.markShipped("o1")
        advanceUntilIdle()

        assertEquals("dropped_off", vm.uiState.value.sales.single().shipment?.status)
        assertEquals(null, vm.uiState.value.updatingId)
    }

    @Test
    fun theBuyersCodeCompletesALocalPickup() = runTest(dispatcher) {
        val completed = sale.copy(shipment = null, shippingMethod = "pickup", handedOverAt = 5L)
        coEvery { service.markHandedOver("o1", "482913") } returns completed
        val vm = SalesViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.startHandover("o1")
        vm.onHandoverCode("48a2 9135")
        assertEquals("482913", vm.uiState.value.handover?.code)
        assertTrue(vm.uiState.value.handover!!.canConfirm)
        vm.confirmHandover()
        advanceUntilIdle()

        assertEquals(5L, vm.uiState.value.sales.single().handedOverAt)
        assertNull(vm.uiState.value.handover)
    }

    @Test
    fun aWrongCodeSaysHowManyAttemptsAreLeft() = runTest(dispatcher) {
        coEvery { service.markHandedOver("o1", "111111") } throws PickupCodeException(attemptsLeft = 3, locked = false)
        val vm = SalesViewModel(service)

        vm.startHandover("o1")
        vm.onHandoverCode("111111")
        vm.confirmHandover()
        advanceUntilIdle()

        val handover = vm.uiState.value.handover!!
        assertEquals(3, handover.attemptsLeft)
        assertEquals("", handover.code)
        assertFalse(handover.locked)
    }

    @Test
    fun afterFiveWrongCodesTheDialogIsLocked() = runTest(dispatcher) {
        coEvery { service.markHandedOver("o1", "111111") } throws PickupCodeException(attemptsLeft = 0, locked = true)
        val vm = SalesViewModel(service)

        vm.startHandover("o1")
        vm.onHandoverCode("111111")
        vm.confirmHandover()
        advanceUntilIdle()
        vm.onHandoverCode("222222")

        assertTrue(vm.uiState.value.handover!!.locked)
        assertFalse(vm.uiState.value.handover!!.canConfirm)
    }

    @Test
    fun aNetworkErrorKeepsTheCodeAndSaysSo() = runTest(dispatcher) {
        coEvery { service.markHandedOver("o1", "482913") } throws IOException("offline")
        val vm = SalesViewModel(service)

        vm.startHandover("o1")
        vm.onHandoverCode("482913")
        vm.confirmHandover()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.handover!!.failed)
        assertEquals("482913", vm.uiState.value.handover!!.code)
    }

    @Test
    fun anIncompleteCodeIsNotSentAndTheDialogCanBeClosed() = runTest(dispatcher) {
        val vm = SalesViewModel(service)
        vm.onHandoverCode("123456")
        assertNull(vm.uiState.value.handover)

        vm.startHandover("o1")
        vm.onHandoverCode("12345")
        vm.confirmHandover()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.handover!!.isChecking)

        vm.cancelHandover()
        assertNull(vm.uiState.value.handover)
    }

    @Test
    fun aFailedActionKeepsTheSaleAndSaysSo() = runTest(dispatcher) {
        coEvery { service.markShipped("o1") } throws IOException("offline")
        val vm = SalesViewModel(service)
        vm.load()
        advanceUntilIdle()

        vm.markShipped("o1")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.sales.single().shipment?.canShip == true)
        assertEquals(SalesViewModel.MESSAGE_ACTION, vm.uiState.value.message)
    }

    @Test
    fun theLabelIsLoadedAndThePdfShared() = runTest(dispatcher) {
        val png = byteArrayOf(1, 2, 3)
        val pdf = byteArrayOf(4, 5)
        coEvery { service.label("o1", false) } returns png
        coEvery { service.label("o1", true) } returns pdf
        val vm = SalesViewModel(service)

        vm.showLabel("o1")
        advanceUntilIdle()
        val label = vm.uiState.value.label!!
        assertFalse(label.isLoading)
        assertArrayEquals(png, label.png)

        vm.sharePdf("o1")
        advanceUntilIdle()
        assertArrayEquals(pdf, vm.uiState.value.pdfToShare?.second)

        vm.consumePdf()
        assertNull(vm.uiState.value.pdfToShare)

        vm.closeLabel()
        assertNull(vm.uiState.value.label)
    }

    @Test
    fun aFailedLabelFetchSetsFailedState() = runTest(dispatcher) {
        coEvery { service.label("o1", false) } throws IOException("failed")
        val vm = SalesViewModel(service)

        vm.showLabel("o1")
        advanceUntilIdle()

        val label = vm.uiState.value.label!!
        assertFalse(label.isLoading)
        assertTrue(label.failed)
        assertNull(label.png)
    }

    @Test
    fun aFailedPdfShareSetsErrorMessage() = runTest(dispatcher) {
        coEvery { service.label("o1", true) } throws IOException("failed")
        val vm = SalesViewModel(service)

        vm.sharePdf("o1")
        advanceUntilIdle()

        assertEquals(SalesViewModel.MESSAGE_LABEL, vm.uiState.value.message)

        vm.consumeMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun salesThatCannotLoadShowAnError() = runTest(dispatcher) {
        coEvery { service.listSales() } throws IOException("offline")
        val vm = SalesViewModel(service)

        vm.load()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.loadFailed)
    }

    @Test
    fun labelStateEqualsAndHashCode() {
        val l1 = LabelState("o1", byteArrayOf(1), isLoading = false, failed = false)
        val l2 = LabelState("o1", byteArrayOf(1), isLoading = false, failed = false)
        val l3 = LabelState("o2", byteArrayOf(1), isLoading = false, failed = false)

        assertEquals(l1, l2)
        assertEquals(l1.hashCode(), l2.hashCode())
        assertFalse(l1 == l3)
        assertFalse(l1.equals("other"))
    }
}
