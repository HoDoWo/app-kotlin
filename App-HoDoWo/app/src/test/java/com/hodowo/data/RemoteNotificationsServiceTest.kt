package com.hodowo.data

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RemoteNotificationsServiceTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun service(token: String? = "token-abc") =
        RemoteNotificationsService(server.url("/").toString(), tokenProvider = { token })

    @Test
    fun notificationsAreReadWithTheToken() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"items": [
                    {"id": "conversation:c1:5", "kind": "offer", "title": "New offer: €80.00",
                     "body": "Anna wants to buy Old fridge", "image_url": "https://x.test/f.jpg",
                     "created_at": 5, "unread": true, "target": {"type": "conversation", "id": "c1"}},
                    {"id": "price:c2:2500", "kind": "price_drop", "title": "Price drop in your cart",
                     "body": "Pump now costs €25.00", "image_url": null, "created_at": null,
                     "unread": true, "target": {"type": "cart"}}
                ], "unread": 2}"""
            )
        )

        val items = service().notifications()

        val request = server.takeRequest()
        assertEquals("/api/notifications", request.path)
        assertEquals("Bearer token-abc", request.getHeader("Authorization"))
        assertEquals(2, items.size)
        assertEquals(NotificationTarget.Conversation("c1"), items[0].target)
        assertEquals("https://x.test/f.jpg", items[0].imageUrl)
        assertEquals(5L, items[0].createdAt)
        assertEquals(NotificationTarget.Cart, items[1].target)
        assertNull(items[1].imageUrl)
        assertNull(items[1].createdAt)
    }

    @Test
    fun signedOutThereIsNothingToAsk() = runTest {
        assertEquals(emptyList<AppNotification>(), service(token = null).notifications())
        assertEquals(0, server.requestCount)
    }

    @Test(expected = IOException::class)
    fun aServerErrorIsAnIOException() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        service().notifications()
    }

    @Test(expected = IOException::class)
    fun anInvalidAnswerIsAnIOException() = runTest {
        server.enqueue(MockResponse().setBody("not json"))
        service().notifications()
    }

    @Test
    fun aSponsoredProductOpensItsPage() {
        val items = RemoteNotificationsService.parse(
            JSONObject(
                """{"items": [{"id": "sponsored:p1", "kind": "sponsored", "title": "Sponsored", "body": "Filter",
                    "unread": false, "target": {"type": "product", "id": "p1", "product": {
                    "id": "p1", "type": "new", "title": "Bosch filter", "partner_name": "Bosch Store",
                    "price_cents": 1999, "sponsored": true, "listing_kind": "part", "image_url": "https://x.test/p.jpg"}}}]}"""
            )
        )

        val product = (items.single().target as NotificationTarget.Product).product
        assertEquals("p1", product.id)
        assertEquals("new", product.type)
        assertEquals(19.99, product.price, 0.001)
        assertEquals("Bosch Store", product.partnerName)
        assertTrue(product.sponsored)
        assertTrue(product.isPart)
    }

    @Test
    fun aSaleOpensMyListings() {
        val items = RemoteNotificationsService.parse(
            JSONObject(
                """{"items": [{"id": "sale:o1", "kind": "sale", "title": "Sold: Drum belt",
                    "body": "Paid €12.00, to ship", "created_at": 1700000000000,
                    "unread": true, "target": {"type": "my_listings"}}]}"""
            )
        )

        assertEquals("sale", items.single().kind)
        assertEquals(NotificationTarget.MyListings, items.single().target)
    }

    @Test
    fun itemsWithoutIdOrWithAnUnknownTargetAreHandled() {
        val items = RemoteNotificationsService.parse(
            JSONObject(
                """{"items": [{"kind": "message"}, {"id": "x", "target": {"type": "somewhere"}},
                    {"id": "y", "target": {"type": "product"}}, "not an object"]}"""
            )
        )

        assertEquals(listOf("x", "y"), items.map { it.id })
        assertTrue(items.all { it.target == null })
        assertEquals("message", items[0].kind)
    }

    @Test
    fun withoutABackendThereAreNoNotifications() = runTest {
        assertEquals(emptyList<AppNotification>(), UnavailableNotificationsService.notifications())
    }

    @Test
    fun seenNotificationsAreKeptOnThePhone() {
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        val prefs = mockk<SharedPreferences> {
            every { getStringSet("seen_notifications", emptySet()) } returns setOf("a")
            every { edit() } returns editor
        }
        every { editor.putStringSet(any(), any()) } returns editor
        val store = PrefsNotificationSeenStore(prefs)

        assertEquals(setOf("a"), store.seen())
        store.save(setOf("a", "b"))

        verify { editor.putStringSet("seen_notifications", setOf("a", "b")) }
        verify { editor.apply() }
    }

    @Test
    fun thePhoneSendsCountryLastSearchesAndLanguage() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"items": [
                    {"id": "tip:2026-12-14", "kind": "tip", "title": "Lavatrice · consiglio", "body": "Lava a 30 °C",
                     "unread": false, "target": {"type": "home"}},
                    {"id": "parcel:o1:ready", "kind": "parcel_ready", "title": "Pacco pronto", "body": "Pump",
                     "unread": true, "target": {"type": "order", "id": "o1"}},
                    {"id": "payout:o2", "kind": "money_available", "title": "Soldi disponibili", "body": "Fridge",
                     "unread": true, "target": {"type": "payouts"}}
                ], "unread": 2}"""
            )
        )
        val service = RemoteNotificationsService(
            server.url("/").toString(), tokenProvider = { "token-abc" }, language = { "it" }
        )

        val items = service.phoneNotifications("ES", listOf("pump", "a b", "c", "d", "e", "sixth"))

        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("ES", url.queryParameter("country"))
        assertEquals(listOf("pump", "a b", "c", "d", "e"), url.queryParameterValues("q"))
        assertEquals("it", request.getHeader("Accept-Language"))
        assertEquals(
            listOf(NotificationTarget.Home, NotificationTarget.Orders, NotificationTarget.Payouts),
            items.map { it.target }
        )
    }

    @Test
    fun withoutABackendThePhoneGetsTheBellList() = runTest {
        val bell = listOf(
            AppNotification("m1", "message", "Anna", "Hi", null, 1L, true, NotificationTarget.Conversation("c1"))
        )
        val service = object : NotificationsService {
            override suspend fun notifications(): List<AppNotification> = bell
        }

        assertEquals(bell, service.phoneNotifications("IT", listOf("pump")))
        assertEquals(emptyList<AppNotification>(), UnavailableNotificationsService.phoneNotifications("ES", emptyList()))
    }
}
