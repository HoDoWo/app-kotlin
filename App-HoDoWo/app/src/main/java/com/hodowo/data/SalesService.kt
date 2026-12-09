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
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Test shipping like Vinted (Backend docs/shipping.md): pickup points for the buyer, and the
 * seller's sales with their label and drop-off.
 */
interface SalesService {
    /** Pickup points or lockers of [carrier] near [zip]; the same postcode always gives the same points. */
    suspend fun pickupPoints(carrier: String, zip: String): List<PickupPoint>

    /** The user's sold listings, newest first. */
    suspend fun listSales(): List<Order>

    /** The seller dropped the parcel off: the tracking starts. */
    suspend fun markShipped(orderId: String): Order

    /**
     * Local pickup: the buyer collected the item. [code] is the buyer's collection code (or
     * its QR); a wrong one throws [PickupCodeException].
     */
    suspend fun markHandedOver(orderId: String, code: String): Order

    /** The shipping label: a PNG to show, or a PDF to print. */
    suspend fun label(orderId: String, pdf: Boolean): ByteArray
}

/** Used where no backend is configured. */
object UnavailableSalesService : SalesService {
    private const val MESSAGE = "Shipping is not available right now"

    override suspend fun pickupPoints(carrier: String, zip: String): List<PickupPoint> = throw IOException(MESSAGE)
    override suspend fun listSales(): List<Order> = emptyList()
    override suspend fun markShipped(orderId: String): Order = throw IOException(MESSAGE)
    override suspend fun markHandedOver(orderId: String, code: String): Order = throw IOException(MESSAGE)
    override suspend fun label(orderId: String, pdf: Boolean): ByteArray = throw IOException(MESSAGE)
}

class RemoteSalesService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SalesService {

    override suspend fun pickupPoints(carrier: String, zip: String): List<PickupPoint> {
        val query = "carrier=${carrier.encode()}&zip=${zip.trim().encode()}"
        val points = json(call(request("$POINTS_PATH?$query").get())).optJSONArray("points") ?: JSONArray()
        return (0 until points.length()).mapNotNull { index ->
            points.optJSONObject(index)?.let { point -> RemoteOrdersService.parsePoint(point) }
        }
    }

    override suspend fun listSales(): List<Order> {
        val sales = json(call(request(SALES_PATH).get())).optJSONArray("sales") ?: JSONArray()
        return (0 until sales.length()).mapNotNull { index ->
            sales.optJSONObject(index)?.let { sale -> RemoteOrdersService.parseOrder(sale) }
        }
    }

    override suspend fun markShipped(orderId: String): Order = post("$SALES_PATH/${orderId.encode()}/ship")

    override suspend fun markHandedOver(orderId: String, code: String): Order =
        post("$SALES_PATH/${orderId.encode()}/handed-over", JSONObject().put("code", code.trim()))

    override suspend fun label(orderId: String, pdf: Boolean): ByteArray =
        call(request("$SALES_PATH/${orderId.encode()}/label.${if (pdf) "pdf" else "png"}").get())

    private suspend fun post(path: String, body: JSONObject? = null): Order {
        val content = body?.toString()?.toByteArray() ?: ByteArray(0)
        return RemoteOrdersService.parseOrder(json(call(request(path).post(content.toRequestBody(JSON)))))
    }

    private fun request(path: String) = Request.Builder().url("${backendUrl.trimEnd('/')}$path")

    private suspend fun call(builder: Request.Builder): ByteArray {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        return withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                val body = response.body?.bytes() ?: ByteArray(0)
                when {
                    response.isSuccessful -> body
                    response.code == HTTP_UNAUTHORIZED -> throw IOException("Not authorized: please sign in again")
                    response.code in 400..499 -> throw pickupCodeRefusal(body.decodeToString())
                        ?: IOException(detailOf(body.decodeToString()) ?: "Request refused")
                    else -> throw IOException("Server error ${response.code}")
                }
            }
        }
    }

    companion object {
        internal const val SALES_PATH = "/api/marketplace/sales"
        internal const val POINTS_PATH = "/api/marketplace/shipping/points"
        private const val HTTP_UNAUTHORIZED = 401
        private val JSON = "application/json".toMediaType()

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(30L, TimeUnit.SECONDS)
            .build()

        private fun String.encode(): String = URLEncoder.encode(this, Charsets.UTF_8.name()).replace("+", "%20")

        private fun json(bytes: ByteArray): JSONObject = try {
            JSONObject(bytes.decodeToString())
        } catch (e: JSONException) {
            throw IOException("Invalid server response", e)
        }

        private fun detailOf(body: String): String? = try {
            (JSONObject(body).opt("detail") as? String)?.takeIf { it.isNotBlank() }
        } catch (e: JSONException) {
            null
        }
    }
}
