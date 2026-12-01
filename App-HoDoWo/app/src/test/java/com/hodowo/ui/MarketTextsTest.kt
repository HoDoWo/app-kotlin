package com.hodowo.ui

import com.hodowo.R
import com.hodowo.data.ForumReportReason
import com.hodowo.data.model.SearchKind
import com.hodowo.viewmodel.ProductForumViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import com.hodowo.data.OrderStatus
import com.hodowo.viewmodel.OrderFilter

/** The marketplace's own texts are shown translated; server texts as they are (#232). */
class MarketTextsTest {

    @Test
    fun exactTexts() {
        assertEquals(MarketTextRes(R.string.vm_cannot_buy), marketTextRes("This product cannot be bought yet"))
        assertEquals(MarketTextRes(R.string.vm_forum_reported), marketTextRes("Thanks, a moderator will look at it"))
    }

    @Test
    fun textsWithANameKeepTheName() {
        assertEquals(MarketTextRes(R.string.vm_added_to_cart_named, "Bosch pump"), marketTextRes("Added to cart: Bosch pump"))
        assertEquals(MarketTextRes(R.string.vm_cart_failed_reason, "already sold"), marketTextRes("Could not add to cart: already sold"))
    }

    @Test
    fun forumLimitsMatchTheViewModel() {
        val tooShort = ProductForumViewModel.questionError("short", "")
        assertEquals(MarketTextRes(R.string.vm_forum_question_short, ProductForumViewModel.TITLE_MIN), marketTextRes(tooShort!!))
        val replyTooShort = ProductForumViewModel.replyError("a")
        assertEquals(MarketTextRes(R.string.vm_forum_reply_short, ProductForumViewModel.REPLY_MIN), marketTextRes(replyTooShort!!))
    }

    @Test
    fun cartPaymentAndListingTexts() {
        assertEquals(MarketTextRes(R.string.vm_payment_failed_reason, "card declined"), marketTextRes("Payment failed: card declined"))
        assertEquals(MarketTextRes(R.string.vm_payment_failed), marketTextRes("Payment failed"))
        assertEquals(MarketTextRes(R.string.vm_listing_deleted), marketTextRes("Listing deleted"))
        assertEquals(MarketTextRes(R.string.vm_offer_amount), marketTextRes("Write an amount, for example 85 or 85,50"))
    }

    @Test
    fun serverTextsAreKept() {
        assertNull(marketTextRes("Listing not found (404)"))
    }

    @Test
    fun everyValueHasAName() {
        SearchKind.entries.forEach { assertNotNull(it.labelRes()) }
        OrderStatus.entries.forEach { assertNotNull(it.labelRes()) }
        OrderFilter.entries.forEach { assertNotNull(it.labelRes()) }
        ForumReportReason.entries.forEach { assertNotNull(it.labelRes()) }
        listOf("like-new", "used-good", "refurbished", "parts-only").forEach { assertNotNull(usedConditionRes(it)) }
        assertNull(usedConditionRes("broken"))
        assertEquals(R.string.forum_badge_seller, forumBadgeRes("seller"))
        assertNull(forumBadgeRes("admin"))
    }
}
