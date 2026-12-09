package com.hodowo.data

import com.hodowo.viewmodel.Appliance
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** The client half of the dynamic AI limit: headers, 429 and /api/ai/limits. */
class AiQuotaTest {

    private lateinit var server: MockWebServer
    private lateinit var baseUrl: String

    @Before
    fun setUp() {
        AiQuotaStore.clear()
        server = MockWebServer()
        server.start()
        baseUrl = server.url("/").toString()
    }

    @After
    fun tearDown() {
        server.shutdown()
        AiQuotaStore.clear()
    }

    private fun MockResponse.withQuotaHeaders(
        scope: String,
        limit: Int,
        remaining: Int,
        reset: Long
    ): MockResponse = this
        .addHeader("X-AI-Limit-Scope", scope)
        .addHeader("X-AI-Limit-Limit", limit.toString())
        .addHeader("X-AI-Limit-Remaining", remaining.toString())
        .addHeader("X-AI-Limit-Reset", reset.toString())
        .addHeader("X-AI-Limit-Window", "600")
        .addHeader("X-AI-Limit-Active-Users", "9")

    @Test
    fun scanResponseHeadersUpdateTheStore() = runTest {
        val reset = 1_700_000_600L
        server.enqueue(
            MockResponse()
                .setBody("""{"device": {"name": "Washer"}, "controls": []}""")
                .withQuotaHeaders(AI_SCOPE_AR, 7, 5, reset)
        )
        val service = RemoteArScanService(baseUrl, tokenProvider = { null })

        service.scan(byteArrayOf(1, 2, 3), language = "en")

        val quota = AiQuotaStore.quotas.value[AI_SCOPE_AR]!!
        assertEquals(7, quota.limit)
        assertEquals(2, quota.used)
        assertEquals(5, quota.remaining)
        assertEquals(reset, quota.resetAtEpochSeconds)
        assertEquals(600, quota.windowSeconds)
        assertEquals(9, quota.activeUsers)
        assertTrue(AiQuotaStore.quotas.value[AI_SCOPE_CHAT] == null)
    }

