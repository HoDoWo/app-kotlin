package com.hodowo.data

import com.hodowo.viewmodel.Listing
import com.hodowo.viewmodel.ListingEdit
import com.hodowo.viewmodel.ListingStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/** Backend for "My Listings" (issue #146): edit, mark as sold and delete. */
interface ListingsService {
    suspend fun myListings(): List<Listing>
    /** Fetch listings posted by a specific seller (#250). */
    suspend fun sellerListings(sellerName: String): List<Listing> = emptyList()
    suspend fun updateListing(id: String, title: String, description: String, condition: String, price: Double): Listing
    suspend fun markAsSold(id: String): Listing
    suspend fun deleteListing(id: String)

    /** Saves every field of the 4-step form; by default only what [updateListing] knows. */
    suspend fun updateListingDetails(id: String, edit: ListingEdit): Listing =
        updateListing(id, edit.title, edit.description, edit.condition, edit.price)

    /** Puts a sold listing back on sale with the edits of the 4-step form. */
    suspend fun relistListing(id: String, edit: ListingEdit): Listing =
        throw IOException("Putting a listing back on sale is not available")
}

/**
 * Used when the app has no backend URL. It fails loudly instead of showing
 * sample listings: the screen then offers a retry instead of pretending the
 * user has posted appliances.
 */
class UnavailableListingsService(
    private val reason: String = "The marketplace backend is not configured."
) : ListingsService {

    override suspend fun myListings(): List<Listing> = throw IOException(reason)

    override suspend fun updateListing(
        id: String,
        title: String,
        description: String,
        condition: String,
        price: Double
    ): Listing = throw IOException(reason)

    override suspend fun markAsSold(id: String): Listing = throw IOException(reason)

    override suspend fun deleteListing(id: String) = throw IOException(reason)
}

/**
 * [ListingsService] backed by the HoDoWo backend, following the marketplace API
 * contract (Sprint 2 plan, `/api/marketplace/listings`).
 */
