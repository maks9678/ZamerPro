package com.example.zamerpro.data.auth

import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Ошибка с текстом, который можно показать пользователю. */
class AuthException(message: String, val status: Int = 0) : Exception(message)

interface AuthApi {
    suspend fun requestCode(phone: String): Result<Unit>
    /** Возвращает токен сессии. */
    suspend fun verify(phone: String, code: String): Result<String>
    suspend fun logout(token: String): Result<Unit>
    suspend fun deleteAccount(token: String): Result<Unit>
}

class HttpAuthApi(private val baseUrl: String) : AuthApi {

    override suspend fun requestCode(phone: String): Result<Unit> = safeCall {
        request("POST", "/auth/code", JsonObject().apply { addProperty("phone", phone) })
        Unit
    }

    override suspend fun verify(phone: String, code: String): Result<String> = safeCall {
        val body = JsonObject().apply {
            addProperty("phone", phone)
            addProperty("code", code)
        }
        val response = request("POST", "/auth/verify", body)
        JsonParser.parseString(response).asJsonObject.get("token").asString
    }

    override suspend fun logout(token: String): Result<Unit> = safeCall {
        request("POST", "/auth/logout", token = token)
        Unit
    }

    override suspend fun deleteAccount(token: String): Result<Unit> = safeCall {
        request("DELETE", "/me", token = token)
        Unit
    }

    private suspend fun request(
        method: String,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
    ): String = withContext(Dispatchers.IO) {
        try {
            val connection = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val status = connection.responseCode
                if (status in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    val text = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    val message = runCatching {
                        JsonParser.parseString(text).asJsonObject.get("error").asString
                    }.getOrDefault("Ошибка сервера ($status)")
                    throw AuthException(message, status)
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            throw AuthException("Нет связи с сервером")
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
