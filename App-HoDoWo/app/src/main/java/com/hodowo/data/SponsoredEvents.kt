package com.hodowo.data

import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * One impression or click on a sponsored product (Backend#97, #275).
 * No personal data is stored: only the product, the partner, the placement and when it happened.
 */
data class SponsoredEvent(
    val type: Type,
    val productId: String,
    val partnerName: String?,
    val campaignId: String?,
    val surface: Surface,
    val timestamp: Long
) {
    enum class Type(val wireName: String) { IMPRESSION("impression"), CLICK("click") }

    /** Where the product was shown. */
    enum class Surface(val wireName: String) {
        MARKET_HOME("market_home"),
        SEARCH("search"),
        SPONSORED_PARTNERS("sponsored_partners"),
        NOTIFICATIONS("notifications")
    }

    fun toJson(): JSONObject = JSONObject()
        .put("type", type.wireName)
        .put("product_id", productId)
        .put("partner", partnerName ?: JSONObject.NULL)
        .put("campaign", campaignId ?: JSONObject.NULL)
        .put("surface", surface.wireName)
        .put("timestamp", timestamp)

    companion object {
        internal fun fromJson(json: JSONObject): SponsoredEvent? {
            val type = Type.entries.firstOrNull { it.wireName == json.optString("type") } ?: return null
            val surface = Surface.entries.firstOrNull { it.wireName == json.optString("surface") } ?: return null
            val productId = json.optString("product_id").takeIf { it.isNotBlank() } ?: return null
            return SponsoredEvent(
                type = type,
                productId = productId,
                partnerName = json.optString("partner").takeIf { it.isNotBlank() && !json.isNull("partner") },
                campaignId = json.optString("campaign").takeIf { it.isNotBlank() && !json.isNull("campaign") },
                surface = surface,
                timestamp = json.optLong("timestamp", 0L)
            )
        }
    }
}

/** Records sponsored interactions from the screens. */
interface SponsoredEventRecorder {
    fun recordImpression(
        productId: String,
        partnerName: String?,
        campaignId: String? = null,
        surface: SponsoredEvent.Surface
    )

    fun recordClick(
        productId: String,
        partnerName: String?,
        campaignId: String? = null,
        surface: SponsoredEvent.Surface
    )
}

/** Used by previews and screens rendered on their own, where nothing must be reported. */
object NoSponsoredEventRecorder : SponsoredEventRecorder {
    override fun recordImpression(
        productId: String,
        partnerName: String?,
        campaignId: String?,
        surface: SponsoredEvent.Surface
    ) = Unit

    override fun recordClick(
        productId: String,
        partnerName: String?,
        campaignId: String?,
        surface: SponsoredEvent.Surface
    ) = Unit
}

/**
 * The visibility rule for an impression: the product counts when at least half of
 * it is inside the window for [MIN_VISIBLE_MILLIS] without leaving it (#275).
 */
object SponsoredVisibility {
    const val MIN_VISIBLE_FRACTION = 0.5f
    const val MIN_VISIBLE_MILLIS = 1_000L

    /**
     * Part of the item that is inside the window, from 0 to 1. Rectangles use the
     * screen coordinates Compose gives (`boundsInWindow`), with the origin at the top left.
     * A zero-sized item or window counts as not visible.
     */
    fun visibleFraction(
        itemLeft: Float,
        itemTop: Float,
        itemRight: Float,
        itemBottom: Float,
        windowWidth: Float,
        windowHeight: Float
    ): Float {
        val itemWidth = itemRight - itemLeft
        val itemHeight = itemBottom - itemTop
        if (itemWidth <= 0f || itemHeight <= 0f || windowWidth <= 0f || windowHeight <= 0f) return 0f

        val visibleWidth = minOf(itemRight, windowWidth) - maxOf(itemLeft, 0f)
        val visibleHeight = minOf(itemBottom, windowHeight) - maxOf(itemTop, 0f)
        if (visibleWidth <= 0f || visibleHeight <= 0f) return 0f

        return ((visibleWidth * visibleHeight) / (itemWidth * itemHeight)).coerceIn(0f, 1f)
    }

    fun isImpression(fraction: Float, visibleMillis: Long): Boolean =
        fraction >= MIN_VISIBLE_FRACTION && visibleMillis >= MIN_VISIBLE_MILLIS
}

/** Sends one batch of events. It throws when the batch must be retried. */
interface SponsoredEventSender {
    suspend fun send(events: List<SponsoredEvent>)
}

/** Keeps the not-yet-sent events so a lost connection does not lose them. */
interface SponsoredEventStore {
    fun load(): List<SponsoredEvent>
    fun save(events: List<SponsoredEvent>)
}

/** Kept only while the app runs (tests, or no storage). */
class InMemorySponsoredEventStore(
    initial: List<SponsoredEvent> = emptyList()
) : SponsoredEventStore {
    private var events: List<SponsoredEvent> = initial

    override fun load(): List<SponsoredEvent> = events

    override fun save(events: List<SponsoredEvent>) {
        this.events = events.toList()
    }
}

/** Kept on the phone, so closing the app with events still queued does not lose them. */
class PrefsSponsoredEventStore(private val prefs: SharedPreferences) : SponsoredEventStore {
    override fun load(): List<SponsoredEvent> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return decodeSponsoredEvents(raw)
    }

    override fun save(events: List<SponsoredEvent>) {
        prefs.edit().putString(KEY, encodeSponsoredEvents(events)).apply()
    }

    private companion object {
        const val KEY = "pending_sponsored_events"
    }
}

