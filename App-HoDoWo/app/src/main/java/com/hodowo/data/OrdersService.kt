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

/** Where an order is: the Stripe webhook turns "pending" into "paid", "failed" or "cancelled". */
enum class OrderStatus(val label: String) {
    PENDING("Payment processing"),
    PAID("Paid"),
    FAILED("Payment failed"),
    CANCELLED("Cancelled"),
    UNKNOWN("Unknown");

    companion object {
        fun of(value: String?): OrderStatus = when (value?.lowercase()) {
            "pending" -> PENDING
            "paid" -> PAID
            "failed" -> FAILED
            "cancelled", "canceled" -> CANCELLED
            else -> UNKNOWN
        }
    }
}

/** One step of a test shipment: "label_created", "dropped_off", "in_transit", … at [at] (ms). */
data class TrackingEvent(val code: String, val at: Long)

/**
 * The parcel of an order sent with a test carrier (Vinted-like shipping): carrier, tracking
 * number and the steps reached so far. [status] is the last step; null before the payment.
 */
data class Shipment(
    val carrier: String,
    val carrierName: String,
    /** "home", "pickup_point" or "locker". */
    val service: String,
    /** "small", "medium" or "large". */
    val parcelSize: String,
    val trackingNumber: String,
    val status: String?,
    val events: List<TrackingEvent>,
    val point: PickupPoint?,
    val recipientName: String,
    /** The seller has not dropped the parcel off yet. */
    val canShip: Boolean
) {
    val isDelivered: Boolean get() = status == TRACKING_DELIVERED
}

const val TRACKING_LABEL_CREATED = "label_created"
const val TRACKING_DROPPED_OFF = "dropped_off"
const val TRACKING_IN_TRANSIT = "in_transit"
const val TRACKING_OUT_FOR_DELIVERY = "out_for_delivery"
const val TRACKING_READY_FOR_PICKUP = "ready_for_pickup"
const val TRACKING_DELIVERED = "delivered"

const val PICKUP_KIND_POINT = "point"
const val PICKUP_KIND_LOCAL = "local"
const val PICKUP_WAITING = "waiting"
const val PICKUP_READY = "ready"
const val PICKUP_COLLECTED = "collected"

/**
 * The collection code of an order (Backend docs/shipping.md): only the buyer gets it.
 * At a pickup point or locker ([PICKUP_KIND_POINT]) it shows when the parcel is there; for a
 * local pickup ([PICKUP_KIND_LOCAL]) the seller types it to complete the sale.
 * [code] and [qr] are set only while [state] is [PICKUP_READY].
 */
data class PickupCode(val kind: String, val state: String, val code: String?, val qr: String?) {
    val isReady: Boolean get() = state == PICKUP_READY && code != null
    val isCollected: Boolean get() = state == PICKUP_COLLECTED
    val atPoint: Boolean get() = kind == PICKUP_KIND_POINT
}

/** "482913" -> "482 913", easier to read aloud and to type. */
fun formatPickupCode(code: String): String =
    if (code.length == PICKUP_CODE_DIGITS) {
        "${code.take(PICKUP_CODE_DIGITS / 2)} ${code.drop(PICKUP_CODE_DIGITS / 2)}"
    } else {
        code
    }

const val PICKUP_CODE_DIGITS = 6

/**
 * A collection code was refused: wrong ([attemptsLeft] before the lock) or [locked] for
 * 15 minutes after five wrong codes.
 */
class PickupCodeException(val attemptsLeft: Int, val locked: Boolean) :
    IOException(if (locked) "pickup code locked" else "wrong pickup code")

/** The [PickupCodeException] in an error body, or null when the refusal is about something else. */
internal fun pickupCodeRefusal(body: String): PickupCodeException? {
    val detail = try {
        JSONObject(body).optJSONObject("detail")
    } catch (e: JSONException) {
        null
    } ?: return null
    return when (detail.optString("reason")) {
        "wrong_pickup_code" -> PickupCodeException(detail.optInt("attempts_left", 0), locked = false)
        "pickup_code_locked" -> PickupCodeException(0, locked = true)
        else -> null
    }
}

