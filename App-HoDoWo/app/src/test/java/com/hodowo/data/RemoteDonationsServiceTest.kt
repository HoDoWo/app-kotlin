package com.hodowo.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** `POST/GET /api/donations` calls of [RemoteDonationsService] (#20). */
class RemoteDonationsServiceTest {

    private lateinit var server: MockWebServer
    private var token: String? = "token-abc"
    private lateinit var service: RemoteDonationsService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        service = RemoteDonationsService(backendUrl = server.url("/").toString(), tokenProvider = { token })
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun failure(code: Int, body: String) = MockResponse().setResponseCode(code).setBody(body)

    @Test
    fun createDonationPostsTheAmountAndAuthToken() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"donation_id": "d1", "amount_cents": 500, "currency": "eur",
                    "client_secret": "pi_1_secret_abc"}"""
            )
        )

        val intent = service.createDonation(500)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/donations", request.path)
        assertEquals("Bearer token-abc", request.getHeader("Authorization"))
        assertEquals("""{"amount_cents":500}""", request.body.readUtf8())
        assertEquals("d1", intent.donationId)
        assertEquals(500, intent.amountCents)
        assertEquals("eur", intent.currency)
        assertEquals("pi_1_secret_abc", intent.clientSecret)
    }

    @Test
    fun noTokenSendsNoAuthorizationHeader() = runTest {
        token = null
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"donation_id": "d2", "amount_cents": 200, "client_secret": "pi_2_secret"}"""
            )
        )

        val intent = service.createDonation(200)

        assertNull(server.takeRequest().getHeader("Authorization"))
        assertEquals("eur", intent.currency)
    }

    @Test
    fun createDonationErrorDetailIsShown() = runTest {
        server.enqueue(failure(422, """{"detail": "amount must be between 100 and 50000 cents"}"""))

        val error = try {
            service.createDonation(50)
            fail("expected an exception")
            null
        } catch (e: DonationException) {
            e.message
        }
        assertEquals("amount must be between 100 and 50000 cents", error)
    }

    @Test
    fun unauthorizedIsAnIoException() = runTest {
        server.enqueue(failure(401, """{"detail": "sign in"}"""))

        try {
            service.listDonations()
            fail("expected an exception")
        } catch (e: IOException) {
            assertEquals("Not authorized: please sign in again", e.message)
        }
    }

    @Test
    fun missingClientSecretIsRejected() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"donation_id": "d1", "amount_cents": 500}"""))

        try {
            service.createDonation(500)
            fail("expected an exception")
        } catch (e: IOException) {
            assertTrue(e.message.orEmpty().contains("payment secret"))
        }
    }

    @Test
    fun listDonationsParsesHistoryAndNullPaidAt() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"donations": [
                    {"donation_id": "d2", "amount_cents": 1000, "currency": "eur", "status": "paid",
                     "created_at": 1700000000000, "paid_at": 1700000060000},
                    {"donation_id": "d1", "amount_cents": 200, "currency": "eur", "status": "pending",
                     "created_at": 1699999990000, "paid_at": null}
                ]}"""
            )
        )

        val donations = service.listDonations()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/donations", request.path)
        assertEquals("Bearer token-abc", request.getHeader("Authorization"))
        assertEquals(2, donations.size)
        assertEquals("d2", donations[0].donationId)
        assertEquals(1000, donations[0].amountCents)
        assertEquals("paid", donations[0].status)
        assertEquals(1700000000000L, donations[0].createdAt)
        assertEquals(1700000060000L, donations[0].paidAt)
        assertEquals("pending", donations[1].status)
        assertNull(donations[1].paidAt)
    }

    @Test
    fun listDonationsAcceptsAnEmptyOrMissingArray() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"donations": []}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{}"""))

        assertTrue(service.listDonations().isEmpty())
        assertTrue(service.listDonations().isEmpty())
    }

    @Test
    fun listDonationsFailureUsesTheServerDetail() = runTest {
        server.enqueue(failure(503, """{"detail": "donations are unavailable"}"""))

        try {
            service.listDonations()
            fail("expected an exception")
        } catch (e: DonationException) {
            assertEquals("donations are unavailable", e.message)
        }
    }

    @Test
    fun invalidJsonIsRejected() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not json"))

        try {
            service.listDonations()
            fail("expected an exception")
        } catch (e: IOException) {
            assertEquals("Invalid server response", e.message)
        }
    }
}
