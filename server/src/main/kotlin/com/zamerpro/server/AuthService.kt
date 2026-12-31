package com.zamerpro.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

fun interface SmsSender {
    fun send(phone: String, code: String)
}

data class User(val id: String, val phone: String)

sealed interface CodeResult {
    data class Sent(val retryAfterSeconds: Long) : CodeResult
    data class TooSoon(val retryAfterSeconds: Long) : CodeResult
    data object InvalidPhone : CodeResult
}

sealed interface VerifyResult {
    data class Success(val token: String, val phone: String) : VerifyResult
    data object WrongCode : VerifyResult
    data object Expired : VerifyResult
    data object TooManyAttempts : VerifyResult
}

/**
 * Одноразовые коды и сессии. Пользователи и сессии в базе, коды и лимиты SMS в памяти:
 * они живут минуты, после перезапуска код просто запрашивают заново.
 * Код живёт 5 минут и даёт 5 попыток; повторный запрос — не чаще раза в минуту
 * и не больше 5 раз в час на номер.
 */
class AuthService(
    private val db: Database,
    private val sms: SmsSender,
    private val now: () -> Long = System::currentTimeMillis,
    private val newCode: () -> String = { "%06d".format(random.nextInt(1_000_000)) },
) {
    private class Pending(val code: String, val expiresAt: Long, var attempts: Int = 0)

    private val pending = HashMap<String, Pending>()
    private val sentAt = HashMap<String, List<Long>>()

    @Synchronized
    fun requestCode(phone: String): CodeResult {
        if (!PHONE.matches(phone)) return CodeResult.InvalidPhone
        val time = now()
        val recent = sentAt[phone].orEmpty().filter { time - it < HOUR }
        val waitMinute = recent.lastOrNull()?.let { it + RESEND_DELAY - time } ?: 0
        val waitHour = if (recent.size >= CODES_PER_HOUR) recent.first() + HOUR - time else 0
        val wait = maxOf(waitMinute, waitHour)
        if (wait > 0) return CodeResult.TooSoon((wait + 999) / 1000)

        val code = newCode()
        sms.send(phone, code)
        pending[phone] = Pending(code, time + CODE_TTL)
        sentAt[phone] = recent + time
        return CodeResult.Sent(RESEND_DELAY / 1000)
    }

    @Synchronized
    fun verify(phone: String, code: String): VerifyResult {
        val entry = pending[phone] ?: return VerifyResult.Expired
        if (now() >= entry.expiresAt) {
            pending.remove(phone)
            return VerifyResult.Expired
        }
        if (entry.attempts >= MAX_ATTEMPTS) return VerifyResult.TooManyAttempts
        entry.attempts++
        if (entry.code != code) return VerifyResult.WrongCode

        pending.remove(phone)
        val bytes = ByteArray(32).also(random::nextBytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        db.transaction {
            val userId = query("SELECT id FROM users WHERE phone = ?", phone) { it.getString(1) }
                .firstOrNull()
                ?: UUID.randomUUID().toString()
                    .also { update("INSERT INTO users (id, phone) VALUES (?, ?)", it, phone) }
            update("INSERT INTO sessions (token_hash, user_id) VALUES (?, ?)", hash(token), userId)
        }
        return VerifyResult.Success(token, phone)
    }

    fun userFor(token: String): User? = db.transaction {
        query(
            "SELECT u.id, u.phone FROM sessions s JOIN users u ON u.id = s.user_id WHERE s.token_hash = ?",
            hash(token),
        ) { User(it.getString(1), it.getString(2)) }.firstOrNull()
    }

    fun phoneFor(token: String): String? = userFor(token)?.phone

    fun logout(token: String) {
        db.transaction { update("DELETE FROM sessions WHERE token_hash = ?", hash(token)) }
    }

    fun deleteAccount(token: String): Boolean {
        val user = userFor(token) ?: return false
        db.transaction { update("DELETE FROM users WHERE id = ?", user.id) } // сессии уходят каскадом
        return true
    }

    private fun hash(token: String): String =
        Base64.getEncoder().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
        )

    private companion object {
        val random = SecureRandom()
        val PHONE = Regex("""\+79\d{9}""")
        const val CODE_TTL = 5 * 60_000L
        const val RESEND_DELAY = 60_000L
        const val HOUR = 60 * 60_000L
        const val CODES_PER_HOUR = 5
        const val MAX_ATTEMPTS = 5
    }
}
