package com.hodowo.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Default tariff used until the user changes it: 0.15 €/kWh. */
const val DEFAULT_PRICE_PER_KWH = 0.15

/**
 * The energy label of one appliance model (Backend#22): class, yearly kWh and,
 * when the label has them, water use and noise. [found] is false when the model
 * is not in the curated data; then no numbers are shown.
 */
data class ApplianceEfficiency(
    val found: Boolean,
    val brand: String,
    val model: String,
    val category: String?,
    val energyClass: String?,
    val annualKwh: Double?,
    val waterL: Double?,
    val noiseDb: Double?,
    /** Best class among the models of the same [category]. */
    val bestClass: String?,
    val pricePerKwh: Double,
    val estimatedYearlyCost: Double?,
    val currency: String = "EUR"
)

/** The backend refused the lookup; the message can be shown as it is. */
class EfficiencyException(message: String) : IOException(message)

interface ApplianceEfficiencyService {
    suspend fun lookup(
        brand: String,
        model: String,
        category: String? = null,
        pricePerKwh: Double? = null
    ): ApplianceEfficiency
}

object UnavailableApplianceEfficiencyService : ApplianceEfficiencyService {
    override suspend fun lookup(
        brand: String,
        model: String,
        category: String?,
        pricePerKwh: Double?
    ): ApplianceEfficiency = throw IOException("Efficiency data is not available")
}

/** [ApplianceEfficiencyService] backed by `GET /api/appliances/efficiency`. */
class RemoteApplianceEfficiencyService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ApplianceEfficiencyService {

    override suspend fun lookup(
        brand: String,
        model: String,
        category: String?,
        pricePerKwh: Double?
    ): ApplianceEfficiency {
        val url = buildString {
            append(backendUrl.trimEnd('/')).append(PATH)
            append("?brand=").append(encode(brand.trim()))
            append("&model=").append(encode(model.trim()))
            category?.trim()?.takeIf { it.isNotEmpty() }?.let { append("&category=").append(encode(it)) }
            pricePerKwh?.let { append("&price_per_kwh=").append(it) }
        }
        val builder = Request.Builder().url(url).get()
        tokenProvider()?.takeIf { it.isNotBlank() }?.let { builder.header("Authorization", "Bearer $it") }
        val text = withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> body
                    response.code == HTTP_UNAUTHORIZED ->
                        throw IOException("Not authorized: please sign in again")
                    else -> throw EfficiencyException(detailOf(body) ?: "Could not load the efficiency data (${response.code})")
                }
            }
        }
        return parse(text)
    }

    companion object {
        internal const val PATH = "/api/appliances/efficiency"
        private const val HTTP_UNAUTHORIZED = 401

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10L, TimeUnit.SECONDS)
            .readTimeout(15L, TimeUnit.SECONDS)
            .build()

        private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

        internal fun detailOf(body: String): String? = try {
            JSONObject(body).optString("detail").takeIf { it.isNotBlank() }
        } catch (e: JSONException) {
            null
        }

        internal fun parse(text: String): ApplianceEfficiency {
            val json = try {
                JSONObject(text)
            } catch (e: JSONException) {
                throw IOException("Invalid server response", e)
            }
            return ApplianceEfficiency(
                found = json.optBoolean("found", false),
                brand = json.optString("brand"),
                model = json.optString("model"),
                category = json.optString("category").takeIf { it.isNotBlank() && it != "null" },
                energyClass = json.optString("energy_class").takeIf { it.isNotBlank() && it != "null" },
                annualKwh = json.optDoubleOrNull("annual_kwh"),
                waterL = json.optDoubleOrNull("water_l"),
                noiseDb = json.optDoubleOrNull("noise_db"),
                bestClass = json.optString("best_class").takeIf { it.isNotBlank() && it != "null" },
                pricePerKwh = json.optDouble("price_per_kwh", DEFAULT_PRICE_PER_KWH)
                    .takeUnless { it.isNaN() } ?: DEFAULT_PRICE_PER_KWH,
                estimatedYearlyCost = json.optDoubleOrNull("estimated_yearly_cost"),
                currency = json.optString("currency", "EUR").ifBlank { "EUR" }
            )
        }

        private fun JSONObject.optDoubleOrNull(name: String): Double? {
            if (!has(name) || isNull(name)) return null
            return optDouble(name).takeUnless { it.isNaN() }
        }
    }
}
