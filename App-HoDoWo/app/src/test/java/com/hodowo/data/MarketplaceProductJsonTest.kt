package com.hodowo.data

import com.hodowo.viewmodel.PartCompatibility
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JSON of the marketplace products the chat recommends and the history keeps. */
class MarketplaceProductJsonTest {

    private val recommended = JSONObject(
        """{
            "id": "p-bosch-small",
            "title": "Bosch Serie 2 slim dishwasher 45 cm",
            "description": "Compact dishwasher for small kitchens",
            "type": "new",
            "condition": "new",
            "price": 549.0,
            "original_price": 599.0,
            "discount_percent": 8,
            "seller_name": "NordHome",
            "partner_name": "NordHome",
            "sponsored": true,
            "campaign": "spring",
            "image_urls": ["https://x.test/small.jpg"],
            "category": "dishwasher",
            "brand": "Bosch",
            "model": "SMS2HTW01E",
            "listing_kind": "appliance",
            "rating": 4.6,
            "review_count": 12,
            "warranty_info": "2 years",
            "compatible": null
        }"""
    )

    @Test
    fun aRecommendedProductIsReadLikeASearchResult() {
        val product = parseMarketplaceProduct(recommended)

        assertEquals("p-bosch-small", product.id)
        assertEquals("Bosch Serie 2 slim dishwasher 45 cm", product.title)
        assertEquals(549.0, product.price, 0.001)
        assertEquals(599.0, product.originalPrice!!, 0.001)
        assertEquals(8, product.discountPercent)
        assertEquals("NordHome", product.partnerName)
        assertEquals("https://x.test/small.jpg", product.imageUrl)
        assertEquals("dishwasher", product.category)
        assertEquals("Bosch", product.brand)
        assertEquals(false, product.isPart)
        assertEquals(PartCompatibility.UNKNOWN, product.compatibility)
    }

    @Test
    fun recommendationsAreReadFromTheChatAnswerSkippingBrokenEntries() {
        val array = JSONArray()
            .put(recommended)
            .put(JSONObject("""{"title": "No id"}"""))
            .put("not an object")

        val products = parseMarketplaceProducts(array)

        assertEquals(listOf("p-bosch-small"), products.map { it.id })
    }

    @Test
    fun aProductIsSavedAndReadBackUnchanged() {
        val product = parseMarketplaceProduct(recommended)

        val restored = parseMarketplaceProducts(JSONArray().put(marketplaceProductToJson(product)))

        assertEquals(listOf(product), restored)
    }

    @Test
    fun aCompatibilityOfAPartIsKept() {
        val part = parseMarketplaceProduct(
            JSONObject("""{"id":"part-1","title":"Drain pump","listing_kind":"part","compatible":true}""")
        )
        val restored = parseMarketplaceProducts(marketplaceProductsToJson(listOf(part))).single()

        assertTrue(part.isPart)
        assertEquals(PartCompatibility.FITS, part.compatibility)
        assertEquals(part, restored)
    }
}
