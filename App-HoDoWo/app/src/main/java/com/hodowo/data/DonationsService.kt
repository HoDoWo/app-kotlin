package com.hodowo.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The PaymentIntent a donation starts (Backend#20), ready for the Stripe PaymentSheet. */
data class DonationIntent(
    val donationId: String,
    val amountCents: Int,
    val currency: String,
    val clientSecret: String
)

/** One donation in the user's history. It is never a marketplace order. */
data class Donation(
    val donationId: String,
    val amountCents: Int,
    val currency: String,
    /** "pending", "paid" or "failed". */
    val status: String,
    val createdAt: Long?,
    val paidAt: Long?
)

/** The backend refused the donation; the message can be shown as it is. */
class DonationException(message: String) : IOException(message)

interface DonationsService {
    /** Starts a one-off donation and returns what the PaymentSheet needs. */
    suspend fun createDonation(amountCents: Int): DonationIntent

    /** The signed-in user's donations, newest first. */
    suspend fun listDonations(): List<Donation>
}

object UnavailableDonationsService : DonationsService {
    override suspend fun createDonation(amountCents: Int): DonationIntent =
        throw IOException("Donations are not available")

    override suspend fun listDonations(): List<Donation> =
        throw IOException("Donations are not available")
}

/**
 * [DonationsService] backed by `POST /api/donations` and `GET /api/donations`
 * (app-kotlin #20). Card data never passes through the app: it is entered in
 * Stripe's own sheet.
 */
class RemoteDonationsService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : DonationsService {

    override suspend fun createDonation(amountCents: Int): DonationIntent {
        val body = JSONObject().put("amount_cents", amountCents).toString()
        val text = call("POST", body, "The donation could not be started")
        return parseIntent(text)
    }

    override suspend fun listDonations(): List<Donation> {
        val text = call("GET", null, "Could not load your donations")
        return parseDonations(text)
    }

    private suspend fun call(method: String, body: String?, fallback: String): String {
        val builder = Request.Builder().url("${backendUrl.trimEnd('/')}$PATH")
        if (method == "POST") {
            builder.post((body ?: "").toRequestBody(JSON))
        } else {
            builder.get()
        }
        tokenProvider()?.takeIf { it.isNotBlank() }?.let { builder.header("Authorization", "Bearer $it") }
        return withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> text
                    response.code == HTTP_UNAUTHORIZED ->
                        throw IOException("Not authorized: please sign in again")
                    else -> throw DonationException(detailOf(text) ?: "$fallback (${response.code})")
                }
            }
        }
    }

    companion object {
        internal const val PATH = "/api/donations"
        private const val HTTP_UNAUTHORIZED = 401
        private val JSON = "application/json".toMediaType()

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(30L, TimeUnit.SECONDS)
            .build()

        /** FastAPI "detail": a text, or an object with a "message". */
        internal fun detailOf(body: String): String? = try {
            when (val detail = JSONObject(body).opt("detail")) {
                is String -> detail.takeIf { it.isNotBlank() }
                is JSONObject -> detail.optString("message").takeIf { it.isNotBlank() }
                else -> null
            }
        } catch (e: JSONException) {
            null
        }

        internal fun parseIntent(text: String): DonationIntent {
            val json = try {
                JSONObject(text)
            } catch (e: JSONException) {
                throw IOException("Invalid server response", e)
            }
            val secret = json.optString("client_secret").takeIf { it.isNotBlank() }
                ?: throw IOException("Invalid server response: the payment secret is missing")
            return DonationIntent(
                donationId = json.optString("donation_id"),
                amountCents = json.optInt("amount_cents", 0),
                currency = json.optString("currency", "eur").ifBlank { "eur" },
                clientSecret = secret
            )
        }

        internal fun parseDonations(text: String): List<Donation> {
            val root = try {
                JSONObject(text)
            } catch (e: JSONException) {
                throw IOException("Invalid server response", e)
            }
            val array: JSONArray = root.optJSONArray("donations") ?: JSONArray()
            return (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { donation ->
                    Donation(
                        donationId = donation.optString("donation_id"),
                        amountCents = donation.optInt("amount_cents", 0),
                        currency = donation.optString("currency", "eur").ifBlank { "eur" },
                        status = donation.optString("status", "pending"),
                        createdAt = donation.optLong("created_at", 0L).takeIf { it > 0 },
                        paidAt = donation.optLong("paid_at", 0L).takeIf { it > 0 }
                    )
                }
            }
        }
    }
}
