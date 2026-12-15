package com.hodowo.data

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SponsoredEventsTest {

    // ---------------------------------------------------------------
    // Visibility rule: half of the product inside the window for 1 s
    // ---------------------------------------------------------------

    @Test
    fun fullyVisibleItemIsOne() {
        assertEquals(
            1f,
            SponsoredVisibility.visibleFraction(0f, 0f, 100f, 100f, 1000f, 1000f),
            0.001f
        )
    }

    @Test
    fun halfVisibleWidthCountsAsHalf() {
        assertEquals(
            0.5f,
            SponsoredVisibility.visibleFraction(0f, 0f, 100f, 100f, 50f, 1000f),
            0.001f
        )
    }

    @Test
    fun lessThanHalfVisibleIsNotAnImpression() {
        val fraction = SponsoredVisibility.visibleFraction(0f, 0f, 100f, 100f, 49f, 1000f)
        assertTrue(fraction < SponsoredVisibility.MIN_VISIBLE_FRACTION)
        assertFalse(SponsoredVisibility.isImpression(fraction, 5_000))
    }

    @Test
    fun itemBelowTheWindowIsNotVisible() {
        assertEquals(
            0f,
            SponsoredVisibility.visibleFraction(0f, 1200f, 100f, 1400f, 1000f, 1000f),
            0.001f
        )
    }

    @Test
    fun itemScrolledHalfAboveTheWindowCountsAsHalf() {
        assertEquals(
            0.5f,
            SponsoredVisibility.visibleFraction(0f, -50f, 100f, 50f, 1000f, 1000f),
            0.001f
        )
    }

    @Test
    fun zeroSizedWindowOrItemIsNotVisible() {
        assertEquals(0f, SponsoredVisibility.visibleFraction(0f, 0f, 0f, 100f, 1000f, 1000f), 0.001f)
        assertEquals(0f, SponsoredVisibility.visibleFraction(0f, 0f, 100f, 100f, 0f, 1000f), 0.001f)
    }

    @Test
    fun impressionNeedsHalfVisibleForOneSecond() {
        assertTrue(SponsoredVisibility.isImpression(0.5f, 1_000))
        assertTrue(SponsoredVisibility.isImpression(1f, 5_000))
        assertFalse(SponsoredVisibility.isImpression(0.5f, 999))
        assertFalse(SponsoredVisibility.isImpression(0.49f, 10_000))
    }

    // ---------------------------------------------------------------
    // Queue: batching, retry, 24 h expiry, signed-out accounts
    // ---------------------------------------------------------------

    private class RecordingSender : SponsoredEventSender {
        val batches = mutableListOf<List<SponsoredEvent>>()
        var attempts = 0
        var failNext = false

        override suspend fun send(events: List<SponsoredEvent>) {
            attempts++
            if (failNext) {
                failNext = false
                throw IOException("offline")
            }
            batches += events
        }
    }

    private fun event(
        id: String = "p1",
        type: SponsoredEvent.Type = SponsoredEvent.Type.IMPRESSION,
        timestamp: Long = 1_000
    ) = SponsoredEvent(
        type = type,
        productId = id,
        partnerName = "Bosch",
        campaignId = "spring",
        surface = SponsoredEvent.Surface.SEARCH,
        timestamp = timestamp
    )

    @Test
    fun storesImpressionsAndClicksAndSendsThemInOneBatch() = runTest {
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(sender, InMemorySponsoredEventStore(), clock = { 1_000 }, scope = this)

        tracker.recordImpression("p1", "Bosch", "spring", SponsoredEvent.Surface.SEARCH)
        tracker.recordClick("p1", "Bosch", "spring", SponsoredEvent.Surface.SEARCH)

        assertEquals(2, tracker.pendingCount())
        tracker.flush()

        assertEquals(1, sender.batches.size)
        assertEquals(listOf(SponsoredEvent.Type.IMPRESSION, SponsoredEvent.Type.CLICK), sender.batches.single().map { it.type })
        assertEquals(0, tracker.pendingCount())
    }

    @Test
    fun failedBatchIsKeptAndRetried() = runTest {
        val sender = RecordingSender().apply { failNext = true }
        val tracker = SponsoredEventTracker(sender, InMemorySponsoredEventStore(), clock = { 1_000 }, scope = this)

        tracker.recordClick("p1", "Bosch", null, SponsoredEvent.Surface.MARKET_HOME)
        tracker.flush()
        assertEquals(1, sender.attempts)
        assertEquals(1, tracker.pendingCount())

        tracker.flush()
        assertEquals(2, sender.attempts)
        assertEquals(1, sender.batches.single().size)
        assertEquals(0, tracker.pendingCount())
    }

    @Test
    fun eventsOlderThanTwentyFourHoursAreDropped() = runTest {
        var now = 10_000L
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(sender, InMemorySponsoredEventStore(), clock = { now }, scope = this)

        tracker.recordImpression("old", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        now += SponsoredEventTracker.DEFAULT_MAX_AGE_MILLIS + 1
        tracker.flush()

        assertTrue(sender.batches.isEmpty())
        assertEquals(0, tracker.pendingCount())
    }

    @Test
    fun nothingIsRecordedForAnAnonymousAccount() = runTest {
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(
            sender = sender,
            store = InMemorySponsoredEventStore(),
            clock = { 1_000 },
            scope = this,
            isEnabled = { false }
        )

        tracker.recordImpression("p1", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        tracker.flush()

        assertEquals(0, tracker.pendingCount())
        assertTrue(sender.batches.isEmpty())
    }

    @Test
    fun clearDropsTheQueueOnSignOut() = runTest {
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(sender, InMemorySponsoredEventStore(), clock = { 1_000 }, scope = this)
        tracker.recordImpression("p1", "Bosch", null, SponsoredEvent.Surface.SEARCH)

        tracker.clear()
        tracker.flush()

        assertEquals(0, tracker.pendingCount())
        assertTrue(sender.batches.isEmpty())
    }

    @Test
    fun storedEventsSurviveARestart() = runTest {
        val sender = RecordingSender()
        val store = InMemorySponsoredEventStore()
        val first = SponsoredEventTracker(sender, store, clock = { 1_000 }, scope = this)
        first.recordImpression("p1", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        advanceUntilIdle()

        val second = SponsoredEventTracker(sender, store, clock = { 1_000 }, scope = this)
        assertEquals(1, second.pendingCount())
        second.flush()

        assertEquals(1, sender.batches.single().size)
        assertEquals("p1", sender.batches.single().single().productId)
    }

    @Test
    fun storedEventsOlderThanTwentyFourHoursAreNotRestored() = runTest {
        val store = InMemorySponsoredEventStore(listOf(event(timestamp = 1_000)))
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(
            sender = sender,
            store = store,
            clock = { 1_000 + SponsoredEventTracker.DEFAULT_MAX_AGE_MILLIS + 1 },
            scope = this
        )

        assertEquals(0, tracker.pendingCount())
        tracker.flush()
        assertTrue(sender.batches.isEmpty())
    }

    @Test
    fun eventsAreSerializedForStorageAndTheBackend() {
        val json = event().toJson()
        assertEquals("impression", json.getString("type"))
        assertEquals("p1", json.getString("product_id"))
        assertEquals("Bosch", json.getString("partner"))
        assertEquals("spring", json.getString("campaign"))
        assertEquals("search", json.getString("surface"))

        val restored = decodeSponsoredEvents(encodeSponsoredEvents(listOf(event())))
        assertEquals(listOf(event()), restored)
    }

    // ---------------------------------------------------------------
    // POST /api/events
    // ---------------------------------------------------------------

    private lateinit var server: MockWebServer

    @Before
    fun setUpServer() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDownServer() {
        server.shutdown()
    }

    private fun remoteService(token: String? = "token-123") = RemoteSponsoredEventsService(
        backendUrl = server.url("/").toString(),
        tokenProvider = { token },
        ioDispatcher = kotlinx.coroutines.Dispatchers.Unconfined
    )

    @Test
    fun sendsTheBatchToTheEventsEndpointWithTheToken() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        remoteService().send(listOf(event()))

        val request = server.takeRequest()
        assertEquals("/api/events", request.path)
        assertEquals("Bearer token-123", request.getHeader("Authorization"))
        val body = JSONObject(request.body.readUtf8())
        val events = body.getJSONArray("events")
        assertEquals(1, events.length())
        assertEquals("impression", events.getJSONObject(0).getString("type"))
    }

    @Test
    fun manyEventsTravelTogether() = runTest {
        server.enqueue(MockResponse().setResponseCode(200))

        remoteService().send(listOf(event("a"), event("b"), event("c")))

        val body = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals(3, body.getJSONArray("events").length())
    }

    @Test(expected = IOException::class)
    fun serverErrorThrowsSoTheEventsStayQueued() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        remoteService().send(listOf(event()))
    }

    @Test(expected = IOException::class)
    fun signedOutAccountThrowsAndSendsNothing() = runTest {
        remoteService(token = null).send(listOf(event()))
    }

    @Test
    fun emptyBatchDoesNotCallTheBackend() = runTest {
        remoteService().send(emptyList())
        assertEquals(0, server.requestCount)
    }

    // ---------------------------------------------------------------
    // Corners the happy path does not reach (coverage of #298)
    // ---------------------------------------------------------------

    private class CapturingRecorder : SponsoredEventRecorder {
        val events = mutableListOf<SponsoredEvent>()

        override fun recordImpression(
            productId: String,
            partnerName: String?,
            campaignId: String?,
            surface: SponsoredEvent.Surface
        ) {
            events += SponsoredEvent(SponsoredEvent.Type.IMPRESSION, productId, partnerName, campaignId, surface, 0)
        }

        override fun recordClick(
            productId: String,
            partnerName: String?,
            campaignId: String?,
            surface: SponsoredEvent.Surface
        ) {
            events += SponsoredEvent(SponsoredEvent.Type.CLICK, productId, partnerName, campaignId, surface, 0)
        }
    }

    @Test
    fun theNoOpRecorderAcceptsEverything() {
        val recorder: SponsoredEventRecorder = NoSponsoredEventRecorder

        // No campaign given: the interface default (null) is used.
        recorder.recordImpression("p1", null, surface = SponsoredEvent.Surface.SEARCH)
        recorder.recordClick("p1", null, surface = SponsoredEvent.Surface.SEARCH)
    }

    @Test
    fun productExtensionsReportThePartnerAndCampaign() {
        val recorder = CapturingRecorder()
        val sponsored = MarketplaceProduct(
            id = "p1",
            title = "Washer",
            description = "",
            partnerName = "Bosch",
            sellerName = "Ana",
            campaignId = "spring",
            sponsored = true
        )
        val community = MarketplaceProduct(
            id = "p2",
            title = "Pump",
            description = "",
            partnerName = null,
            sellerName = "Ana"
        )

        recorder.recordImpression(sponsored, SponsoredEvent.Surface.SEARCH)
        recorder.recordClick(sponsored, SponsoredEvent.Surface.MARKET_HOME)
        recorder.recordClick(community, SponsoredEvent.Surface.NOTIFICATIONS)

        assertEquals(3, recorder.events.size)
        assertEquals(SponsoredEvent.Type.IMPRESSION, recorder.events[0].type)
        assertEquals("Bosch", recorder.events[0].partnerName)
        assertEquals("spring", recorder.events[0].campaignId)
        assertEquals(SponsoredEvent.Type.CLICK, recorder.events[1].type)
        // Without a partner the seller is reported, and there is no campaign.
        assertEquals("Ana", recorder.events[2].partnerName)
        assertEquals(null, recorder.events[2].campaignId)
    }

    @Test
    fun zeroHeightOrSidewaysItemsAreNotVisible() {
        // Zero height, of the item and of the window.
        assertEquals(0f, SponsoredVisibility.visibleFraction(0f, 0f, 100f, 0f, 1000f, 1000f), 0.001f)
        assertEquals(0f, SponsoredVisibility.visibleFraction(0f, 0f, 100f, 100f, 1000f, 0f), 0.001f)
        // Completely to the right of the window.
        assertEquals(0f, SponsoredVisibility.visibleFraction(1200f, 0f, 1300f, 100f, 1000f, 1000f), 0.001f)
    }

    @Test
    fun eventsWithoutPartnerOrCampaignRoundTripThroughJson() {
        val without = event().copy(partnerName = null, campaignId = null)
        val json = without.toJson()

        assertTrue(json.isNull("partner"))
        assertTrue(json.isNull("campaign"))
        assertEquals(without, SponsoredEvent.fromJson(json))
        assertEquals(null, SponsoredEvent.fromJson(JSONObject("""{"type":"view"}""")))
    }

    @Test
    fun corruptOrInvalidStoredEventsAreSkipped() {
        assertTrue(decodeSponsoredEvents("not json").isEmpty())
        assertTrue(decodeSponsoredEvents("[]").isEmpty())

        val raw = """
            [42,
             {"type":"view","product_id":"p1","surface":"search","timestamp":1},
             {"type":"impression","product_id":"p1","surface":"nowhere","timestamp":1},
             {"type":"impression","product_id":"  ","surface":"search","timestamp":1},
             {"type":"click","product_id":"p2","surface":"search","partner":null,"campaign":null,"timestamp":7}]
        """.trimIndent()
        val decoded = decodeSponsoredEvents(raw)

        assertEquals(1, decoded.size)
        assertEquals("p2", decoded.single().productId)
        assertEquals(null, decoded.single().partnerName)
        assertEquals(null, decoded.single().campaignId)
        assertEquals(7L, decoded.single().timestamp)
    }

    @Test
    fun prefsStoreIsEmptyWhenNothingWasSaved() {
        val prefs = mockk<SharedPreferences>()
        every { prefs.getString("pending_sponsored_events", null) } returns null

        assertTrue(PrefsSponsoredEventStore(prefs).load().isEmpty())
    }

    @Test
    fun prefsStoreKeepsTheQueueBetweenRestarts() {
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        val saved = slot<String>()
        every { prefs.getString("pending_sponsored_events", null) } returns encodeSponsoredEvents(listOf(event()))
        every { prefs.edit() } returns editor
        every { editor.putString("pending_sponsored_events", capture(saved)) } returns editor
        val store = PrefsSponsoredEventStore(prefs)

        assertEquals(listOf(event()), store.load())

        store.save(listOf(event("p2", SponsoredEvent.Type.CLICK)))
        assertEquals(listOf(event("p2", SponsoredEvent.Type.CLICK)), decodeSponsoredEvents(saved.captured))
        verify { editor.apply() }
    }

    @Test
    fun eventsFromTheFutureAreNotRestored() = runTest {
        val store = InMemorySponsoredEventStore(listOf(event(timestamp = 2_000)))
        val tracker = SponsoredEventTracker(
            sender = RecordingSender(),
            store = store,
            clock = { 1_000 },
            scope = this
        )

        assertEquals(0, tracker.pendingCount())
    }

    @Test
    fun recordingPrunesEventsThatAgedOutOfTheQueue() = runTest {
        var now = 1_000L
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(sender, InMemorySponsoredEventStore(), clock = { now }, scope = this)

        tracker.recordImpression("old", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        now += SponsoredEventTracker.DEFAULT_MAX_AGE_MILLIS + 1
        tracker.recordClick("fresh", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        tracker.flush()

        assertEquals(1, sender.batches.single().size)
        assertEquals("fresh", sender.batches.single().single().productId)
    }

    @Test
    fun aFailedFlushReportsTheErrorAndKeepsTheEvents() = runTest {
        val errors = mutableListOf<Throwable>()
        val sender = RecordingSender().apply { failNext = true }
        val tracker = SponsoredEventTracker(
            sender = sender,
            store = InMemorySponsoredEventStore(),
            clock = { 1_000 },
            scope = this,
            onError = { errors += it }
        )

        tracker.recordClick("p1", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        tracker.flush()

        assertEquals(1, errors.size)
        assertTrue(errors.single() is IOException)
        assertEquals(1, tracker.pendingCount())
    }

    @Test
    fun startFlushesEveryIntervalAndStopEndsTheLoop() = runTest {
        val sender = RecordingSender()
        val tracker = SponsoredEventTracker(
            sender = sender,
            store = InMemorySponsoredEventStore(),
            clock = { 1_000 },
            scope = this,
            batchIntervalMillis = 5_000
        )

        tracker.start()
        tracker.start() // Already running: no second loop.
        val recorder: SponsoredEventRecorder = tracker
        recorder.recordClick("p1", "Bosch", surface = SponsoredEvent.Surface.SEARCH)

        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(1, sender.batches.size)
        assertEquals(null, sender.batches.single().single().campaignId)

        tracker.recordClick("p2", "Bosch", null, SponsoredEvent.Surface.SEARCH)
        tracker.stop()
        tracker.stop() // No loop running: stopping again does nothing.
        advanceTimeBy(10_000)
        runCurrent()
        assertEquals(1, sender.batches.size)
        assertEquals(1, tracker.pendingCount())
    }

    @Test(expected = IOException::class)
    fun aBlankTokenThrowsAndSendsNothing() = runTest {
        remoteService(token = "  ").send(listOf(event()))
    }

    @Test
    fun theDefaultHttpClientIsBuiltWhenNoneIsGiven() = runTest {
        val service = RemoteSponsoredEventsService(
            backendUrl = server.url("/").toString(),
            tokenProvider = { null }
        )

        service.send(emptyList())

        assertEquals(0, server.requestCount)
    }
}
