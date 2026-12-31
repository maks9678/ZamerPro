package com.zamerpro.server

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.gson.gson
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import java.io.File

// Поля nullable: Gson не проверяет, что они пришли в запросе
data class CodeRequest(val phone: String?)
data class VerifyRequest(val phone: String?, val code: String?)

fun main() {
    // Без DB_URL — встроенная H2 в файле, для разработки без установки PostgreSQL
    val pool = HikariDataSource(HikariConfig().apply {
        jdbcUrl = System.getenv("DB_URL")
            ?: "jdbc:h2:file:./data/zamerpro;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"
        username = System.getenv("DB_USER") ?: "sa"
        password = System.getenv("DB_PASSWORD") ?: ""
        maximumPoolSize = 10
    })
    val db = Database(pool).apply { migrate() }
    val auth = AuthService(db, sms = { phone, code -> println("DEV SMS $phone: код $code") })
    val chat = ChatService(db, File(System.getenv("MEDIA_DIR") ?: "data/media"))
    embeddedServer(
        Netty,
        port = System.getenv("PORT")?.toIntOrNull() ?: 8080,
        host = System.getenv("HOST") ?: "127.0.0.1",
    ) { module(auth, chat) }.start(wait = true)
}

fun Application.module(auth: AuthService, chat: ChatService) {
    install(ContentNegotiation) { gson() }

    routing {
        post("/auth/code") {
            val phone = call.receive<CodeRequest>().phone.orEmpty()
            when (val result = auth.requestCode(phone)) {
                is CodeResult.Sent ->
                    call.respond(mapOf("retryAfterSeconds" to result.retryAfterSeconds))
                is CodeResult.TooSoon -> call.respond(
                    HttpStatusCode.TooManyRequests,
                    mapOf("error" to "Повторить можно через ${result.retryAfterSeconds} с"),
                )
                CodeResult.InvalidPhone -> call.error(HttpStatusCode.BadRequest, "Неверный номер")
            }
        }

        post("/auth/verify") {
            val request = call.receive<VerifyRequest>()
            when (val result = auth.verify(request.phone.orEmpty(), request.code.orEmpty())) {
                is VerifyResult.Success ->
                    call.respond(mapOf("token" to result.token, "phone" to result.phone))
                VerifyResult.WrongCode -> call.error(HttpStatusCode.Unauthorized, "Неверный код")
                VerifyResult.Expired ->
                    call.error(HttpStatusCode.Gone, "Код устарел, запросите новый")
                VerifyResult.TooManyAttempts ->
                    call.error(HttpStatusCode.TooManyRequests, "Слишком много попыток, запросите новый код")
            }
        }

        post("/auth/logout") {
            call.bearerToken()?.let(auth::logout)
            call.respond(HttpStatusCode.NoContent)
        }

        delete("/me") {
            val token = call.bearerToken()
            val user = token?.let(auth::userFor)
            if (user != null) {
                chat.deleteUser(user)
                auth.deleteAccount(token)
                call.respond(HttpStatusCode.NoContent)
            } else {
                call.error(HttpStatusCode.Unauthorized, "Войдите заново")
            }
        }

        chatRoutes(auth, chat)
    }
}

internal fun ApplicationCall.bearerToken(): String? =
    request.headers["Authorization"]?.removePrefix("Bearer ")

internal suspend fun ApplicationCall.error(status: HttpStatusCode, message: String) =
    respond(status, mapOf("error" to message))
