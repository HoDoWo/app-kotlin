package com.hodowo.data

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** The backend is told the app language, so the AI answers in it (#237). */
class AiLanguageTest {

    private lateinit var server: MockWebServer
    private var appLanguage = "es"
    private lateinit var service: RemoteHoDoWoAiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = RemoteHoDoWoAiService(
            backendUrl = server.url("/").toString(),
            loadImage = { byteArrayOf(1) },
            tokenProvider = { "token" },
            language = { appLanguage },
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    // ---------- requestLanguage ----------

    @Test
    fun theLanguageChosenInSettingsIsSent() {
        assertEquals("ca", requestLanguage(chosen = "ca", system = Locale.ENGLISH))
    }

    @Test
    fun theSystemLanguageIsSentWhenTheAppIsTranslatedIntoIt() {
        assertEquals("es", requestLanguage(chosen = "", system = Locale.forLanguageTag("es-ES")))
        assertEquals("ca", requestLanguage(chosen = "", system = Locale.forLanguageTag("ca-ES")))
    }

    @Test
    fun anUntranslatedSystemLanguageSendsEnglishLikeTheApp() {
        assertEquals("en", requestLanguage(chosen = "", system = Locale.FRANCE))
    }

    // ---------- Accept-Language ----------

    @Test
    fun theChatCarriesTheAppLanguage() = runTest {
        for (language in listOf("en", "es", "ca")) {
            appLanguage = language
            server.enqueue(MockResponse().setBody("""{"reply": "ok"}"""))

            service.askQuestion("Hola", null)

            assertEquals(language, server.takeRequest().getHeader("Accept-Language"))
        }
    }

    @Test
    fun theStreamedChatCarriesTheAppLanguage() = runTest {
        appLanguage = "ca"
        server.enqueue(MockResponse().setBody("event: response\ndata: {\"reply\": \"ok\"}\n\n"))

        service.streamAnswerEvents("Hola", null, null, emptyList()).toList()

        assertEquals("ca", server.takeRequest().getHeader("Accept-Language"))
    }

    @Test
    fun theDailyTipCarriesTheAppLanguage() = runTest {
        appLanguage = "es"
        server.enqueue(MockResponse().setBody("""{"tip": "Lava a 30 grados."}"""))

        service.dailyTip()

        assertEquals("es", server.takeRequest().getHeader("Accept-Language"))
    }

    @Test
    fun aLanguageChangeAppliesToTheNextRequest() = runTest {
        server.enqueue(MockResponse().setBody("""{"tip": "a"}"""))
        server.enqueue(MockResponse().setBody("""{"tip": "b"}"""))

        appLanguage = "es"
        service.dailyTip()
        appLanguage = "ca"
        service.dailyTip()

        assertEquals("es", server.takeRequest().getHeader("Accept-Language"))
        assertEquals("ca", server.takeRequest().getHeader("Accept-Language"))
    }

    @Test
    fun aHeaderSetByTheRequestIsKept() {
        server.enqueue(MockResponse())
        val client = OkHttpClient.Builder().addInterceptor(AcceptLanguageInterceptor { "es" }).build()

        client.newCall(
            Request.Builder().url(server.url("/")).header("Accept-Language", "it").build()
        ).execute().close()

        assertEquals("it", server.takeRequest().getHeader("Accept-Language"))
    }
}
