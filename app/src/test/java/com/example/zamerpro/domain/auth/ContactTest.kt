package com.example.zamerpro.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactTest {
    @Test
    fun `common phone formats are normalized`() {
        listOf("+7 (912) 345-67-89", "8 912 345 67 89", "79123456789", "9123456789").forEach {
            assertEquals(it, Contact.Phone("+79123456789"), Contact.parse(it))
        }
    }

    @Test
    fun `email is trimmed and lowercased`() {
        assertEquals(Contact.Email("user@mail.ru"), Contact.parse("  User@Mail.ru "))
    }

    @Test
    fun `foreign, short and malformed input is rejected`() {
        listOf("", "12345", "+1 912 345 67 89", "+7 701 123 45 67", "user@", "user@mail", "abc 9123456789")
            .forEach { assertNull(it, Contact.parse(it)) }
    }
}