internal fun encodeSponsoredEvents(events: List<SponsoredEvent>): String =
    JSONArray().apply { events.forEach { put(it.toJson()) } }.toString()

internal fun decodeSponsoredEvents(raw: String): List<SponsoredEvent> = try {
    val array = JSONArray(raw)
    (0 until array.length()).mapNotNull { index ->
        array.optJSONObject(index)?.let(SponsoredEvent::fromJson)
    }
} catch (_: Exception) {
    emptyList()
}

/**
 * Queues impressions and clicks, sends them in batches every [batchIntervalMillis]
 * (and whenever [flush] is called, e.g. when the app goes to the background) and
 * keeps a failed batch for the next try. Events older than [maxAgeMillis] are dropped.
 *
 * The visibility rule itself is in [SponsoredVisibility]; the screens only report an
 * impression after the product has been half visible for a second.
 */
class SponsoredEventTracker(
    private val sender: SponsoredEventSender,
    private val store: SponsoredEventStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val batchIntervalMillis: Long = DEFAULT_BATCH_INTERVAL_MILLIS,
    private val maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    /** Events are only reported for a real, signed-in account (#275). */
    private val isEnabled: () -> Boolean = { true },
    private val onError: (Throwable) -> Unit = {}
) : SponsoredEventRecorder {

    private val lock = Any()
    private val pending = mutableListOf<SponsoredEvent>()
    private val storeMutex = Mutex()
    private var flushJob: Job? = null

    init {
        val now = clock()
        val stored = store.load()
        val restored = stored.filter { it.isFresh(now) }
        synchronized(lock) { pending.addAll(restored) }
        if (restored.size != stored.size) persist()
    }

    override fun recordImpression(
        productId: String,
        partnerName: String?,
        campaignId: String?,
        surface: SponsoredEvent.Surface
    ) = record(
        SponsoredEvent(
            type = SponsoredEvent.Type.IMPRESSION,
            productId = productId,
            partnerName = partnerName,
            campaignId = campaignId,
            surface = surface,
            timestamp = clock()
        )
    )

    override fun recordClick(
        productId: String,
        partnerName: String?,
        campaignId: String?,
        surface: SponsoredEvent.Surface
    ) = record(
        SponsoredEvent(
            type = SponsoredEvent.Type.CLICK,
            productId = productId,
            partnerName = partnerName,
            campaignId = campaignId,
            surface = surface,
            timestamp = clock()
        )
    )

    private fun record(event: SponsoredEvent) {
        if (!isEnabled()) return
        val snapshot = synchronized(lock) {
            pruneLocked(clock())
            pending += event
            pending.toList()
        }
        if (snapshot.isNotEmpty()) persist()
    }

    /** Starts the 30-second loop that sends the queue. Call once per app process. */
    fun start() {
        if (flushJob?.isActive == true) return
        flushJob = scope.launch {
            while (isActive) {
                delay(batchIntervalMillis)
                flush()
            }
        }
    }

    /** Stops the periodic loop (tests and sign-out). */
    fun stop() {
        flushJob?.cancel()
        flushJob = null
    }

    /**
     * Sends everything queued now. A failed request keeps the batch for the next
     * call: the app is not blocked and the events are not lost.
     */
    suspend fun flush() {
        val batch = synchronized(lock) {
            pruneLocked(clock())
            pending.toList()
        }
        if (batch.isEmpty()) return

        try {
            sender.send(batch)
        } catch (e: Exception) {
            onError(e)
            persist() // still pending, saved again in case the process dies
            return
        }

        val remaining = synchronized(lock) {
            pending.removeAll(batch.toSet())
            pending.toList()
        }
        storeMutex.withLock { store.save(remaining) }
    }

    /** Number of events waiting to be sent (tests and diagnostics). */
    fun pendingCount(): Int = synchronized(lock) { pending.size }

    /** Drops the queue, e.g. when the user signs out so nothing is attributed to the next account. */
    suspend fun clear() {
        synchronized(lock) { pending.clear() }
        storeMutex.withLock { store.save(emptyList()) }
    }

    private fun pruneLocked(now: Long) {
        pending.removeAll { !it.isFresh(now) }
    }

    private fun SponsoredEvent.isFresh(now: Long): Boolean =
        now - timestamp <= maxAgeMillis && timestamp <= now

    private fun persist() {
        scope.launch {
            storeMutex.withLock {
                val snapshot = synchronized(lock) { pending.toList() }
                store.save(snapshot)
            }
        }
    }

    companion object {
        const val DEFAULT_BATCH_INTERVAL_MILLIS = 30_000L
        const val DEFAULT_MAX_AGE_MILLIS = 24 * 60 * 60 * 1_000L
    }
}

