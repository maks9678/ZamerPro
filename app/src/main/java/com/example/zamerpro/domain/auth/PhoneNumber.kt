package com.example.zamerpro.domain.auth

object PhoneNumber {
    private val allowed = Regex("""\+?[\d\s()\-]+""")

    /** Приводит российский мобильный номер к виду +79XXXXXXXXX. Иначе возвращает null. */
    fun normalize(input: String): String? {
        val text = input.trim()
        if (!allowed.matches(text)) return null

        val digits = text.filter { it.isDigit() }
        val national = when {
            text.startsWith("+") -> digits.takeIf { it.length == 11 && it.startsWith("7") }?.drop(1)
            digits.length == 11 && (digits.startsWith("7") || digits.startsWith("8")) -> digits.drop(1)
            digits.length == 10 -> digits
            else -> null
        }
        return national?.takeIf { it.startsWith("9") }?.let { "+7$it" }
    }
}
