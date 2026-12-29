package com.example.zamerpro.domain.auth

/** Чем пользователь входит в приложение: телефоном или почтой. */
sealed interface Contact {
    /** Российский мобильный номер в виде +79XXXXXXXXX. */
    data class Phone(val number: String) : Contact

    data class Email(val address: String) : Contact

    companion object {
        private val phoneChars = Regex("""\+?[\d\s()\-]+""")
        private val email = Regex("""[^\s@]+@[^\s@.]+(\.[^\s@.]+)+""")

        /** Разбирает ввод пользователя. Возвращает null, если это не номер и не почта. */
        fun parse(input: String): Contact? {
            val text = input.trim()
            if (email.matches(text)) return Email(text.lowercase())
            if (!phoneChars.matches(text)) return null

            val digits = text.filter { it.isDigit() }
            val national = when {
                text.startsWith("+") -> digits.takeIf { it.length == 11 && it.startsWith("7") }?.drop(1)
                digits.length == 11 && (digits.startsWith("7") || digits.startsWith("8")) -> digits.drop(1)
                digits.length == 10 -> digits
                else -> null
            }
            return national?.takeIf { it.startsWith("9") }?.let { Phone("+7$it") }
        }
    }
}