    @Test
    fun scan429BecomesATypedExceptionWithTheCountdown() = runTest {
        val reset = System.currentTimeMillis() / 1000 + 120
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"code":"ai_rate_limited","detail":"Too many requests"}""")
                .withQuotaHeaders(AI_SCOPE_AR, 4, 0, reset)
                .addHeader("Retry-After", "120")
        )
        val service = RemoteArScanService(baseUrl, tokenProvider = { null })

        try {
            service.scan(byteArrayOf(1), language = "en")
            fail("expected AiQuotaExceededException")
        } catch (expected: AiQuotaExceededException) {
            assertEquals(4, expected.quota?.limit)
            assertEquals(0, expected.quota?.remaining)
            assertEquals(reset * 1000L, expected.retryAtMillis)
        }
        assertEquals(0, AiQuotaStore.quotas.value[AI_SCOPE_AR]?.remaining)
    }

    @Test
    fun chat429BecomesATypedException() = runTest {
        val reset = System.currentTimeMillis() / 1000 + 60
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"code":"ai_rate_limited"}""")
                .withQuotaHeaders(AI_SCOPE_CHAT, 11, 0, reset)
                .addHeader("Retry-After", "60")
        )
        val service = RemoteHoDoWoAiService(
            backendUrl = baseUrl,
            loadImage = { byteArrayOf(1) },
            tokenProvider = { null },
            language = { "en" }
        )

        try {
            service.askQuestion("What now?", Appliance("Washer", null, null, 1f))
            fail("expected AiQuotaExceededException")
        } catch (expected: AiQuotaExceededException) {
            assertEquals(AI_SCOPE_CHAT, expected.quota?.scope)
            assertEquals(11, expected.quota?.limit)
        }
    }

    @Test
    fun streamingChat429KeepsTheTypedError() = runTest {
        val reset = System.currentTimeMillis() / 1000 + 90
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"code":"ai_rate_limited"}""")
                .withQuotaHeaders(AI_SCOPE_CHAT, 4, 0, reset)
                .addHeader("Retry-After", "90")
        )
        val service = RemoteHoDoWoAiService(
            backendUrl = baseUrl,
            loadImage = { byteArrayOf(1) },
            tokenProvider = { null },
            language = { "en" }
        )

        try {
            service.streamAnswerEvents("What now?", null, null, emptyList()).toList()
            fail("expected AiQuotaExceededException")
        } catch (expected: AiQuotaExceededException) {
            assertEquals(4, expected.quota?.limit)
        }
        assertEquals("/api/chat/stream", server.takeRequest().path)
    }

    @Test
    fun limitsEndpointFillsBothScopesWithoutConsumingAnything() = runTest {
        val now = System.currentTimeMillis() / 1000
        server.enqueue(
            MockResponse().setBody(
                """{"window_seconds":600,"limits":{
                    "chat":{"limit":20,"used":3,"remaining":17,"reset_at":${now + 600},"window_seconds":600,"active_users":1},
                    "ar":{"limit":4,"used":1,"remaining":3,"reset_at":${now + 600},"window_seconds":600,"active_users":15}
                }}"""
            )
        )
        val service = RemoteAiQuotaService(baseUrl, tokenProvider = { "token-xyz" })

        service.refresh()

        val request = server.takeRequest()
        assertEquals("/api/ai/limits", request.path)
        assertEquals("Bearer token-xyz", request.getHeader("Authorization"))
        assertEquals(20, AiQuotaStore.quotas.value[AI_SCOPE_CHAT]?.limit)
        assertEquals(17, AiQuotaStore.quotas.value[AI_SCOPE_CHAT]?.remaining)
        assertEquals(4, AiQuotaStore.quotas.value[AI_SCOPE_AR]?.limit)
        assertEquals(3, AiQuotaStore.quotas.value[AI_SCOPE_AR]?.remaining)
    }

    @Test
    fun limitsRefreshOfflineDoesNotThrowWhenTheTokenFails() = runTest {
        val service = RemoteAiQuotaService(
            baseUrl,
            tokenProvider = { throw java.io.IOException("No connection to the server, check your connection") }
        )

        service.refresh()

        assertEquals(0, server.requestCount)
        assertTrue(AiQuotaStore.quotas.value.isEmpty())
    }

    @Test
    fun limitsRefreshKeepsCancellationWhenTheTokenIsCancelled() = runTest {
        val service = RemoteAiQuotaService(
            baseUrl,
            tokenProvider = { throw kotlinx.coroutines.CancellationException("screen closed") }
        )

        try {
            service.refresh()
            fail("The cancellation must reach the caller")
        } catch (e: kotlinx.coroutines.CancellationException) {
            assertEquals("screen closed", e.message)
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun aiQuotaExceededExceptionCalculatesRetryAtMillisWhenQuotaIsNull() {
        val exception = AiQuotaExceededException(quota = null, retryAfterSeconds = 120)
        assertTrue(exception.retryAtMillis > System.currentTimeMillis())
        assertEquals("AI request limit reached", exception.message)
    }

    @Test
    fun responseAiQuotaOrNullReturnsNullWhenHeadersAreMissingOrMalformed() {
        val responseNoHeaders = Response.Builder()
            .request(Request.Builder().url("http://localhost").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .build()
        Assert.assertNull(responseNoHeaders.aiQuotaOrNull())

        val responseBadLimit = Response.Builder()
            .request(Request.Builder().url("http://localhost").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .addHeader("X-AI-Limit-Scope", "chat")
            .addHeader("X-AI-Limit-Limit", "not-a-number")
            .build()
        Assert.assertNull(responseBadLimit.aiQuotaOrNull())
    }
}
