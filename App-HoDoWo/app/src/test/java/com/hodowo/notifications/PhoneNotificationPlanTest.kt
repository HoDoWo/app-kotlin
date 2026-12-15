package com.hodowo.notifications

import com.hodowo.data.AppNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNotificationPlanTest {

    private fun item(id: String, kind: String, unread: Boolean = true, title: String = "Title") = AppNotification(
        id = id, kind = kind, title = title, body = "Body of $id", imageUrl = null, createdAt = 1L,
        unread = unread, target = null
    )

    @Test
    fun eachKindHasItsChannel() {
        assertEquals(PhoneChannel.ENERGY, PhoneNotificationPlan.channelOf("tip"))
        assertEquals(PhoneChannel.ENERGY, PhoneNotificationPlan.channelOf("energy"))
        listOf("sale", "money_available", "parcel_ready").forEach {
            assertEquals(PhoneChannel.ORDERS, PhoneNotificationPlan.channelOf(it))
        }
        listOf("message", "offer", "offer_accepted", "offer_declined").forEach {
            assertEquals(PhoneChannel.MESSAGES, PhoneNotificationPlan.channelOf(it))
        }
        assertEquals(PhoneChannel.OFFERS, PhoneNotificationPlan.channelOf("sponsored"))
        assertEquals(PhoneChannel.OFFERS, PhoneNotificationPlan.channelOf("price_drop"))
    }

    @Test
    fun tipEnergyAndSponsoredKeepOneNotificationEach() {
        assertEquals(PhoneNotificationPlan.TIP_ID, PhoneNotificationPlan.notificationIdOf(item("tip:1", "tip")))
        assertEquals(PhoneNotificationPlan.TIP_ID, PhoneNotificationPlan.notificationIdOf(item("tip:2", "tip")))
        assertEquals(PhoneNotificationPlan.ENERGY_ID, PhoneNotificationPlan.notificationIdOf(item("energy:ES:1", "energy")))
        assertEquals(PhoneNotificationPlan.SPONSORED_ID, PhoneNotificationPlan.notificationIdOf(item("sponsored:p1", "sponsored")))
    }

    @Test
    fun otherNotificationsHaveAStableIdOfTheirOwn() {
        val sale = PhoneNotificationPlan.notificationIdOf(item("sale:o1", "sale"))

        assertEquals(sale, PhoneNotificationPlan.notificationIdOf(item("sale:o1", "sale")))
        assertNotEquals(sale, PhoneNotificationPlan.notificationIdOf(item("sale:o2", "sale")))
        assertTrue(sale >= 2000)
    }

    @Test
    fun newNotificationsRingOnce() {
        val items = listOf(item("sale:o1", "sale"), item("tip:d1", "tip", unread = false))

        val first = PhoneNotificationPlan.plan(items, emptySet())
        val again = PhoneNotificationPlan.plan(items, PhoneNotificationPlan.remember(emptySet(), first, items))

        assertEquals(listOf("sale:o1", "tip:d1"), first.map { it.key })
        assertTrue(first.all { it.alert })
        assertEquals(PhoneChannel.ORDERS, first[0].channel)
        assertTrue(again.isEmpty())
    }

    @Test
    fun theEnergyAdviceIsUpdatedEveryHourWithoutRinging() {
        val morning = item("energy:ES:2026-12-14", "energy", unread = false)

        val first = PhoneNotificationPlan.plan(listOf(morning), emptySet()).single()
        val later = PhoneNotificationPlan.plan(listOf(morning), setOf(morning.id)).single()

        assertTrue(first.alert)
        assertFalse(later.alert)
        assertEquals(first.notificationId, later.notificationId)
    }

    @Test
    fun readItemsAndEmptyTitlesAreNotPosted() {
        val items = listOf(item("m1", "message", unread = false), item("s1", "sponsored", unread = false),
            item("x", "sale", title = " "))

        assertEquals(listOf("s1"), PhoneNotificationPlan.plan(items, emptySet()).map { it.key })
    }

    @Test
    fun rememberDropsWhatTheBackendNoLongerSends() {
        val current = listOf(item("a", "sale"), item("b", "sale"))
        val posted = PhoneNotificationPlan.plan(listOf(item("b", "sale")), emptySet())

        assertEquals(setOf("a", "b"), PhoneNotificationPlan.remember(setOf("a", "gone"), posted, current))
    }
}
