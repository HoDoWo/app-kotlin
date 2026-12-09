package com.hodowo.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The chat quota: messages to the AI assistant. */
const val AI_SCOPE_CHAT = "chat"

/** The AR quota: camera scans and automatic guide alignment. */
const val AI_SCOPE_AR = "ar"

/**
 * One AI quota window as reported by the backend: how many requests the user
 * may make in [windowSeconds] and when the window resets.
 */
data class AiQuota(
    val scope: String,
    val limit: Int,
    val used: Int,
    val remaining: Int,
    val resetAtEpochSeconds: Long,
    val windowSeconds: Int,
    val activeUsers: Int
) {
    /** [resetAtEpochSeconds] in the phone clock, for countdowns. */
    val resetAtMillis: Long get() = resetAtEpochSeconds * 1000L
}

/**
 * The backend answered 429 for a chat or AR request: the user must wait until
 * [retryAtMillis]. [quota] carries the limit that applied at that moment.
 */
class AiQuotaExceededException(
    val quota: AiQuota?,
    retryAfterSeconds: Long
) : IOException("AI request limit reached") {

    /** When the user can try again, in epoch millis. */
    val retryAtMillis: Long = quota?.resetAtMillis
        ?.takeIf { it > System.currentTimeMillis() }
        ?: (System.currentTimeMillis() + retryAfterSeconds.coerceAtLeast(1L) * 1000L)
}

/**
 * Last quota seen per scope. The HTTP services update it from the
 * `X-AI-Limit-*` headers of every chat/AR response, and the chat and AR
 * screens observe it to show the remaining requests and the countdown.
 */
object AiQuotaStore {
    private val _quotas = MutableStateFlow<Map<String, AiQuota>>(emptyMap())
    val quotas: StateFlow<Map<String, AiQuota>> = _quotas.asStateFlow()

    fun update(quota: AiQuota) {
        _quotas.value = _quotas.value + (quota.scope to quota)
    }

    fun clear() {
        _quotas.value = emptyMap()
    }
}

/** Reads `X-AI-Limit-*`; null on endpoints that do not use the AI quota. */
internal fun Response.aiQuotaOrNull(): AiQuota? {
    val scope = header("X-AI-Limit-Scope") ?: return null
    val limit = header("X-AI-Limit-Limit")?.toIntOrNull() ?: return null
    val remaining = header("X-AI-Limit-Remaining")?.toIntOrNull() ?: return null
    val resetAt = header("X-AI-Limit-Reset")?.toLongOrNull() ?: return null
    return AiQuota(
        scope = scope,
        limit = limit,
        used = (limit - remaining).coerceAtLeast(0),
        remaining = remaining,
        resetAtEpochSeconds = resetAt,
        windowSeconds = header("X-AI-Limit-Window")?.toIntOrNull() ?: 600,
        activeUsers = header("X-AI-Limit-Active-Users")?.toIntOrNull() ?: 0
    )
}

/**
 * Stores the quota headers of [this] response and turns a 429 into
 * [AiQuotaExceededException], so screens can show a countdown instead of a
 * generic server error.
 */
internal fun Response.trackAiQuota() {
    val quota = aiQuotaOrNull()
    quota?.let(AiQuotaStore::update)
    if (code == HTTP_TOO_MANY_REQUESTS) {
        throw AiQuotaExceededException(
            quota = quota,
            retryAfterSeconds = header("Retry-After")?.toLongOrNull() ?: 0L
        )
    }
}

private const val HTTP_TOO_MANY_REQUESTS = 429

/**
 * Reads `GET /api/ai/limits` so the chat and AR screens can show the remaining
 * allowance before the user sends anything. Never consumes a request.
 */
class RemoteAiQuotaService(
    private val backendUrl: String,
    private val tokenProvider: suspend () -> String?,
    private val httpClient: OkHttpClient = defaultClient(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun refresh() {
        // Offline, Firebase cannot give a token and the provider throws IOException:
        // the notice is optional, so the chat must open anyway instead of crashing.
        val token = try {
            tokenProvider()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        val request = Request.Builder()
            .url("${backendUrl.trimEnd('/')}$PATH")
            .get()
            .apply { if (!token.isNullOrBlank()) header("Authorization", "Bearer $token") }
            .build()

        withContext(ioDispatcher) {
            try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val body = JSONObject(response.body?.string().orEmpty())
                    val window = body.optInt("window_seconds", 600)
                    val limits = body.optJSONObject("limits") ?: return@use
                    for (scope in SCOPES) {
                        val item = limits.optJSONObject(scope) ?: continue
                        AiQuotaStore.update(
                            AiQuota(
                                scope = scope,
                                limit = item.optInt("limit"),
                                used = item.optInt("used"),
                                remaining = item.optInt("remaining"),
                                resetAtEpochSeconds = item.optLong("reset_at"),
                                windowSeconds = item.optInt("window_seconds", window),
                                activeUsers = item.optInt("active_users")
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The notice is optional: without it the app still works and the
                // next chat/AR response brings the quota headers.
            }
        }
    }

    companion object {
        const val PATH = "/api/ai/limits"
        private val SCOPES = listOf(AI_SCOPE_CHAT, AI_SCOPE_AR)
        private const val CONNECT_TIMEOUT_S = 10L
        private const val READ_TIMEOUT_S = 15L

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_S, TimeUnit.SECONDS)
            .build()
    }
}