class RemoteListingsService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String? = { null },
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ListingsService {

    override suspend fun myListings(): List<Listing> {
        val payload = jsonOf(get("$LISTINGS_PATH?mine=true"))
        val array = payload.optJSONArray("results") ?: return emptyList()
        val result = ArrayList<Listing>(array.length())
        for (index in 0 until array.length()) {
            array.optJSONObject(index)?.let { result.add(parseListing(it)) }
        }
        return result
    }

    override suspend fun sellerListings(sellerName: String): List<Listing> {
        val encoded = URLEncoder.encode(sellerName, "UTF-8")
        val payload = try {
            jsonOf(get("$LISTINGS_PATH?seller_name=$encoded"))
        } catch (_: Exception) {
            return emptyList()
        }
        val array = payload.optJSONArray("results") ?: return emptyList()
        val result = ArrayList<Listing>(array.length())
        for (index in 0 until array.length()) {
            array.optJSONObject(index)?.let { result.add(parseListing(it)) }
        }
        return result
    }

    override suspend fun updateListing(
        id: String,
        title: String,
        description: String,
        condition: String,
        price: Double
    ): Listing {
        val body = JSONObject()
            .put("title", title)
            .put("description", description)
            .put("condition", condition)
            .put("price", price)
            .toString()
            .toRequestBody(JSON)

        return parseListing(jsonOf(patch("$LISTINGS_PATH/$id", body)))
    }

    override suspend fun updateListingDetails(id: String, edit: ListingEdit): Listing {
        val body = editJson(edit).toString().toRequestBody(JSON)
        return parseListing(jsonOf(patch("$LISTINGS_PATH/$id", body)))
    }

    override suspend fun relistListing(id: String, edit: ListingEdit): Listing {
        val body = editJson(edit).toString().toRequestBody(JSON)
        return parseListing(jsonOf(post("$LISTINGS_PATH/$id/relist", body)))
    }

    override suspend fun markAsSold(id: String): Listing =
        parseListing(jsonOf(post("$LISTINGS_PATH/$id/sold")))

    override suspend fun deleteListing(id: String) {
        delete("$LISTINGS_PATH/$id")
    }

    private suspend fun get(path: String): String = withContext(ioDispatcher) {
        execute(requestBuilder(path).get().build())
    }

    private suspend fun post(path: String, body: RequestBody = "".toRequestBody(JSON)): String =
        withContext(ioDispatcher) {
            execute(requestBuilder(path).post(body).build())
        }

    private suspend fun patch(path: String, body: RequestBody): String = withContext(ioDispatcher) {
        execute(requestBuilder(path).patch(body).build())
    }

    private suspend fun delete(path: String): String = withContext(ioDispatcher) {
        execute(requestBuilder(path).delete().build())
    }

    private suspend fun requestBuilder(path: String): Request.Builder {
        val token = tokenProvider()
        val builder = Request.Builder().url("${backendUrl.trimEnd('/')}$path")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        return builder
    }

    private fun execute(request: Request): String =
        httpClient.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()

            if (response.code == HTTP_UNAUTHORIZED) {
                throw IOException("Not authorized: please sign in again")
            }
            if (!response.isSuccessful) {
                throw IOException("Server error ${response.code}")
            }

            text
        }

    private fun jsonOf(text: String): JSONObject = try {
        JSONObject(text)
    } catch (e: org.json.JSONException) {
        throw IOException("Invalid server response", e)
    }

    companion object {
        private const val HTTP_UNAUTHORIZED = 401
        private const val CONNECT_TIMEOUT_SECONDS = 15L
        private const val READ_TIMEOUT_SECONDS = 30L

        internal const val LISTINGS_PATH = "/api/marketplace/listings"

        private val JSON = "application/json".toMediaType()

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        /** The body of an edit (PATCH) or a relist (POST): the same fields the sell form publishes. */
        internal fun editJson(edit: ListingEdit): JSONObject = JSONObject()
            .put("title", edit.title.trim())
            .put("description", edit.description.trim())
            .put("category", edit.category)
            .put("brand", edit.brand.trim())
            .put("model", edit.model.trim())
            .put("part_number", edit.model.trim())
            .put("listing_kind", edit.listingKind)
            .put("condition", edit.condition)
            .put("price", edit.price)
            .put("image_urls", JSONArray(edit.imageUrls))
            .put("handover_methods", JSONArray(edit.handoverMethods))
            .put("pickup_zip", edit.pickupZip.trim())
            .put("shipping_price_cents", edit.shippingPriceCents ?: JSONObject.NULL)
            .put("parcel_size", edit.parcelSize ?: JSONObject.NULL)

        private fun JSONObject.stringList(key: String): List<String> {
            val array = optJSONArray(key) ?: return emptyList()
            return (0 until array.length()).mapNotNull { array.optString(it).takeIf { url -> url.isNotBlank() } }
        }

        private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key)

        internal fun parseDetails(json: JSONObject): ListingEdit = ListingEdit(
            title = json.optString("title"),
            description = json.optString("description"),
            category = json.text("category"),
            brand = json.text("brand"),
            model = json.text("model").ifBlank { json.text("part_number") },
            listingKind = json.text("listing_kind").ifBlank { "appliance" },
            condition = json.text("condition"),
            price = json.optDouble("price", 0.0),
            imageUrls = json.stringList("image_urls"),
            handoverMethods = json.stringList("handover_methods"),
            pickupZip = json.text("pickup_zip"),
            shippingPriceCents = if (json.isNull("shipping_price_cents") || !json.has("shipping_price_cents")) {
                null
            } else {
                json.optInt("shipping_price_cents")
            },
            parcelSize = json.text("parcel_size").ifBlank { null }
        )

        internal fun parseListing(json: JSONObject): Listing {
            val images = json.optJSONArray("image_urls")
            val firstImage = images?.optString(0)?.takeIf { it.isNotBlank() }
                ?: json.optString("image_url").takeIf { it.isNotBlank() }
            // The backend stores keys such as "used-good" but also sends the
            // human label; fall back to the key for older responses.
            val conditionLabel = json.optString("condition_label").takeIf { it.isNotBlank() }

            return Listing(
                id = json.optString("id"),
                title = json.optString("title"),
                description = json.optString("description"),
                condition = conditionLabel ?: json.optString("condition"),
                price = json.optDouble("price", 0.0).takeUnless { it.isNaN() } ?: 0.0,
                status = if (json.optString("status") == "sold") ListingStatus.SOLD else ListingStatus.ACTIVE,
                inquiryCount = json.optInt("inquiry_count", 0),
                postedAgo = json.optString("posted_ago"),
                imageUrl = firstImage,
                createdAt = json.optLong("created_at").takeIf { it > 0 },
                details = parseDetails(json)
            )
        }
    }
}
