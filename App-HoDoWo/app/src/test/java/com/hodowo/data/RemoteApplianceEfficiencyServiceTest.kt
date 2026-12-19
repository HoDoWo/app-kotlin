package com.hodowo.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** `GET /api/appliances/efficiency` calls of [RemoteApplianceEfficiencyService] (#22). */
class RemoteApplianceEfficiencyServiceTest {

    private lateinit var server: MockWebServer
    private var token: String? = "token-abc"
    private lateinit var service: RemoteApplianceEfficiencyService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = RemoteApplianceEfficiencyService(backendUrl = server.url("/").toString(), tokenProvider = { token })
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun lookupSendsEncodedQueryAuthAndParsesTheLabel() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"found": true, "brand": "Bosch", "model": "WAN 28", "category": "washing machine",
                    "energy_class": "A", "annual_kwh": 92, "water_l": 8500, "noise_db": 72,
                    "best_class": "A+++", "price_per_kwh": 0.15, "estimated_yearly_cost": 13.8,
                    "currency": "EUR"}"""
            )
        )

        val data = service.lookup("Bosch", "WAN 28", "washing machine", 0.15)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals(
            "/api/appliances/efficiency?brand=Bosch&model=WAN+28&category=washing+machine&price_per_kwh=0.15",
            request.path
        )
        assertEquals("Bearer token-abc", request.getHeader("Authorization"))
        assertTrue(data.found)
        assertEquals("A", data.energyClass)
        assertEquals(92.0, data.annualKwh!!, 0.001)
        assertEquals(8500.0, data.waterL!!, 0.001)
        assertEquals(72.0, data.noiseDb!!, 0.001)
        assertEquals("A+++", data.bestClass)
        assertEquals(0.15, data.pricePerKwh, 0.0001)
        assertEquals(13.8, data.estimatedYearlyCost!!, 0.001)
    }

    @Test
    fun optionalParamsAreOmittedAndNoTokenMeansNoHeader() = runTest {
        token = null
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"found": false, "brand": "Acme", "model": "X1", "best_class": null, "price_per_kwh": 0.15}"""
            )
        )

        service.lookup("Acme", "X1")

        val request = server.takeRequest()
        assertEquals("/api/appliances/efficiency?brand=Acme&model=X1", request.path)
        assertNull(request.getHeader("Authorization"))
    }

    @Test
    fun unknownModelIsNotFoundWithoutInventedNumbers() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"found": false, "brand": "Acme", "model": "X1", "category": null,
                    "best_class": null, "price_per_kwh": 0.15, "currency": "EUR"}"""
            )
        )

        val data = service.lookup("Acme", "X1")

        assertFalse(data.found)
        assertNull(data.energyClass)
        assertNull(data.annualKwh)
        assertNull(data.bestClass)
        assertNull(data.estimatedYearlyCost)
    }

    @Test
    fun detailIsShownForBackendErrors() = runTest {
        server.enqueue(MockResponse().setResponseCode(422).setBody("""{"detail": "brand and model are required"}"""))

        try {
            service.lookup("Acme", "X1")
            fail("expected an exception")
        } catch (e: EfficiencyException) {
            assertEquals("brand and model are required", e.message)
        }
    }

    @Test
    fun unavailableServiceIsReported() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"detail": "efficiency data is unavailable"}"""))

        try {
            service.lookup("Acme", "X1")
            fail("expected an exception")
        } catch (e: EfficiencyException) {
            assertEquals("efficiency data is unavailable", e.message)
        }
    }

    @Test
    fun unauthorizedIsAnIoException() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"detail": "sign in"}"""))

        try {
            service.lookup("Acme", "X1")
            fail("expected an exception")
        } catch (e: IOException) {
            assertEquals("Not authorized: please sign in again", e.message)
        }
    }

    @Test
    fun invalidJsonIsRejected() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("<>"))

        try {
            service.lookup("Acme", "X1")
            fail("expected an exception")
        } catch (e: IOException) {
            assertEquals("Invalid server response", e.message)
        }
    }
}
