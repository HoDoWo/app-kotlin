package com.hodowo.ui

import androidx.annotation.StringRes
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
