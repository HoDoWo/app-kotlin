package com.hodowo.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hodowo.R
import com.hodowo.data.ForumReportReason
import com.hodowo.data.model.SearchKind
import com.hodowo.data.OrderStatus
import com.hodowo.viewmodel.OrderFilter

/*
 * Names of marketplace values in the app language (#232). The values themselves
 * (SearchKind, the condition keys, ForumReportReason) keep their English label for
 * the API and the logs.
 */

@StringRes
fun SearchKind.labelRes(): Int = when (this) {
    SearchKind.ALL -> R.string.kind_all
    SearchKind.NEW -> R.string.kind_new
    SearchKind.SECOND_HAND -> R.string.kind_second_hand
    SearchKind.PARTS -> R.string.kind_parts
}

/** Name of a second-hand condition key ("like-new"...), or null for a key the app does not know. */
@StringRes
fun usedConditionRes(key: String): Int? = when (key) {
    "unopened" -> R.string.condition_unopened
    "like-new" -> R.string.condition_like_new
    "used-good" -> R.string.condition_used_good
    "refurbished" -> R.string.condition_refurbished
    "parts-only" -> R.string.condition_parts_only
    else -> null
}

/** Name of a forum badge decided by the backend ("seller"...), or null for none or an unknown one. */
@StringRes
fun forumBadgeRes(badge: String?): Int? = when (badge) {
    "seller" -> R.string.forum_badge_seller
    "verified_buyer" -> R.string.forum_badge_verified_buyer
    else -> null
}

@StringRes
fun OrderStatus.labelRes(): Int = when (this) {
    OrderStatus.PENDING -> R.string.orders_status_pending
    OrderStatus.PAID -> R.string.orders_status_paid
    OrderStatus.FAILED -> R.string.orders_status_failed
    OrderStatus.CANCELLED -> R.string.orders_status_cancelled
    OrderStatus.UNKNOWN -> R.string.orders_status_unknown
}

@StringRes
fun OrderFilter.labelRes(): Int = when (this) {
    OrderFilter.ALL -> R.string.orders_filter_all
    OrderFilter.IN_PROGRESS -> R.string.orders_filter_in_progress
    OrderFilter.PAID -> R.string.orders_filter_paid
    OrderFilter.PICKUP -> R.string.orders_filter_pickup
    OrderFilter.CANCELLED -> R.string.orders_filter_cancelled
}

@StringRes
fun ForumReportReason.labelRes(): Int = when (this) {
    ForumReportReason.SPAM -> R.string.forum_reason_spam
    ForumReportReason.OFFENSIVE -> R.string.forum_reason_offensive
    ForumReportReason.UNSAFE -> R.string.forum_reason_unsafe
    ForumReportReason.OFF_TOPIC -> R.string.forum_reason_off_topic
    ForumReportReason.OTHER -> R.string.forum_reason_other
}

/** Conditions accepted by the marketplace API, with their English label (stored listings may use it). */
internal val LISTING_CONDITIONS = listOf(
    "Unopened" to "unopened",
    "Like new" to "like-new",
    "Used, good" to "used-good",
    "For parts" to "parts-only",
    "Refurbished" to "refurbished"
)

/** A stored condition ("like-new" or "Like new") in the app language; unknown values are shown as they are. */
@Composable
internal fun conditionLabel(value: String): String {
    val text = value.trim()
    val key = LISTING_CONDITIONS.firstOrNull { it.second.equals(text, ignoreCase = true) || it.first.equals(text, ignoreCase = true) }
        ?.second
    return key?.let(::usedConditionRes)?.let { stringResource(it) } ?: value
}

/** Maps a stored condition key or a label ("Like new") to the API's key. */
internal fun conditionKeyOf(value: String): String {
    val text = value.trim()
    return LISTING_CONDITIONS.firstOrNull {
        it.second.equals(text, ignoreCase = true) || it.first.equals(text, ignoreCase = true)
    }?.second ?: "used-good"
}

/** How a second-hand item changes hands ("pickup", "shipping"), in the app language. */
@Composable
internal fun handoverText(methods: List<String>): String = stringResource(
    when {
        "pickup" in methods && "shipping" in methods -> R.string.product_handover_both
        "pickup" in methods -> R.string.product_handover_pickup
        "shipping" in methods -> R.string.product_handover_shipping
        else -> R.string.product_handover_ask
    }
)
