package com.hodowo.viewmodel

import com.hodowo.data.Cart
import com.hodowo.data.CartGroup
import com.hodowo.data.CartLine
import com.hodowo.data.CartSelection
import com.hodowo.data.CartService
import com.hodowo.data.CartStore
import com.hodowo.data.CartSummary
import com.hodowo.data.DeliveryOption
import com.hodowo.data.PickupPoint
import com.hodowo.data.SERVICE_HOME
import com.hodowo.data.SERVICE_PICKUP_POINT
import com.hodowo.data.SalesService
import com.hodowo.data.ShippingAddress
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Vinted-like test shipping in the cart: carrier, pickup point and address. */
@OptIn(ExperimentalCoroutinesApi::class)
class CartShippingTest {

    private val dispatcher = StandardTestDispatcher()
    private val cartService: CartService = mockk()
    private val sales: SalesService = mockk()
    private val store = CartStore(cartService)

    private val fridge = CartLine(
        cartItemId = "c3", productType = "used", productId = "fridge", title = "Fridge", imageUrl = null,
        quantity = 1, unitPriceCents = 12000, priceCents = 12000, addedPriceCents = 12000,
        priceChanged = false, available = true, unavailableReason = null, sellerId = "seller-9", sellerName = "Marc"
    )
    private val point = DeliveryOption("ship:hodo_point", "HoDo Point (TEST)", 369, null, "hodo_point", SERVICE_PICKUP_POINT)
    private val home = DeliveryOption("ship:hodo_home", "HoDo Home (TEST)", 599, null, "hodo_home", SERVICE_HOME)
    private val kiosk = PickupPoint("hodo_point.08001.0", "hodo_point", "Kiosko A", "Plaza Demo, 3", "08001", 150, "09:00-20:00")

    private fun cart(method: String) = Cart(
        items = listOf(fridge), itemCount = 1, totalCents = 12000,
        groups = listOf(
            CartGroup(
                sellerId = "seller-9", sellerName = "Marc", sellerKind = "community", cartItemIds = listOf("c3"),
                selectedCount = 1, options = listOf(point, home), method = method, delivery = null, pickupArea = null,
                subtotalCents = 12000, shippingCents = 0, totalCents = 12000, parcelSize = "medium"
            )
        ),
        summary = CartSummary(selectedItemCount = 1, canCheckout = true)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { cartService.getCart() } returns cart(point.method)
        val selection = slot<CartSelection>()
        coEvery { cartService.quote(capture(selection)) } answers {
            cart(selection.captured.delivery["seller-9"] ?: point.method)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun loaded(): CartViewModel {
        val vm = CartViewModel(store, sales)
        vm.load()
        return vm
    }

    @Test
    fun aPickupPointCarrierNeedsTheNameThenThePoint() = runTest(dispatcher) {
        val vm = loaded()
        advanceUntilIdle()

        assertEquals(ShippingProblem.Name, vm.uiState.value.shippingProblem)
        vm.updateAddress(ShippingAddress(name = "Laia Puig"))
        assertEquals(ShippingProblem.Point("Marc"), vm.uiState.value.shippingProblem)
    }

    @Test
    fun choosingAPointCompletesTheSelection() = runTest(dispatcher) {
        coEvery { sales.pickupPoints("hodo_point", "08001") } returns listOf(kiosk)
        val vm = loaded()
        advanceUntilIdle()
        vm.updateAddress(ShippingAddress(name = "Laia Puig"))

        vm.openPointPicker(vm.uiState.value.cart.groups.single())
        vm.searchPoints("08001")
        advanceUntilIdle()
        assertEquals(listOf(kiosk), vm.uiState.value.pointPicker?.points)
        vm.pickPoint(kiosk)

        val state = vm.uiState.value
        assertNull(state.pointPicker)
        assertNull(state.shippingProblem)
        val selection = vm.selection()
        assertEquals(mapOf("seller-9" to "hodo_point.08001.0"), selection.pickupPoints)
        assertEquals("Laia Puig", selection.shippingAddress?.name)
        // The searched postcode fills the empty address postcode.
        assertEquals("08001", state.address.zip)
    }

    @Test
    fun homeDeliveryNeedsTheStreet() = runTest(dispatcher) {
        val vm = loaded()
        advanceUntilIdle()
        vm.updateAddress(ShippingAddress(name = "Laia Puig"))

        vm.chooseDelivery("seller-9", home.method)
        advanceUntilIdle()

        assertEquals(ShippingProblem.HomeAddress, vm.uiState.value.shippingProblem)
        vm.updateAddress(ShippingAddress("Laia Puig", "Carrer Major 5", "08001", "Barcelona"))
        assertNull(vm.uiState.value.shippingProblem)
        assertEquals("Carrer Major 5", vm.selection().shippingAddress?.street)
        assertTrue(vm.selection().pickupPoints.isEmpty())
    }

    @Test
    fun anotherCarrierForgetsThePointOfTheFirst() = runTest(dispatcher) {
        coEvery { sales.pickupPoints(any(), any()) } returns listOf(kiosk)
        val vm = loaded()
        advanceUntilIdle()
        vm.openPointPicker(vm.uiState.value.cart.groups.single())
        vm.searchPoints("08001")
        advanceUntilIdle()
        vm.pickPoint(kiosk)

        vm.chooseDelivery("seller-9", home.method)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.pickupPoints.isEmpty())
    }

    @Test
    fun pointsThatCannotLoadAreShownAsAnError() = runTest(dispatcher) {
        coEvery { sales.pickupPoints(any(), any()) } throws IOException("offline")
        val vm = loaded()
        advanceUntilIdle()
        vm.openPointPicker(vm.uiState.value.cart.groups.single())

        vm.searchPoints("08001")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.pointPicker?.failed == true)
    }
}
