package com.hodowo.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RemoteSalesServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: RemoteSalesService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = RemoteSalesService(
            backendUrl = server.url("/").toString(),
            tokenProvider = { "token-sales" }
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String, code: Int = 200) = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    @Test
    fun pickupPointsEncodesQueryAndParsesPoints() = runTest {
        server.enqueue(
            json("""{"points": [{"id": "p1", "name": "Locker 1", "address": "Main St 5", "city": "Lleida", "postal_code": "25001"}]}""")
        )

        val points = service.pickupPoints("InPost locker", " 25001 ")

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertTrue(request.path!!.startsWith("/api/marketplace/shipping/points?carrier=InPost%20locker&zip=25001"))
        assertEquals("Bearer token-sales", request.getHeader("Authorization"))
        assertEquals(1, points.size)
        assertEquals("p1", points[0].id)
        assertEquals("Locker 1", points[0].name)
    }

    @Test
    fun listSalesReadsSalesArray() = runTest {
        server.enqueue(
            json("""{"sales": [{"order_id": "s1", "checkout_id": "c1", "seller_name": "Marc", "subtotal_cents": 2000, "total_cents": 2500, "status": "paid"}]}""")
        )

        val sales = service.listSales()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/marketplace/sales", request.path)
        assertEquals(1, sales.size)
        assertEquals("s1", sales[0].orderId)
    }

    @Test
    fun markShippedPostsToShipEndpoint() = runTest {
        server.enqueue(
            json("""{"order_id": "s1", "checkout_id": "c1", "seller_name": "Marc", "subtotal_cents": 2000, "total_cents": 2500, "status": "shipped"}""")
        )

        val order = service.markShipped("s1")

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/marketplace/sales/s1/ship", request.path)
        assertEquals("s1", order.orderId)
    }

    @Test
    fun markHandedOverSendsTheBuyersCode() = runTest {
        server.enqueue(
            json("""{"order_id": "s1", "checkout_id": "c1", "seller_name": "Marc", "subtotal_cents": 2000, "total_cents": 2500, "status": "paid", "handed_over_at": 9}""")
        )

        val order = service.markHandedOver("s1", " 482913 ")

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/marketplace/sales/s1/handed-over", request.path)
        assertEquals("482913", org.json.JSONObject(request.body.readUtf8()).getString("code"))
        assertEquals(9L, order.handedOverAt)
    }

    @Test
    fun aWrongOrLockedCodeIsATypedError() = runTest {
        server.enqueue(json("""{"detail": {"reason": "wrong_pickup_code", "attempts_left": 2}}""", 422))
        server.enqueue(json("""{"detail": {"reason": "pickup_code_locked", "retry_after_seconds": 900}}""", 429))

        val wrong = refusalOf { service.markHandedOver("s1", "000000") }
        val locked = refusalOf { service.markHandedOver("s1", "000000") }

        assertEquals(2, wrong.attemptsLeft)
        assertFalse(wrong.locked)
        assertTrue(locked.locked)
    }

    private suspend fun refusalOf(call: suspend () -> Unit): PickupCodeException = try {
        call()
        throw AssertionError("expected a PickupCodeException")
    } catch (e: PickupCodeException) {
        e
    }

    @Test
    fun labelDownloadsPngOrPdf() = runTest {
        val pngBytes = byteArrayOf(1, 2, 3)
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(pngBytes)))

        val resultPng = service.label("s1", pdf = false)

        val requestPng = server.takeRequest()
        assertEquals("/api/marketplace/sales/s1/label.png", requestPng.path)
        assertArrayEquals(pngBytes, resultPng)

        val pdfBytes = byteArrayOf(4, 5, 6)
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(pdfBytes)))

        val resultPdf = service.label("s1", pdf = true)

        val requestPdf = server.takeRequest()
        assertEquals("/api/marketplace/sales/s1/label.pdf", requestPdf.path)
        assertArrayEquals(pdfBytes, resultPdf)
    }

    @Test(expected = IOException::class)
    fun unauthorizedRequestThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))

        service.listSales()
    }

    @Test(expected = IOException::class)
    fun clientErrorWithDetailThrowsDetailMessage() = runTest {
        server.enqueue(json("""{"detail": "Parcel already shipped"}""", code = 400))

        service.markShipped("s1")
    }

    @Test(expected = IOException::class)
    fun serverErrorThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))

        service.listSales()
    }

    @Test(expected = IOException::class)
    fun malformedJsonThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))

        service.listSales()
    }

    // ---------- UnavailableSalesService ----------

    @Test(expected = IOException::class)
    fun unavailablePickupPointsThrows() = runTest {
        UnavailableSalesService.pickupPoints("carrier", "25001")
    }

    @Test
    fun unavailableListSalesReturnsEmpty() = runTest {
        assertTrue(UnavailableSalesService.listSales().isEmpty())
    }

    @Test(expected = IOException::class)
    fun unavailableMarkShippedThrows() = runTest {
        UnavailableSalesService.markShipped("s1")
    }

    @Test(expected = IOException::class)
    fun unavailableMarkHandedOverThrows() = runTest {
        UnavailableSalesService.markHandedOver("s1", "482913")
    }

    @Test(expected = IOException::class)
    fun unavailableLabelThrows() = runTest {
        UnavailableSalesService.label("s1", false)
    }
}
