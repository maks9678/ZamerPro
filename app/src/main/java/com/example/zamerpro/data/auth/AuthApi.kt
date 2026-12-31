package com.example.zamerpro.data.auth

import com.example.zamerpro.data.net.Body
import com.example.zamerpro.data.net.Http
import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import com.google.gson.JsonObject
import com.google.gson.JsonParser

interface AuthApi {
    suspend fun requestCode(phone: String): Result<Unit>
    /** Возвращает токен сессии. */
    suspend fun verify(phone: String, code: String): Result<String>
    suspend fun logout(token: String): Result<Unit>
    suspend fun deleteAccount(token: String): Result<Unit>
}

class HttpAuthApi(private val http: Http) : AuthApi {

    override suspend fun requestCode(phone: String): Result<Unit> = safeCall {
        http.text("POST", "/auth/code", body = Body.json(JsonObject().apply { addProperty("phone", phone) }))
        Unit
    }

    override suspend fun verify(phone: String, code: String): Result<String> = safeCall {
        val body = JsonObject().apply {
            addProperty("phone", phone)
            addProperty("code", code)
        }
        val response = http.text("POST", "/auth/verify", body = Body.json(body))
        JsonParser.parseString(response).asJsonObject.get("token").asString
    }

    override suspend fun logout(token: String): Result<Unit> = safeCall {
        http.text("POST", "/auth/logout", token)
        Unit
    }

    override suspend fun deleteAccount(token: String): Result<Unit> = safeCall {
        http.text("DELETE", "/me", token)
        Unit
    }
}
