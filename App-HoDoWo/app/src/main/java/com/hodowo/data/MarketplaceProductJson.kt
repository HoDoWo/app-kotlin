package com.hodowo.data

import com.hodowo.viewmodel.PartCompatibility
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON form of a [MarketplaceProduct], the same shape `/api/marketplace/search`
 * returns and the chat adds as `recommended_products`.
 *
 * It is shared by the marketplace search, the AI chat answers and the chats
 * kept on the phone, so a recommended product can be saved with its chat and
 * still open its Product Detail page offline.
 */
internal fun parseMarketplaceProduct(item: JSONObject): MarketplaceProduct {
    val rawPrice = if (item.has("price") && !item.isNull("price")) {
        item.optDouble("price", 0.0)
    } else if (item.has("price_cents")) {
        item.optLong("price_cents", 0) / 100.0
    } else 0.0

    val origPrice = if (item.has("original_price") && !item.isNull("original_price")) {
        item.optDouble("original_price")
    } else null

    val conditionVal = item.optString("condition", "used-good")
    // A partner product has no listing_kind: it is a part only when the backend says so.
    val kind = item.textOrNull("listing_kind") ?: item.textOrNull("item_type")
    val isPartVal = if (kind != null) kind == "part" else item.optString("type") == "part"
    val isRefurbishedVal = conditionVal.contains("refurbished", ignoreCase = true)

    val imageUrl = item.optJSONArray("image_urls")?.optString(0)?.takeIf { it.isNotBlank() }
        ?: item.textOrNull("image_url")

    return MarketplaceProduct(
        id = item.optString("id"),
        title = item.optString("title").ifBlank { item.optString("name", "Marketplace item") },
        description = item.textOrNull("description").orEmpty(),
        type = item.optString("type", if (isPartVal) "part" else "appliance"),
        condition = conditionVal,
        price = rawPrice,
        originalPrice = origPrice,
        discountPercent = if (item.has("discount_percent") && !item.isNull("discount_percent")) item.optInt("discount_percent") else null,
        sellerName = item.textOrNull("seller_name") ?: "Community seller",
        partnerName = item.textOrNull("partner_name"),
        sponsored = item.optBoolean("sponsored", false),
        campaignId = item.textOrNull("campaign") ?: item.textOrNull("campaign_id"),
        imageUrl = imageUrl,
        category = item.textOrNull("category"),
        brand = item.textOrNull("brand"),
        model = item.textOrNull("model"),
        partNumber = item.textOrNull("part_number"),
        rating = item.optDouble("rating", 0.0).takeUnless { it.isNaN() } ?: 0.0,
        reviewCount = item.optInt("review_count", 0),
        distanceKm = if (item.has("distance_km") && !item.isNull("distance_km")) item.optDouble("distance_km") else null,
        warrantyInfo = item.textOrNull("warranty_info"),
        isPart = isPartVal,
        isRefurbished = isRefurbishedVal,
        compatibility = parseProductCompatibility(item)
    )
}

/** Reads a `recommended_products` / `items` array; malformed or id-less entries are skipped. */
internal fun parseMarketplaceProducts(array: JSONArray?): List<MarketplaceProduct> {
    if (array == null) return emptyList()
    val products = ArrayList<MarketplaceProduct>(array.length())
    for (index in 0 until array.length()) {
        val item = array.optJSONObject(index) ?: continue
        val product = parseMarketplaceProduct(item)
        if (product.id.isNotBlank()) products.add(product)
    }
    return products
}

/** The JSON object of a [MarketplaceProduct], read back by [parseMarketplaceProduct]. */
internal fun marketplaceProductToJson(product: MarketplaceProduct): JSONObject = JSONObject()
    .put("id", product.id)
    .put("title", product.title)
    .put("description", product.description)
    .put("type", product.type)
    .put("condition", product.condition)
    .put("price", product.price)
    .put("original_price", product.originalPrice ?: JSONObject.NULL)
    .put("discount_percent", product.discountPercent ?: JSONObject.NULL)
    .put("seller_name", product.sellerName)
    .put("partner_name", product.partnerName ?: JSONObject.NULL)
    .put("sponsored", product.sponsored)
    .put("campaign", product.campaignId ?: JSONObject.NULL)
    .put("image_url", product.imageUrl ?: JSONObject.NULL)
    .put("category", product.category ?: JSONObject.NULL)
    .put("brand", product.brand ?: JSONObject.NULL)
    .put("model", product.model ?: JSONObject.NULL)
    .put("part_number", product.partNumber ?: JSONObject.NULL)
    .put("rating", product.rating)
    .put("review_count", product.reviewCount)
    .put("distance_km", product.distanceKm ?: JSONObject.NULL)
    .put("warranty_info", product.warrantyInfo ?: JSONObject.NULL)
    .put("listing_kind", if (product.isPart) "part" else "appliance")
    .put(
        "compatible",
        when (product.compatibility) {
            PartCompatibility.FITS -> true
            PartCompatibility.DOES_NOT_FIT -> false
            PartCompatibility.UNKNOWN -> JSONObject.NULL
        }
    )

/** The `recommended_products` array of a chat message, in the backend format. */
internal fun marketplaceProductsToJson(products: List<MarketplaceProduct>): JSONArray {
    val array = JSONArray()
    products.forEach { product -> array.put(marketplaceProductToJson(product)) }
    return array
}

/** `compatible: true | false | null`; anything else (or nothing) is unknown, never "fits". */
private fun parseProductCompatibility(item: JSONObject): PartCompatibility {
    if (item.isNull("compatible")) return PartCompatibility.UNKNOWN
    return when (item.opt("compatible")) {
        true -> PartCompatibility.FITS
        false -> PartCompatibility.DOES_NOT_FIT
        else -> PartCompatibility.UNKNOWN
    }
}
