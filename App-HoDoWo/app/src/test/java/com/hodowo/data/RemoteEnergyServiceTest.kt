package com.hodowo.data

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

/** `GET /api/energy/off-peak` (#16): request, answer and failures. */
class RemoteEnergyServiceTest {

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

    private fun service(token: String? = "token") =
        RemoteEnergyService(server.url("/").toString(), tokenProvider = { token })

    private val body = """
        {"country": "IT", "tariff": "F1-F2-F3", "source": "schedule",
         "now": {"band": "F1", "level": "peak", "until": "2026-12-09T19:00+01:00"},
         "next_cheap": {"from": "2026-12-09T23:00+01:00", "to": "2026-12-10T07:00+01:00"},
         "schedule": [{"from": "2026-12-09T10:00+01:00", "to": "2026-12-09T19:00+01:00", "band": "F1", "level": "peak"}],
         "prices": [],
         "cheapest_window": {"from": "2026-12-09T23:00+01:00", "to": "2026-12-10T07:00+01:00", "avg_eur_kwh": null},
         "tips": [{"appliance": "dishwasher", "start_at": "2026-12-09T23:00+01:00", "hours": 2}]}
    """.trimIndent()

    @Test
    fun askesForTheCountryWithTheToken() = runTest {
        server.enqueue(MockResponse().setBody(body))

        val offPeak = service().offPeak("IT")

        val request = server.takeRequest()
        assertEquals("/api/energy/off-peak?country=IT", request.path)
        assertEquals("Bearer token", request.getHeader("Authorization"))
        assertEquals("F1", offPeak.band)
        assertEquals(LEVEL_PEAK, offPeak.level)
        assertEquals("F1-F2-F3", offPeak.tariff)
        assertEquals("schedule", offPeak.source)
        assertTrue(offPeak.prices.isEmpty())
        assertNull(offPeak.cheapestAvgEurKwh)
        assertEquals("dishwasher", offPeak.tips.single().appliance)
        assertEquals(2, offPeak.tips.single().hours)
    }

    @Test
    fun withoutATokenNoAuthorizationIsSent() = runTest {
        server.enqueue(MockResponse().setBody(body))

        service(token = null).offPeak("ES")

        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun aBlankTokenIsNotSentEither() = runTest {
        server.enqueue(MockResponse().setBody(body))

        service(token = " ").offPeak("ES")

        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test(expected = IOException::class)
    fun aServerErrorIsAnIOException() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))

        service().offPeak("ES")
    }

    @Test(expected = IOException::class)
    fun anAnswerThatIsNotJsonIsAnIOException() = runTest {
        server.enqueue(MockResponse().setBody("<html>"))

        service().offPeak("ES")
    }

    @Test(expected = IOException::class)
    fun withoutABackendThereIsNoAdvice() = runTest {
        UnavailableEnergyService.offPeak("ES")
    }

    @Test
    fun anEmptyAnswerGetsSafeDefaults() {
        val offPeak = RemoteEnergyService.parseOffPeak(JSONObject("{}"))

        assertEquals("ES", offPeak.country)
        assertEquals("schedule", offPeak.source)
        assertEquals(LEVEL_MID, offPeak.level)
        assertEquals(0L, offPeak.until)
        assertNull(offPeak.nextCheapFrom)
        assertNull(offPeak.cheapestFrom)
        assertNull(offPeak.cheapestTo)
        assertNull(offPeak.cheapestAvgEurKwh)
        assertTrue(offPeak.schedule.isEmpty() && offPeak.prices.isEmpty() && offPeak.tips.isEmpty())
    }

    @Test
    fun entriesWithABadTimeAreSkipped() {
        val offPeak = RemoteEnergyService.parseOffPeak(
            JSONObject(
                """
                {"schedule": [{"from": "x", "to": "2026-12-09T19:00+01:00"},
                              {"from": "2026-12-09T10:00+01:00", "to": "y"},
                              {"from": "2026-12-09T10:00+01:00", "to": "2026-12-09T19:00+01:00", "band": "F1", "level": "peak"}],
                 "prices": [{"at": "never", "eur_kwh": 0.1}, {"at": "2026-12-09T10:00+01:00", "eur_kwh": 0.1, "level": "peak"}],
                 "tips": [{"appliance": "oven", "start_at": "soon"}, {"appliance": "oven", "start_at": "2026-12-09T23:00+01:00"}],
                 "cheapest_window": {"from": "2026-12-09T23:00+01:00", "to": "2026-12-10T02:00+01:00", "avg_eur_kwh": 0.05}}
                """.trimIndent()
            )
        )

        assertEquals(1, offPeak.schedule.size)
        assertEquals(1, offPeak.prices.size)
        assertEquals(0.1, offPeak.prices.single().eurKwh, 0.0)
        assertEquals(1, offPeak.tips.size)
        assertEquals(1, offPeak.tips.single().hours)
        assertEquals(0.05, offPeak.cheapestAvgEurKwh!!, 0.0)
        assertEquals(3 * 3_600_000L, offPeak.cheapestTo!! - offPeak.cheapestFrom!!)
    }

    @Test
    fun timesAreReadWithTheirOffset() {
        assertEquals(
            RemoteEnergyService.time("2026-12-09T13:00+00:00"),
            RemoteEnergyService.time("2026-12-09T14:00+01:00")
        )
        assertNull(RemoteEnergyService.time(null))
        assertNull(RemoteEnergyService.time("null"))
    }

    @Test
    fun theDefaultCountryComesFromThePhone() {
        assertTrue(offPeakCountry() in setOf("ES", "IT"))
    }
}
