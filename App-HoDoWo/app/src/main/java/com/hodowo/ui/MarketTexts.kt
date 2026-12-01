package com.hodowo.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hodowo.R
import com.hodowo.viewmodel.ProductForumViewModel
import android.content.res.Resources

/*
 * Feedback and errors the marketplace view models keep in their state (#232).
 * They stay in English there (logs, tests); the screens show them through
 * [marketText]. Texts written by the server (a backend reason, an exception
 * message) are not in these tables and are shown as they are.
 */

/** A text of a view model: its resource and, for "Added to cart: …", the part after the prefix. */
data class MarketTextRes(@StringRes val id: Int, val argument: Any? = null)

private val EXACT: Map<String, Int> = mapOf(
    "This product cannot be bought yet" to R.string.vm_cannot_buy,
    "Added to cart" to R.string.vm_added_to_cart,
    "Could not add to cart, check your connection" to R.string.vm_cart_failed_connection,
    "Could not load products" to R.string.vm_products_failed,
    "Couldn't refresh the results, check your connection" to R.string.vm_refresh_failed,
    "Couldn't load products. Please try again." to R.string.vm_products_failed_retry,
    "Could not load this product" to R.string.product_error,
    "Could not load the sponsored products" to R.string.vm_sponsored_failed,
    "Could not load the reviews" to R.string.vm_reviews_failed,
    "Choose from 1 to 5 stars" to R.string.vm_review_stars,
    "Thanks for your review" to R.string.vm_review_thanks,
    "Review deleted" to R.string.vm_review_deleted,
    "Could not save the review" to R.string.vm_review_save_failed,
    "Could not load the questions, check your connection" to R.string.vm_forum_questions_failed,
    "Question posted" to R.string.vm_forum_question_posted,
    "Could not post the question, check your connection" to R.string.vm_forum_post_failed,
    "Could not load the replies, check your connection" to R.string.vm_forum_replies_failed,
    "Could not send the reply, check your connection" to R.string.vm_forum_reply_failed,
    "Could not save your vote, check your connection" to R.string.vm_forum_vote_failed,
    "Thanks, a moderator will look at it" to R.string.vm_forum_reported,
    "Could not send the report, check your connection" to R.string.vm_forum_report_failed,
    "Not authorized: please sign in again" to R.string.vm_forum_sign_in,
    "Could not load your cart" to R.string.vm_cart_load_failed,
    "Could not update the totals, check your connection" to R.string.vm_cart_totals_failed,
    "Could not update your cart, check your connection" to R.string.vm_cart_update_failed,
    "Payments are not set up in this app (stripe.publishable.key is missing)" to R.string.vm_payments_not_set,
    "Could not start the payment, check your connection" to R.string.vm_payment_start_failed,
    "Payment cancelled: your cart is still here" to R.string.vm_payment_cancelled,
    "Payment failed" to R.string.vm_payment_failed,
    "Could not load your orders" to R.string.vm_orders_failed,
    "Could not load your messages" to R.string.vm_messages_load_failed,
    "Write an amount, for example 85 or 85,50" to R.string.vm_offer_amount,
    "Could not add it to the cart" to R.string.vm_offer_cart_failed,
    "Could not open the conversation" to R.string.vm_conversation_failed,
    "Could not send, try again" to R.string.vm_send_failed,
    "Could not load your listings" to R.string.vm_listings_load_failed,
    "Listing updated" to R.string.vm_listing_updated,
    "Could not update the listing" to R.string.vm_listing_update_failed,
    "Marked as sold" to R.string.vm_listing_sold,
    "Could not mark the listing as sold" to R.string.vm_listing_sold_failed,
    "Listing deleted" to R.string.vm_listing_deleted,
    "Could not delete the listing" to R.string.vm_listing_delete_failed,
    "Add the required details, 1–8 photos, a valid price, and a handover method." to R.string.vm_sell_required,
    "Listing published" to R.string.vm_sell_published,
    "Could not publish listing" to R.string.vm_sell_publish_failed,
    "Editing is not available right now" to R.string.vm_sell_edit_unavailable,
    "Listing back on sale" to R.string.vm_sell_relisted,
    "Could not put the listing back on sale" to R.string.vm_sell_relist_failed,
    "Could not estimate a price right now" to R.string.vm_sell_estimate_failed,
    "Could not read the label" to R.string.vm_sell_label_failed
)

/** Texts with a number from the forum limits: same wording as ProductForumViewModel. */
private val WITH_NUMBER: Map<String, MarketTextRes> = with(ProductForumViewModel) {
    mapOf(
        "Write a question of at least $TITLE_MIN characters" to MarketTextRes(R.string.vm_forum_question_short, TITLE_MIN),
        "The question can be at most $TITLE_MAX characters" to MarketTextRes(R.string.vm_forum_question_long, TITLE_MAX),
        "The details can be at most $DETAILS_MAX characters" to MarketTextRes(R.string.vm_forum_details_long, DETAILS_MAX),
        "Write a reply of at least $REPLY_MIN characters" to MarketTextRes(R.string.vm_forum_reply_short, REPLY_MIN),
        "The reply can be at most $REPLY_MAX characters" to MarketTextRes(R.string.vm_forum_reply_long, REPLY_MAX)
    )
}

/** Texts that end with a name or a reason: "Added to cart: Bosch pump". */
private val PREFIXES: List<Pair<String, Int>> = listOf(
    "Added to cart: " to R.string.vm_added_to_cart_named,
    "Could not add to cart: " to R.string.vm_cart_failed_reason,
    "Payment failed: " to R.string.vm_payment_failed_reason
)

/** The resource of a view-model text, or null when it came from the server. */
fun marketTextRes(text: String): MarketTextRes? {
    EXACT[text]?.let { return MarketTextRes(it) }
    WITH_NUMBER[text]?.let { return it }
    return PREFIXES.firstOrNull { (prefix, _) -> text.startsWith(prefix) }
        ?.let { (prefix, id) -> MarketTextRes(id, text.removePrefix(prefix)) }
}

/** [marketText] outside composition, e.g. for a Toast: pass `LocalResources.current`. */
fun Resources.getMarketText(text: String): String {
    val res = marketTextRes(text) ?: return text
    return if (res.argument == null) getString(res.id) else getString(res.id, res.argument)
}

/** [text] in the app language when it is one of the marketplace's own texts. */
@Composable
fun marketText(text: String): String {
    val res = marketTextRes(text) ?: return text
    return if (res.argument == null) stringResource(res.id) else stringResource(res.id, res.argument)
}