/** One bought line of an order, as it was when it was paid. */
data class OrderItem(
    val productType: String,
    val productId: String,
    val title: String,
    val imageUrl: String?,
    val quantity: Int,
    val unitPriceCents: Int,
    val priceCents: Int
)

/**
 * One order of `GET /api/marketplace/orders` (Backend#43): one per seller of a checkout.
 * [simulated] is true when the server had no Stripe keys: nothing was charged.
 */
data class Order(
    val orderId: String,
    val checkoutId: String,
    val sellerName: String,
    val items: List<OrderItem>,
    val subtotalCents: Int,
    /** "standard", "express" or "pickup". */
    val shippingMethod: String?,
    val shippingCents: Int,
    /** Estimated delivery window (ISO dates); null for a pickup. */
    val deliveryFrom: String?,
    val deliveryTo: String?,
    val pickupZip: String?,
    /** "card", "google_pay" or "klarna". */
    val paymentMethod: String?,
    val totalCents: Int,
    val currency: String,
    val status: OrderStatus,
    val simulated: Boolean,
    val createdAt: Long,
    val paidAt: Long?,
    /** Test carrier, tracking and label; null for local pickup and official partners. */
    val shipment: Shipment? = null,
    /** A local pickup the seller marked as collected. */
    val handedOverAt: Long? = null,
    /** The buyer's collection code; null for home delivery and in the seller's view. */
    val pickup: PickupCode? = null
) {
    val isPickup: Boolean get() = shippingMethod == "pickup"
    val itemCount: Int get() = items.sumOf { it.quantity }
}

interface OrdersService {
    /** The user's orders, newest first. */
    suspend fun listOrders(): List<Order>

    /** One of the user's orders. */
    suspend fun getOrder(orderId: String): Order

    /**
     * Test pickup point terminal: [code] (typed or the QR) releases a parcel that is ready to
     * collect; returns the order, now delivered. Throws [PickupCodeException] for a wrong code.
     */
    suspend fun collectAtPoint(orderId: String, code: String): Order =
        throw IOException("Collecting is not available right now")
}

/** [OrdersService] backed by `GET /api/marketplace/orders` and `/orders/{id}`. */
class RemoteOrdersService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : OrdersService {

    override suspend fun listOrders(): List<Order> {
        val json = parse(get(ORDERS_PATH))
        val orders = json.optJSONArray("orders") ?: JSONArray()
        return (0 until orders.length()).mapNotNull { orders.optJSONObject(it)?.let(::parseOrder) }
    }

    override suspend fun getOrder(orderId: String): Order =
        parseOrder(parse(get("$ORDERS_PATH/${URLEncoder.encode(orderId, Charsets.UTF_8.name())}")))

    override suspend fun collectAtPoint(orderId: String, code: String): Order {
        val body = JSONObject().put("order_id", orderId).put("code", code.trim())
        send(Request.Builder().url("${backendUrl.trimEnd('/')}$COLLECT_PATH").post(body.toString().toRequestBody(JSON)))
        return getOrder(orderId)
    }

    private suspend fun get(path: String): String =
        send(Request.Builder().url("${backendUrl.trimEnd('/')}$path").get())

