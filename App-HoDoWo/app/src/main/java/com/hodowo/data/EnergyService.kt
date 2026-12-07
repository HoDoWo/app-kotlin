package com.hodowo.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

const val LEVEL_CHEAP = "cheap"
const val LEVEL_MID = "mid"
const val LEVEL_PEAK = "peak"

/** One hour of the Spanish PVPC price, in €/kWh. */
data class HourPrice(val at: Long, val eurKwh: Double, val level: String)

/** A stretch of hours in the same tariff band. */
data class BandSegment(val from: Long, val to: Long, val band: String, val level: String)

/** When to start an appliance ("washer", "dishwasher", "dryer", "oven"). */
data class ApplianceTip(val appliance: String, val startAt: Long, val hours: Int)

/**
 * Off-peak electricity (#16): the band now, the next cheap hours, the cheapest 3 hours and
 * when to run the appliances. Times are epoch milliseconds. Backend docs/off-peak.md.
 */
data class OffPeak(
    val country: String,
    /** "2.0TD" (Spain) or "F1-F2-F3" (Italy). */
    val tariff: String,
    /** "ree" when the Spanish hourly prices were read, "schedule" when only the bands are known. */
    val source: String,
    /** "valle", "llano", "punta" or "F1", "F2", "F3". */
    val band: String,
    /** [LEVEL_CHEAP], [LEVEL_MID] or [LEVEL_PEAK]. */
    val level: String,
    val until: Long,
    val nextCheapFrom: Long?,
    val cheapestFrom: Long?,
    val cheapestTo: Long?,
    val cheapestAvgEurKwh: Double?,
    val schedule: List<BandSegment>,
    val prices: List<HourPrice>,
    val tips: List<ApplianceTip>
)

interface EnergyService {
    suspend fun offPeak(country: String): OffPeak
}

object UnavailableEnergyService : EnergyService {
    override suspend fun offPeak(country: String): OffPeak = throw IOException("Off-peak advice is not available")
}

/** [EnergyService] backed by `GET /api/energy/off-peak`. */
class RemoteEnergyService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : EnergyService {

    override suspend fun offPeak(country: String): OffPeak {
        val builder = Request.Builder().url("${backendUrl.trimEnd('/')}$PATH?country=${country.take(2)}").get()
        tokenProvider()?.takeIf { it.isNotBlank() }?.let { builder.header("Authorization", "Bearer $it") }
        val body = withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Server error ${response.code}")
                response.body?.string().orEmpty()
            }
        }
        return try {
            parseOffPeak(JSONObject(body))
        } catch (e: JSONException) {
            throw IOException("Invalid server response", e)
        }
    }

    companion object {
        internal const val PATH = "/api/energy/off-peak"

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10L, TimeUnit.SECONDS)
            .readTimeout(15L, TimeUnit.SECONDS)
            .build()

        /** "2026-12-09T14:00+01:00" (minutes, with the offset) as epoch ms; java.time needs API 26. */
        internal fun time(value: String?): Long? = try {
            value?.takeIf { it.isNotBlank() && it != "null" }?.let {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mmXXX", Locale.US).parse(it)?.time
            }
        } catch (e: ParseException) {
            null
        }

        private fun JSONArray?.objects(): List<JSONObject> =
            if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

        internal fun parseOffPeak(json: JSONObject): OffPeak {
            val now = json.optJSONObject("now") ?: JSONObject()
            val window = json.optJSONObject("cheapest_window")
            return OffPeak(
                country = json.optString("country", "ES"),
                tariff = json.optString("tariff"),
                source = json.optString("source", "schedule"),
                band = now.optString("band"),
                level = now.optString("level", LEVEL_MID),
                until = time(now.optString("until")) ?: 0L,
                nextCheapFrom = time(json.optJSONObject("next_cheap")?.optString("from")),
                cheapestFrom = time(window?.optString("from")),
                cheapestTo = time(window?.optString("to")),
                cheapestAvgEurKwh = window?.takeUnless { it.isNull("avg_eur_kwh") }?.optDouble("avg_eur_kwh")
                    ?.takeUnless { it.isNaN() },
                schedule = json.optJSONArray("schedule").objects().mapNotNull { segment ->
                    val from = time(segment.optString("from")) ?: return@mapNotNull null
                    val to = time(segment.optString("to")) ?: return@mapNotNull null
                    BandSegment(from, to, segment.optString("band"), segment.optString("level"))
                },
                prices = json.optJSONArray("prices").objects().mapNotNull { price ->
                    val at = time(price.optString("at")) ?: return@mapNotNull null
                    HourPrice(at, price.optDouble("eur_kwh", 0.0), price.optString("level"))
                },
                tips = json.optJSONArray("tips").objects().mapNotNull { tip ->
                    val start = time(tip.optString("start_at")) ?: return@mapNotNull null
                    ApplianceTip(tip.optString("appliance"), start, tip.optInt("hours", 1))
                }
            )
        }
    }
}

/**
 * The tariff country (#16): the phone's region when it is Spain or Italy, otherwise the app
 * language (Italian → Italy, anything else → Spain, where the team and the PVPC data are).
 */
fun offPeakCountry(region: String = Locale.getDefault().country, language: String = requestLanguage()): String = when {
    region.equals("ES", ignoreCase = true) -> "ES"
    region.equals("IT", ignoreCase = true) -> "IT"
    language == "it" -> "IT"
    else -> "ES"
}
