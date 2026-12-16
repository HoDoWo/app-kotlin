package com.hodowo.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNotificationTest {

    private fun notification(kind: String, target: NotificationTarget?) = AppNotification(
        id = kind,
        kind = kind,
        title = "Title",
        body = "Body",
        imageUrl = null,
        createdAt = null,
        unread = false,
        target = target
    )

    @Test
    fun `tip and energy advice open nothing, so the list stays open`() {
        assertFalse(notification("tip", NotificationTarget.Home).opensScreen)
        assertFalse(notification("energy", NotificationTarget.Home).opensScreen)
    }

    @Test
    fun `a notification without a target opens nothing`() {
        assertFalse(notification("message", null).opensScreen)
    }

    @Test
    fun `messages, cart, orders and sponsored products open their screen`() {
        assertTrue(notification("message", NotificationTarget.Conversation("c1")).opensScreen)
        assertTrue(notification("price_change", NotificationTarget.Cart).opensScreen)
        assertTrue(notification("sale", NotificationTarget.MyListings).opensScreen)
        assertTrue(notification("parcel_ready", NotificationTarget.Orders).opensScreen)
        assertTrue(notification("money_available", NotificationTarget.Payouts).opensScreen)
        assertTrue(
            notification("sponsored", NotificationTarget.Product(MarketplaceProduct(id = "p1", title = "Kettle", description = ""))).opensScreen
        )
    }
}
