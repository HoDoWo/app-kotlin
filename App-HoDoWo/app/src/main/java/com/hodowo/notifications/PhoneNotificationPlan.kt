package com.hodowo.notifications

import com.hodowo.data.AppNotification

/** The phone's notification channels: the user can turn each one off in the system settings. */
enum class PhoneChannel(val id: String) {
    /** Tip of the day and when to run the appliances. */
    ENERGY("hodowo_energy"),

    /** Sales, money available and parcels to collect. */
    ORDERS("hodowo_orders"),

    /** Messages and offers. */
    MESSAGES("hodowo_messages"),

    /** Sponsored products and price changes in the cart. */
    OFFERS("hodowo_offers")
}

/** One notification to put in the phone's bar. */
data class PhoneNotice(
    /** The Android notification id: the same id replaces the notification already shown. */
    val notificationId: Int,
    val channel: PhoneChannel,
    val title: String,
    val body: String,
    /** False when only the text of a notice already shown changes (the energy advice each hour). */
    val alert: Boolean,
    /** The backend id, saved as shown. */
    val key: String
)

/**
 * Which notifications go to the phone's bar and how (pure, so it is unit tested).
 *
 * - The tip and the energy advice always have the same Android id: each hour the phone
 *   updates them in place; they ring only when they are new (a new day).
 * - Sales, parcels, money, messages and offers get their own notification, once.
 * - One sponsored product at a time, replaced when it changes.
 * - Nothing that was already shown rings again; already-read bell items are skipped.
 */
object PhoneNotificationPlan {

    const val TIP_ID = 1001
    const val ENERGY_ID = 1002
    const val SPONSORED_ID = 1003
    private const val OTHERS_BASE = 2000
    private const val OTHERS_RANGE = 1_000_000

    fun channelOf(kind: String): PhoneChannel = when (kind) {
        "tip", "energy" -> PhoneChannel.ENERGY
        "sale", "money_available", "parcel_ready" -> PhoneChannel.ORDERS
        "message", "offer", "offer_accepted", "offer_declined" -> PhoneChannel.MESSAGES
        else -> PhoneChannel.OFFERS
    }

    fun notificationIdOf(notification: AppNotification): Int = when (notification.kind) {
        "tip" -> TIP_ID
        "energy" -> ENERGY_ID
        "sponsored" -> SPONSORED_ID
        // Stable for the same backend id, and never one of the fixed ids above.
        else -> OTHERS_BASE + Math.floorMod(notification.id.hashCode(), OTHERS_RANGE)
    }

    /** What to post now, given the backend ids already shown ([shown]). */
    fun plan(notifications: List<AppNotification>, shown: Set<String>): List<PhoneNotice> =
        notifications.mapNotNull { notification ->
            val isNew = notification.id !in shown
            val updatesInPlace = notification.kind == "energy"
            // The energy advice is posted every hour (its text follows the hour); the rest
            // only once, and an already-read message or sale is not brought back.
            val worthPosting = isNew || updatesInPlace
            val skipRead = !notification.unread && notification.kind !in INFORMATIONAL
            if (!worthPosting || skipRead || notification.title.isBlank()) return@mapNotNull null
            PhoneNotice(
                notificationId = notificationIdOf(notification),
                channel = channelOf(notification.kind),
                title = notification.title,
                body = notification.body,
                alert = isNew,
                key = notification.id
            )
        }

    /** The ids to remember: the ones shown now plus the last ones, so the list does not grow forever. */
    fun remember(shown: Set<String>, posted: List<PhoneNotice>, current: List<AppNotification>): Set<String> {
        val stillThere = current.map { it.id }.toSet()
        return (shown.filter { it in stillThere } + posted.map { it.key }).toSet()
    }

    /** Kinds that are never "unread" but are still worth a phone notification. */
    private val INFORMATIONAL = setOf("tip", "energy", "sponsored")
}
