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

/** The IBAN a seller is paid on, always masked ("ES91 **** … 1332"). */
data class PayoutMethod(
    val holder: String,
    val ibanMasked: String,
    val ibanLast4: String,
    val country: String,
    /** "verified" in test mode as soon as the IBAN is valid. */
    val status: String
)

data class Payout(val id: String, val amountCents: Int, val ibanLast4: String, val status: String, val createdAt: Long)

/** The seller's money: [pendingCents] until delivery, then [availableCents] to withdraw. */
data class PayoutBalance(
    val availableCents: Int = 0,
    val pendingCents: Int = 0,
    val withdrawnCents: Int = 0,
    val method: PayoutMethod? = null,
    val payouts: List<Payout> = emptyList(),
    val minWithdrawalCents: Int = 100
)

/**
 * Why the backend refused an IBAN or a holder: [field] "iban" | "holder",
 * [reason] "format" | "country" | "length" | "checksum" | "invalid", or for the holder
 * (it must be the account's own name) "name_mismatch", "close_match" (with the
 * [accountName] to suggest), "account_name_missing", "account_name_incomplete" and, when
 * withdrawing after the account was renamed, "name_changed".
 */
class PayoutMethodException(val field: String, val reason: String, val accountName: String? = null) :
    IOException("$field: $reason")

interface PayoutsService {
    suspend fun balance(): PayoutBalance
    suspend fun saveMethod(holder: String, iban: String): PayoutMethod
    suspend fun deleteMethod()
    suspend fun withdraw(): PayoutBalance
}

object UnavailablePayoutsService : PayoutsService {
    private const val MESSAGE = "Payouts are not available right now"

    override suspend fun balance(): PayoutBalance = PayoutBalance()
    override suspend fun saveMethod(holder: String, iban: String): PayoutMethod = throw IOException(MESSAGE)
    override suspend fun deleteMethod() {
        throw IOException(MESSAGE)
    }
    override suspend fun withdraw(): PayoutBalance = throw IOException(MESSAGE)
}

/** [PayoutsService] backed by `/api/payouts` (Backend docs/payouts.md). */
class RemotePayoutsService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PayoutsService {

    override suspend fun balance(): PayoutBalance = parseBalance(call(request(PAYOUTS_PATH).get()))

    override suspend fun saveMethod(holder: String, iban: String): PayoutMethod {
        val body = JSONObject().put("holder", holder.trim()).put("iban", iban.trim())
        return parseMethod(call(request("$PAYOUTS_PATH/method").put(body.toString().toRequestBody(JSON))))
            ?: throw IOException("Invalid server response")
    }

    override suspend fun deleteMethod() {
        call(request("$PAYOUTS_PATH/method").delete())
    }

    override suspend fun withdraw(): PayoutBalance =
        parseBalance(call(request("$PAYOUTS_PATH/withdraw").post(ByteArray(0).toRequestBody(JSON))))

    private fun request(path: String) = Request.Builder().url("${backendUrl.trimEnd('/')}$path")

    private suspend fun call(builder: Request.Builder): JSONObject {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        val text = withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> body
                    response.code == HTTP_UNAUTHORIZED -> throw IOException("Not authorized: please sign in again")
                    response.code in 400..499 -> throw refusal(body)
                    else -> throw IOException("Server error ${response.code}")
                }
            }
        }
        if (text.isBlank()) return JSONObject()
        return try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw IOException("Invalid server response", e)
        }
    }

    companion object {
        internal const val PAYOUTS_PATH = "/api/payouts"
        private const val HTTP_UNAUTHORIZED = 401
        private val JSON = "application/json".toMediaType()

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(30L, TimeUnit.SECONDS)
            .build()

        /** 422 {field, reason} for a bad IBAN or holder; any other refusal keeps the server's text. */
        internal fun refusal(body: String): IOException {
            val detail = try {
                JSONObject(body).opt("detail")
            } catch (e: JSONException) {
                null
            }
            return when (detail) {
                is JSONObject -> PayoutMethodException(
                    detail.optString("field"),
                    detail.optString("reason"),
                    detail.optString("account_name").takeIf { it.isNotBlank() }
                )
                is String -> IOException(detail)
                else -> IOException("Request refused")
            }
        }

        internal fun parseMethod(json: JSONObject?): PayoutMethod? {
            json ?: return null
            val masked = json.optString("iban_masked").takeIf { it.isNotBlank() } ?: return null
            return PayoutMethod(
                holder = json.optString("holder"),
                ibanMasked = masked,
                ibanLast4 = json.optString("iban_last4"),
                country = json.optString("country"),
                status = json.optString("status")
            )
        }

        internal fun parseBalance(json: JSONObject): PayoutBalance {
            val payouts = json.optJSONArray("payouts") ?: JSONArray()
            return PayoutBalance(
                availableCents = json.optInt("available_cents", 0),
                pendingCents = json.optInt("pending_cents", 0),
                withdrawnCents = json.optInt("withdrawn_cents", 0),
                method = if (json.isNull("method")) null else parseMethod(json.optJSONObject("method")),
                payouts = (0 until payouts.length()).mapNotNull { index ->
                    payouts.optJSONObject(index)?.let {
                        Payout(
                            id = it.optString("payout_id"),
                            amountCents = it.optInt("amount_cents", 0),
                            ibanLast4 = it.optString("iban_last4"),
                            status = it.optString("status"),
                            createdAt = it.optLong("created_at", 0L)
                        )
                    }
                },
                minWithdrawalCents = json.optInt("min_withdrawal_cents", 100)
            )
        }
    }
}

/**
 * The IBAN check the backend also does (ISO 13616: format, length per country, mod-97), so the
 * form says what is wrong while the seller types. Returns null when valid, else the reason.
 */
fun ibanProblem(value: String): String? {
    val iban = value.filterNot { it.isWhitespace() || it == '-' }.uppercase()
    if (!Regex("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$").matches(iban)) return "format"
    val expected = IBAN_LENGTHS[iban.take(2)] ?: return "country"
    if (iban.length != expected) return "length"
    val rearranged = iban.drop(4) + iban.take(4)
    var remainder = 0
    for (char in rearranged) {
        val digits = if (char.isDigit()) char.toString() else (char - 'A' + 10).toString()
        for (digit in digits) remainder = (remainder * 10 + (digit - '0')) % 97
    }
    return if (remainder == 1) null else "checksum"
}

/** "ES9121000418450200051332" → "ES91 2100 0418 4502 0005 1332", as the seller types it. */
fun formatIban(value: String): String =
    value.filterNot { it.isWhitespace() || it == '-' }.uppercase().chunked(4).joinToString(" ")

private val IBAN_LENGTHS = mapOf(
    "AD" to 24, "AT" to 20, "BE" to 16, "CH" to 21, "DE" to 22, "DK" to 18, "ES" to 24, "FI" to 18, "FR" to 27,
    "GB" to 22, "GR" to 27, "IE" to 22, "IT" to 27, "LU" to 20, "MC" to 27, "NL" to 18, "NO" to 15, "PL" to 28,
    "PT" to 25, "SE" to 24, "SM" to 27
)
