package com.example.zamerpro.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumberTest {
    @Test
    fun `common phone formats are normalized`() {
        listOf("+7 (912) 345-67-89", "8 912 345 67 89", "79123456789", "9123456789").forEach {
            assertEquals(it, "+79123456789", PhoneNumber.normalize(it))
        }
    }

    @Test
    fun `foreign, short and malformed input is rejected`() {
        listOf("", "12345", "+1 912 345 67 89", "+7 701 123 45 67", "abc 9123456789")
            .forEach { assertNull(it, PhoneNumber.normalize(it)) }
    }
}
