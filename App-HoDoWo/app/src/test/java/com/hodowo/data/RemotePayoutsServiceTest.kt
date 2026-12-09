package com.hodowo.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RemotePayoutsServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: RemotePayoutsService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = RemotePayoutsService(
            backendUrl = server.url("/").toString(),
            tokenProvider = { "token-payouts" }
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun json(body: String, code: Int = 200) = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    @Test
    fun balanceFetchesAccountDetailsAndPayoutsHistory() = runTest {
        server.enqueue(
            json(
                """{
                    "available_cents": 5000,
                    "pending_cents": 1200,
                    "withdrawn_cents": 10000,
                    "min_withdrawal_cents": 200,
                    "method": {
                        "holder": "Marc Ribas",
                        "iban_masked": "ES91 **** **** 1332",
                        "iban_last4": "1332",
                        "country": "ES",
                        "status": "verified"
                    },
                    "payouts": [
                        {"payout_id": "p1", "amount_cents": 10000, "iban_last4": "1332", "status": "completed", "created_at": 1700000000}
                    ]
                }"""
            )
        )

        val balance = service.balance()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/payouts", request.path)
        assertEquals("Bearer token-payouts", request.getHeader("Authorization"))
        assertEquals(5000, balance.availableCents)
        assertEquals(1200, balance.pendingCents)
        assertEquals(10000, balance.withdrawnCents)
        assertEquals(200, balance.minWithdrawalCents)
        assertNotNull(balance.method)
        assertEquals("Marc Ribas", balance.method?.holder)
        assertEquals(1, balance.payouts.size)
        assertEquals("p1", balance.payouts[0].id)
    }

    @Test
    fun saveMethodPutsHolderAndIban() = runTest {
        server.enqueue(
            json(
                """{
                    "holder": "Marc Ribas",
                    "iban_masked": "ES91 **** **** 1332",
                    "iban_last4": "1332",
                    "country": "ES",
                    "status": "verified"
                }"""
            )
        )

        val method = service.saveMethod(" Marc Ribas ", " ES9121000418450200051332 ")

        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/payouts/method", request.path)
        val body = JSONObject(request.body.readUtf8())
        assertEquals("Marc Ribas", body.getString("holder"))
        assertEquals("ES9121000418450200051332", body.getString("iban"))
        assertEquals("ES91 **** **** 1332", method.ibanMasked)
    }

    @Test
    fun deleteMethodDeletesIBAN() = runTest {
        server.enqueue(json("{}"))

        service.deleteMethod()

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/payouts/method", request.path)
    }

    @Test
    fun withdrawTriggersPayout() = runTest {
        server.enqueue(
            json("""{"available_cents": 0, "pending_cents": 0, "withdrawn_cents": 5000}""")
        )

        val balance = service.withdraw()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/payouts/withdraw", request.path)
        assertEquals(0, balance.availableCents)
        assertEquals(5000, balance.withdrawnCents)
    }

    @Test
    fun refusalParsesFieldAndReason() {
        val jsonRefusal = """{"detail": {"field": "iban", "reason": "checksum"}}"""
        val ex = RemotePayoutsService.refusal(jsonRefusal)
        assertTrue(ex is PayoutMethodException)
        val pme = ex as PayoutMethodException
        assertEquals("iban", pme.field)
        assertEquals("checksum", pme.reason)
        assertEquals(null, pme.accountName)

        val closeMatch = RemotePayoutsService.refusal(
            """{"detail": {"field": "holder", "reason": "close_match", "account_name": "Marc Ribas"}}"""
        ) as PayoutMethodException
        assertEquals("close_match", closeMatch.reason)
        assertEquals("Marc Ribas", closeMatch.accountName)

        val stringRefusal = """{"detail": "Invalid IBAN holder"}"""
        val exString = RemotePayoutsService.refusal(stringRefusal)
        assertEquals("Invalid IBAN holder", exString.message)

        val emptyRefusal = "{}"
        val exEmpty = RemotePayoutsService.refusal(emptyRefusal)
        assertEquals("Request refused", exEmpty.message)
    }

    @Test
    fun parseMethodReturnsNullWhenMaskedIsBlankOrNull() {
        assertNull(RemotePayoutsService.parseMethod(null))
        assertNull(RemotePayoutsService.parseMethod(JSONObject("""{"iban_masked": ""}""")))
    }

    @Test(expected = PayoutMethodException::class)
    fun clientErrorRefusalThrowsPayoutMethodException() = runTest {
        server.enqueue(
            json("""{"detail": {"field": "holder", "reason": "invalid"}}""", code = 422)
        )

        service.saveMethod("123", "ES9121000418450200051332")
    }

    @Test(expected = IOException::class)
    fun unauthorizedResponseThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))

        service.balance()
    }

    @Test(expected = IOException::class)
    fun serverErrorThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))

        service.balance()
    }

    @Test(expected = IOException::class)
    fun malformedJsonThrows() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))

        service.balance()
    }

    // ---------- UnavailablePayoutsService ----------

    @Test
    fun unavailableBalanceReturnsDefaultBalance() = runTest {
        val balance = UnavailablePayoutsService.balance()
        assertEquals(0, balance.availableCents)
        assertNull(balance.method)
    }

    @Test(expected = IOException::class)
    fun unavailableSaveMethodThrows() = runTest {
        UnavailablePayoutsService.saveMethod("Holder", "ES9121000418450200051332")
    }

    @Test(expected = IOException::class)
    fun unavailableDeleteMethodThrows() = runTest {
        UnavailablePayoutsService.deleteMethod()
    }

    @Test(expected = IOException::class)
    fun unavailableWithdrawThrows() = runTest {
        UnavailablePayoutsService.withdraw()
    }
}