/** `POST /api/events` (Backend#97): the batched impressions and clicks of the signed-in user. */
class RemoteSponsoredEventsService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SponsoredEventSender {

    override suspend fun send(events: List<SponsoredEvent>) {
        if (events.isEmpty()) return
        val token = tokenProvider()?.takeIf { it.isNotBlank() }
            ?: throw IOException("Not signed in")
        val body = JSONObject()
            .put("events", JSONArray().apply { events.forEach { put(it.toJson()) } })
            .toString()
            .toRequestBody(JSON)

        val request = Request.Builder()
            .url("${backendUrl.trimEnd('/')}$EVENTS_PATH")
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()

        withContext(ioDispatcher) {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Sponsored events rejected (${response.code})")
                }
            }
        }
    }

    companion object {
        const val EVENTS_PATH = "/api/events"

        private val JSON = "application/json; charset=utf-8".toMediaType()

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(30L, TimeUnit.SECONDS)
            .build()
    }
}

/** Convenience for the screens: reports a click using the data of a marketplace product. */
fun SponsoredEventRecorder.recordClick(product: MarketplaceProduct, surface: SponsoredEvent.Surface) =
    recordClick(
        productId = product.id,
        partnerName = product.partnerName ?: product.sellerName,
        campaignId = product.campaignId,
        surface = surface
    )

/** Convenience for the screens: reports an impression using the data of a marketplace product. */
fun SponsoredEventRecorder.recordImpression(product: MarketplaceProduct, surface: SponsoredEvent.Surface) =
    recordImpression(
        productId = product.id,
        partnerName = product.partnerName ?: product.sellerName,
        campaignId = product.campaignId,
        surface = surface
    )
