package com.hodowo.data

import com.hodowo.ui.kwhPrice
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** Off-peak electricity (#16): the backend answer, the tariff country and the €/kWh price. */
class OffPeakTest {

    private val answer = """
        {"country": "ES", "tariff": "2.0TD", "source": "ree",
         "now": {"band": "punta", "level": "peak", "until": "2026-12-09T14:00+01:00"},
         "next_cheap": {"from": "2026-12-10T00:00+01:00", "to": "2026-12-10T08:00+01:00"},
         "schedule": [{"from": "2026-12-09T11:00+01:00", "to": "2026-12-09T14:00+01:00", "band": "punta", "level": "peak"}],
         "prices": [{"at": "2026-12-09T11:00+01:00", "eur_kwh": 0.1534, "level": "peak"}],
         "cheapest_window": {"from": "2026-12-09T14:00+01:00", "to": "2026-12-09T17:00+01:00", "avg_eur_kwh": 0.0612},
         "tips": [{"appliance": "washer", "start_at": "2026-12-09T14:00+01:00", "hours": 2}]}
    """.trimIndent()

    @Test
    fun theAnswerIsRead() {
        val offPeak = RemoteEnergyService.parseOffPeak(JSONObject(answer))

        assertEquals("punta", offPeak.band)
        assertEquals(LEVEL_PEAK, offPeak.level)
        // 14:00 in Madrid (UTC+1) is 13:00 UTC.
        assertEquals(1_796_821_200_000L, offPeak.until)
        assertEquals(0.0612, offPeak.cheapestAvgEurKwh!!, 0.0)
        assertEquals(1, offPeak.prices.size)
        assertEquals(3 * 3_600_000L, offPeak.schedule.single().to - offPeak.schedule.single().from)
        assertEquals("washer", offPeak.tips.single().appliance)
    }

    @Test
    fun withoutPricesTheWindowHasNoAverage() {
        val json = JSONObject(answer).apply {
            put("cheapest_window", JSONObject("""{"from": "2026-12-10T00:00+01:00", "to": "2026-12-10T08:00+01:00", "avg_eur_kwh": null}"""))
            put("next_cheap", JSONObject.NULL)
        }

        val offPeak = RemoteEnergyService.parseOffPeak(json)

        assertNull(offPeak.cheapestAvgEurKwh)
        assertNull(offPeak.nextCheapFrom)
    }

    @Test
    fun aBadTimeIsIgnored() {
        assertNull(RemoteEnergyService.time("yesterday"))
        assertNull(RemoteEnergyService.time(""))
    }

    @Test
    fun theCountryFollowsTheRegionThenTheLanguage() {
        assertEquals("IT", offPeakCountry(region = "IT", language = "es"))
        assertEquals("ES", offPeakCountry(region = "ES", language = "it"))
        assertEquals("IT", offPeakCountry(region = "GB", language = "it"))
        assertEquals("ES", offPeakCountry(region = "", language = "ca"))
        assertEquals("ES", offPeakCountry(region = "FR", language = "en"))
    }

    @Test
    fun pricesPerKwhHaveThreeDecimals() {
        assertEquals("0,061 €", kwhPrice(0.0612, Locale.forLanguageTag("es")).replace(' ', ' '))
        assertEquals("€0.061", kwhPrice(0.0612, Locale.forLanguageTag("en")))
    }
}