    private suspend fun send(builder: Request.Builder): String {
        val token = tokenProvider()
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        return withContext(ioDispatcher) {
            httpClient.newCall(builder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> body
                    response.code == HTTP_UNAUTHORIZED -> throw IOException("Please sign in to see your orders")
                    response.code == HTTP_NOT_FOUND -> throw IOException("Order not found")
                    response.code in HTTP_CLIENT_ERRORS -> throw pickupCodeRefusal(body)
                        ?: IOException("Could not load your orders (${response.code})")
                    else -> throw IOException("Could not load your orders (${response.code})")
                }
            }
        }
    }

    companion object {
        internal const val ORDERS_PATH = "/api/marketplace/orders"
        internal const val COLLECT_PATH = "/api/marketplace/shipping/collect"
        private val HTTP_CLIENT_ERRORS = 400..499
        private val JSON = "application/json".toMediaType()
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_NOT_FOUND = 404

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(30L, TimeUnit.SECONDS)
            .build()

        private fun parse(text: String): JSONObject = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw IOException("Invalid server response", e)
        }

        internal fun parseOrder(json: JSONObject): Order {
            val items = json.optJSONArray("items") ?: JSONArray()
            val delivery = json.optJSONObject("delivery")
            return Order(
                orderId = json.optString("order_id"),
                checkoutId = json.optString("checkout_id"),
                sellerName = json.text("seller_name") ?: "Seller",
                items = (0 until items.length()).mapNotNull { items.optJSONObject(it)?.let(::parseItem) },
                subtotalCents = json.optInt("subtotal_cents", 0),
                shippingMethod = json.text("shipping_method"),
                shippingCents = json.optInt("shipping_cents", 0),
                deliveryFrom = delivery?.text("from"),
                deliveryTo = delivery?.text("to"),
                pickupZip = json.text("pickup_zip"),
                paymentMethod = json.text("payment_method"),
                totalCents = json.optInt("total_cents", 0),
                currency = json.text("currency") ?: "eur",
                status = OrderStatus.of(json.text("status")),
                simulated = json.optBoolean("simulated", false),
                createdAt = json.optLong("created_at", 0L),
                paidAt = if (json.isNull("paid_at")) null else json.optLong("paid_at").takeIf { it > 0 },
                shipment = json.optJSONObject("shipment")?.let(::parseShipment),
                handedOverAt = json.optLong("handed_over_at", 0L).takeIf { it > 0 },
                pickup = json.optJSONObject("pickup")?.let(::parsePickup)
            )
        }

        private fun parsePickup(json: JSONObject): PickupCode? {
            val state = json.text("state") ?: return null
            return PickupCode(
                kind = json.text("kind") ?: PICKUP_KIND_POINT,
                state = state,
                code = json.text("code"),
                qr = json.text("qr")
            )
        }

        private fun parseShipment(json: JSONObject): Shipment? {
            val tracking = json.text("tracking_number") ?: return null
            val events = json.optJSONArray("events") ?: JSONArray()
            return Shipment(
                carrier = json.text("carrier").orEmpty(),
                carrierName = json.text("carrier_name").orEmpty(),
                service = json.text("service") ?: SERVICE_HOME,
                parcelSize = json.text("parcel_size") ?: "medium",
                trackingNumber = tracking,
                status = json.text("status"),
                events = (0 until events.length()).mapNotNull { index ->
                    events.optJSONObject(index)?.let { event ->
                        event.text("code")?.let { TrackingEvent(it, event.optLong("at", 0L)) }
                    }
                },
                point = json.optJSONObject("point")?.let(::parsePoint),
                recipientName = json.optJSONObject("recipient")?.text("name").orEmpty(),
                canShip = json.optBoolean("can_ship", false)
            )
        }

        internal fun parsePoint(json: JSONObject) = PickupPoint(
            id = json.optString("id"),
            carrier = json.optString("carrier"),
            name = json.optString("name"),
            address = json.optString("address"),
            zip = json.optString("zip"),
            distanceMeters = json.optInt("distance_m", 0),
            hours = json.optString("hours")
        )

        private fun parseItem(json: JSONObject): OrderItem {
            val quantity = json.optInt("quantity", 1).coerceAtLeast(1)
            val price = json.optInt("price_cents", 0)
            return OrderItem(
                productType = json.text("product_type") ?: "new",
                productId = json.optString("product_id"),
                title = json.text("title") ?: "Item",
                imageUrl = json.text("image_url"),
                quantity = quantity,
                unitPriceCents = json.optInt("unit_price_cents", price / quantity),
                priceCents = price
            )
        }

        /** The text of [key], or null when missing, blank or JSON null. */
        private fun JSONObject.text(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
    }
}
