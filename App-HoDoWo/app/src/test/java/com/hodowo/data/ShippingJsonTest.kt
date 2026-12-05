package com.hodowo.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** JSON of the Vinted-like test shipping: cart options, checkout body and order tracking. */
class ShippingJsonTest {

    @Test
    fun carrierOptionsAndParcelSizeAreRead() {
        val cart = RemoteCartService.parseCart(
            """
            {"items": [], "groups": [{"seller_id": "s", "seller_name": "Marc", "seller_kind": "community",
              "parcel_size": "large", "method": "ship:hodo_point",
              "options": [{"method": "ship:hodo_point", "label": "HoDo Point (TEST)", "price_cents": 599,
                           "carrier": "hodo_point", "service": "pickup_point"},
                          {"method": "pickup", "label": "Local pickup", "price_cents": 0}]}]}
            """.trimIndent()
        )

        val group = cart.groups.single()
        assertEquals("large", group.parcelSize)
        assertEquals("hodo_point", group.chosenOption?.carrier)
        assertTrue(group.chosenOption?.needsPoint == true)
        assertNull(group.options[1].carrier)
        assertFalse(group.options[1].needsPoint)
    }

    @Test
    fun theCheckoutSendsThePointAndTheAddress() {
        val json = CartSelection(
            delivery = mapOf("s" to "ship:hodo_point"),
            pickupPoints = mapOf("s" to "hodo_point.08001.0"),
            shippingAddress = ShippingAddress(name = " Laia ", zip = "08001")
        ).toJson()

        assertEquals("hodo_point.08001.0", json.getJSONObject("pickup_points").getString("s"))
        val address = json.getJSONObject("shipping_address")
        assertEquals("Laia", address.getString("name"))
        assertEquals("08001", address.getString("zip"))
        // Empty fields are not sent.
        assertFalse(address.has("street"))
    }

    @Test
    fun withoutACarrierNothingAboutShippingIsSent() {
        val json = CartSelection(delivery = mapOf("s" to "pickup")).toJson()

        assertFalse(json.has("pickup_points"))
        assertFalse(json.has("shipping_address"))
    }

    @Test
    fun theOrderShipmentIsRead() {
        val order = RemoteOrdersService.parseOrder(
            JSONObject(
                """
                {"order_id": "o1", "status": "paid", "shipping_method": "ship:hodo_locker",
                 "shipment": {"carrier": "hodo_locker", "carrier_name": "HoDo Locker (TEST)", "service": "locker",
                   "parcel_size": "small", "tracking_number": "HDL123456789012", "status": "in_transit",
                   "events": [{"code": "label_created", "at": 1}, {"code": "dropped_off", "at": 2},
                              {"code": "in_transit", "at": 3}],
                   "point": {"id": "hodo_locker.08001.0", "carrier": "hodo_locker", "name": "Locker Metro A",
                             "address": "Via dei Test, 4", "zip": "08001", "distance_m": 150, "hours": "24/7"},
                   "recipient": {"name": "Laia"}, "can_ship": false}}
                """.trimIndent()
            )
        )

        val shipment = order.shipment!!
        assertEquals("HDL123456789012", shipment.trackingNumber)
        assertEquals(TRACKING_IN_TRANSIT, shipment.status)
        assertEquals(3, shipment.events.size)
        assertEquals("Locker Metro A", shipment.point?.name)
        assertEquals("Laia", shipment.recipientName)
        assertFalse(shipment.isDelivered)
    }

    @Test
    fun anOrderWithoutCarrierHasNoShipment() {
        val order = RemoteOrdersService.parseOrder(JSONObject("""{"order_id": "o1", "shipping_method": "pickup"}"""))

        assertNull(order.shipment)
        assertNull(order.handedOverAt)
    }
}
