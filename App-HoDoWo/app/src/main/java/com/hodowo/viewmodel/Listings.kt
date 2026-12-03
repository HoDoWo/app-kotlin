package com.hodowo.viewmodel

/** Whether a seller's listing is still for sale or already sold (issue #146). */
enum class ListingStatus { ACTIVE, SOLD }

/** One of the signed-in user's second-hand listings, as shown in "My Listings". */
data class Listing(
    val id: String,
    val title: String,
    val description: String,
    val condition: String,
    /** Price in euros, the marketplace currency; screens format it for the app language (#236). */
    val price: Double,
    val status: ListingStatus,
    val inquiryCount: Int,
    val postedAgo: String,
    val imageUrl: String? = null,
    /** When it was posted, shown as "2 days ago" in the app language (#236). */
    val createdAt: Long? = null,
    /** The rest of what the sell form asked, so editing shows the same 4 steps already filled in. */
    val details: ListingEdit? = null
)

/**
 * Everything the 4-step sell form sets, sent when a listing is edited.
 * [imageUrls] are the photos already uploaded (https), cover first.
 */
data class ListingEdit(
    val title: String,
    val description: String,
    val category: String,
    val brand: String,
    val model: String,
    val listingKind: String,
    /** "unopened", "like-new", "used-good", "parts-only" or "refurbished". */
    val condition: String,
    val price: Double,
    val imageUrls: List<String>,
    val handoverMethods: List<String>,
    val pickupZip: String,
    val shippingPriceCents: Int?,
    /** "small", "medium" or "large" when the item is shipped (Vinted-like test shipping). */
    val parcelSize: String? = null
)

/**
 * What the seller typed as a price, in euros: "85", "85,50", "85.5", "€ 1.234,50" or
 * "1,234.50" (#236). The last "," or "." is the decimal separator. Null when it is not an amount.
 */
fun parsePriceInput(input: String): Double? {
    val raw = input.filter { it.isDigit() || it == ',' || it == '.' }
    if (raw.none { it.isDigit() }) return null
    val decimal = raw.lastIndexOfAny(charArrayOf(',', '.'))
    val hasDecimals = decimal >= 0 && raw.length - decimal - 1 in 1..2
    val number = if (hasDecimals) {
        raw.substring(0, decimal).filter { it.isDigit() } + "." + raw.substring(decimal + 1)
    } else {
        raw.filter { it.isDigit() }
    }
    return number.toBigDecimalOrNull()?.setScale(2, java.math.RoundingMode.HALF_UP)?.toDouble()
}
