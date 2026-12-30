package com.example.zamerpro.data.chat

import com.example.zamerpro.data.net.Body
import com.example.zamerpro.data.net.Http
import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.net.URLEncoder

interface ChatApi {
    suspend fun setName(token: String, name: String): Result<Unit>
    suspend fun sites(token: String): Result<List<Site>>
    suspend fun createSite(token: String, name: String): Result<Site>
    suspend fun deleteSite(token: String, siteId: String): Result<Unit>
    suspend fun invites(token: String): Result<List<Invite>>
    suspend fun invite(token: String, siteId: String, phone: String): Result<Unit>
    suspend fun answerInvite(token: String, siteId: String, accept: Boolean): Result<Unit>
    suspend fun members(token: String, siteId: String): Result<List<Member>>
    suspend fun removeMember(token: String, siteId: String, userId: String): Result<Unit>
    suspend fun messages(
        token: String,
        siteId: String,
        peerId: String?,
        after: Long? = null,
        before: Long? = null,
    ): Result<List<Message>>
    suspend fun send(
        token: String,
        siteId: String,
        clientId: String,
        recipientId: String?,
        text: String,
        attachmentIds: List<String>,
    ): Result<Message>
    suspend fun upload(token: String, siteId: String, file: OutgoingFile): Result<Attachment>
    suspend fun download(token: String, siteId: String, fileId: String, target: File): Result<Unit>
}

/** JSON разбирается вручную, чтобы минификация релиза не переименовала поля. */
class HttpChatApi(private val http: Http) : ChatApi {

    override suspend fun setName(token: String, name: String): Result<Unit> = safeCall {
        http.text("PUT", "/me", token, json("name" to name))
        Unit
    }

    override suspend fun sites(token: String): Result<List<Site>> = safeCall {
        array(http.text("GET", "/sites", token)).map { it.toSite() }
    }

    override suspend fun createSite(token: String, name: String): Result<Site> = safeCall {
        obj(http.text("POST", "/sites", token, json("name" to name))).toSite()
    }

    override suspend fun deleteSite(token: String, siteId: String): Result<Unit> = safeCall {
        http.text("DELETE", "/sites/$siteId", token)
        Unit
    }

    override suspend fun invites(token: String): Result<List<Invite>> = safeCall {
        array(http.text("GET", "/invites", token)).map {
            Invite(it.string("siteId"), it.string("siteName"), it.string("invitedBy"))
        }
    }

    override suspend fun invite(token: String, siteId: String, phone: String): Result<Unit> = safeCall {
        http.text("POST", "/sites/$siteId/invites", token, json("phone" to phone))
        Unit
    }

    override suspend fun answerInvite(token: String, siteId: String, accept: Boolean): Result<Unit> =
        safeCall {
            val body = JsonObject().apply { addProperty("accept", accept) }
            http.text("POST", "/sites/$siteId/invites/answer", token, Body.json(body))
            Unit
        }

    override suspend fun members(token: String, siteId: String): Result<List<Member>> = safeCall {
        array(http.text("GET", "/sites/$siteId/members", token)).map {
            // Gson на сервере называет поле Boolean isOwner так же, как в классе
            Member(it.string("userId"), it.string("phone"), it.string("name"), it.get("isOwner").asBoolean)
        }
    }

    override suspend fun removeMember(token: String, siteId: String, userId: String): Result<Unit> =
        safeCall {
            http.text("DELETE", "/sites/$siteId/members/$userId", token)
            Unit
        }

    override suspend fun messages(
        token: String,
        siteId: String,
        peerId: String?,
        after: Long?,
        before: Long?,
    ): Result<List<Message>> = safeCall {
        val query = listOfNotNull(
            peerId?.let { "with=" + URLEncoder.encode(it, "UTF-8") },
            after?.let { "after=$it" },
            before?.let { "before=$it" },
        ).joinToString("&")
        array(http.text("GET", "/sites/$siteId/messages?$query", token)).map { it.toMessage() }
    }

    override suspend fun send(
        token: String,
        siteId: String,
        clientId: String,
        recipientId: String?,
        text: String,
        attachmentIds: List<String>,
    ): Result<Message> = safeCall {
        val body = JsonObject().apply {
            addProperty("clientId", clientId)
            recipientId?.let { addProperty("recipientId", it) }
            addProperty("text", text)
            add("attachmentIds", JsonArray().apply { attachmentIds.forEach(::add) })
        }
        obj(http.text("POST", "/sites/$siteId/messages", token, Body.json(body))).toMessage()
    }

    override suspend fun upload(token: String, siteId: String, file: OutgoingFile): Result<Attachment> =
        safeCall {
            val body = Body(file.mime, file.size, file.open)
            obj(http.text("POST", "/sites/$siteId/files", token, body)).toAttachment()
        }

    override suspend fun download(
        token: String,
        siteId: String,
        fileId: String,
        target: File,
    ): Result<Unit> = safeCall {
        http.execute("GET", "/sites/$siteId/files/$fileId", token) { input ->
            // Сначала во временный файл: оборванная загрузка не должна выглядеть как готовая
            target.parentFile?.mkdirs()
            val part = File(target.path + ".part")
            part.outputStream().use { input.copyTo(it) }
            check(part.renameTo(target)) { "Не удалось сохранить файл" }
        }
    }

    private fun json(vararg fields: Pair<String, String>) =
        Body.json(JsonObject().apply { fields.forEach { addProperty(it.first, it.second) } })

    private fun obj(text: String): JsonObject = JsonParser.parseString(text).asJsonObject

    private fun array(text: String): List<JsonObject> =
        JsonParser.parseString(text).asJsonArray.map { it.asJsonObject }

    private fun JsonObject.string(name: String): String = get(name).asString

    private fun JsonObject.toSite() = Site(string("id"), string("name"), string("ownerId"))

    private fun JsonObject.toAttachment() =
        Attachment(string("id"), string("type"), get("size").asLong)

    private fun JsonObject.toMessage() = Message(
        seq = get("seq").asLong,
        senderId = string("senderId"),
        // Gson пропускает поля со значением null
        recipientId = get("recipientId")?.takeUnless { it.isJsonNull }?.asString,
        text = string("text"),
        attachments = getAsJsonArray("attachments").map { it.asJsonObject.toAttachment() },
        sentAt = get("sentAt").asLong,
    )
}
