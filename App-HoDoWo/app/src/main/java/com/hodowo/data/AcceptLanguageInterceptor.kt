package com.hodowo.data

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `Accept-Language` with the app language to every backend request (#237), so the
 * AI answers in the language the app shows. The language is read for each request, so
 * a change in Settings applies at once. A request that already sets the header keeps it.
 */
class AcceptLanguageInterceptor(
    private val language: () -> String = { requestLanguage() },
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(HEADER) != null) return chain.proceed(request)
        return chain.proceed(request.newBuilder().header(HEADER, language()).build())
    }

    companion object {
        const val HEADER = "Accept-Language"
    }
}
