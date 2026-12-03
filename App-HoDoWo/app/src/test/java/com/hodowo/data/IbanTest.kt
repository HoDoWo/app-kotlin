package com.hodowo.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The IBAN check of the payout form: the same rules as the backend (ISO 13616, mod-97). */
class IbanTest {

    @Test
    fun validIbansPass() {
        listOf(
            "ES91 2100 0418 4502 0005 1332",
            "IT60X0542811101000000123456",
            "DE89 3704 0044 0532 0130 00",
            "fr14 2004 1010 0505 0001 3m02 606"
        ).forEach { assertNull(it, ibanProblem(it)) }
    }

    @Test
    fun invalidIbansSayWhy() {
        assertEquals("checksum", ibanProblem("ES91 2100 0418 4502 0005 1333"))
        assertEquals("length", ibanProblem("ES91 2100 0418 4502 0005 133"))
        assertEquals("country", ibanProblem("XX91 2100 0418 4502 0005 1332"))
        assertEquals("format", ibanProblem("hello"))
    }

    @Test
    fun theIbanIsShownInGroupsOfFour() {
        assertEquals("ES91 2100 0418 4502 0005 1332", formatIban("es9121000418450200051332"))
    }

    @Test
    fun aRefusedIbanKeepsTheFieldAndTheReason() {
        val error = RemotePayoutsService.refusal("""{"detail": {"field": "iban", "reason": "checksum"}}""")

        assertTrue(error is PayoutMethodException)
        assertEquals("checksum", (error as PayoutMethodException).reason)
    }

    @Test
    fun theBalanceIsRead() {
        val balance = RemotePayoutsService.parseBalance(
            JSONObject(
                """
                {"available_cents": 12000, "pending_cents": 4500, "withdrawn_cents": 0, "min_withdrawal_cents": 100,
                 "method": {"holder": "Marc", "iban_masked": "ES91 **** **** **** **** 1332", "iban_last4": "1332",
                            "country": "ES", "status": "verified"},
                 "payouts": [{"payout_id": "p1", "amount_cents": 500, "iban_last4": "1332", "status": "paid",
                              "created_at": 5}]}
                """.trimIndent()
            )
        )

        assertEquals(12000, balance.availableCents)
        assertEquals("ES91 **** **** **** **** 1332", balance.method?.ibanMasked)
        assertEquals(500, balance.payouts.single().amountCents)
    }

    @Test
    fun noMethodYet() {
        assertNull(RemotePayoutsService.parseBalance(JSONObject("""{"method": null}""")).method)
    }
}
