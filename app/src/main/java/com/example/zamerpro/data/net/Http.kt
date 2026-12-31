package com.example.zamerpro.data.net

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/** Ошибка с текстом, который можно показать пользователю. */
class ApiException(message: String, val status: Int = 0) : Exception(message)

/** Тело запроса. [length] < 0, если размер заранее неизвестен. */
class Body(val contentType: String, val length: Long, val open: () -> InputStream) {
    companion object {
        fun json(json: JsonObject): Body {
            val bytes = json.toString().toByteArray()
            return Body("application/json; charset=utf-8", bytes.size.toLong()) { bytes.inputStream() }
        }
    }
}

class Http(private val baseUrl: String) {

    suspend fun text(method: String, path: String, token: String? = null, body: Body? = null): String =
        execute(method, path, token, body) { stream -> stream.bufferedReader().readText() }

    suspend fun <T> execute(
        method: String,
        path: String,
        token: String? = null,
        body: Body? = null,
        read: (InputStream) -> T,
    ): T = withContext(Dispatchers.IO) {
        try {
            val connection = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", body.contentType)
                    // Без этого большое видео целиком копилось бы в памяти
                    if (body.length >= 0) connection.setFixedLengthStreamingMode(body.length)
                    else connection.setChunkedStreamingMode(0)
                    connection.outputStream.use { output -> body.open().use { it.copyTo(output) } }
                }
                val status = connection.responseCode
                if (status !in 200..299) {
                    val text = connection.errorStream?.bufferedReader()?.use { it.readText() }
                    val message = runCatching {
                        JsonParser.parseString(text).asJsonObject.get("error").asString
                    }.getOrDefault("Ошибка сервера ($status)")
                    throw ApiException(message, status)
                }
                connection.inputStream.use(read)
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            throw ApiException("Нет связи с сервером")
        }
    }

    private companion object {
        const val TIMEOUT_MS = 30_000
    }
}
