package com.zamerpro.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthServiceTest {
    private val phone = "+79123456789"
    private var time = 0L
    private var sent = 0
    private val db = testDatabase()
    private val auth = AuthService(db, sms = { _, _ -> sent++ }, now = { time }, newCode = { "123456" })

    private fun login(): String {
        auth.requestCode(phone)
        return (auth.verify(phone, "123456") as VerifyResult.Success).token
    }

    @Test
    fun `correct code opens a session and works only once`() {
        val token = login()

        assertEquals(phone, auth.phoneFor(token))
        assertEquals(VerifyResult.Expired, auth.verify(phone, "123456"))
    }

    @Test
    fun `code expires`() {
        auth.requestCode(phone)
        time += 5 * 60_000L

        assertEquals(VerifyResult.Expired, auth.verify(phone, "123456"))
    }

    @Test
    fun `attempts are limited even for the right code`() {
        auth.requestCode(phone)
        repeat(5) { assertEquals(VerifyResult.WrongCode, auth.verify(phone, "000000")) }

        assertEquals(VerifyResult.TooManyAttempts, auth.verify(phone, "123456"))
    }

    @Test
    fun `sms is limited per minute and per hour`() {
        assertTrue(auth.requestCode(phone) is CodeResult.Sent)
        assertEquals(CodeResult.TooSoon(60), auth.requestCode(phone))

        repeat(4) {
            time += 60_000
            assertTrue(auth.requestCode(phone) is CodeResult.Sent)
        }
        time += 60_000
        assertTrue(auth.requestCode(phone) is CodeResult.TooSoon)
        assertEquals(5, sent)
    }

    @Test
    fun `foreign number gets no sms`() {
        assertEquals(CodeResult.InvalidPhone, auth.requestCode("+19123456789"))
        assertEquals(0, sent)
    }

    @Test
    fun `logout and account deletion close sessions`() {
        val first = login()
        time += 60_000
        val second = login()

        auth.logout(first)
        assertNull(auth.phoneFor(first))

        assertTrue(auth.deleteAccount(second))
        assertNull(auth.phoneFor(second))
    }
}
