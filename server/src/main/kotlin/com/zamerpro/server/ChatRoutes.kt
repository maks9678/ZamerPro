package com.zamerpro.server

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.contentType
import io.ktor.server.request.receive
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.respond
import io.ktor.server.response.respondFile
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class NameRequest(val name: String?)
data class InviteRequest(val phone: String?)
data class AnswerRequest(val accept: Boolean?)
data class MessageRequest(
    val clientId: String?,
    val recipientId: String?,
    val text: String?,
    val attachmentIds: List<String>?,
)

fun Route.chatRoutes(auth: AuthService, chat: ChatService) {
    put("/me") {
        call.authorized(auth) { user ->
            chat.setName(user, receive<NameRequest>().name.orEmpty())
            respond(HttpStatusCode.NoContent)
        }
    }

    get("/invites") {
        call.authorized(auth) { user -> respond(chat.invitesFor(user)) }
    }

    route("/sites") {
        get {
            call.authorized(auth) { user -> respond(chat.sitesOf(user)) }
        }
        post {
            call.authorized(auth) { user ->
                respond(chat.createSite(user, receive<NameRequest>().name.orEmpty()))
            }
        }

        route("/{siteId}") {
            delete {
                call.authorized(auth) { user ->
                    chat.deleteSite(user, path("siteId"))
                    respond(HttpStatusCode.NoContent)
                }
            }
            post("/invites") {
                call.authorized(auth) { user ->
                    chat.invite(user, path("siteId"), receive<InviteRequest>().phone.orEmpty())
                    respond(HttpStatusCode.NoContent)
                }
            }
            post("/invites/answer") {
                call.authorized(auth) { user ->
                    chat.answerInvite(user, path("siteId"), receive<AnswerRequest>().accept == true)
                    respond(HttpStatusCode.NoContent)
                }
            }
            get("/members") {
                call.authorized(auth) { user -> respond(chat.members(user, path("siteId"))) }
            }
            delete("/members/{userId}") {
                call.authorized(auth) { user ->
                    chat.removeMember(user, path("siteId"), path("userId"))
                    respond(HttpStatusCode.NoContent)
                }
            }
            get("/messages") {
                call.authorized(auth) { user ->
                    val query = request.queryParameters
                    respond(
                        chat.messages(
                            user,
                            path("siteId"),
                            peerId = query["with"],
                            after = query["after"]?.toLongOrNull(),
                            before = query["before"]?.toLongOrNull(),
                        )
                    )
                }
            }
            post("/messages") {
                call.authorized(auth) { user ->
                    val body = receive<MessageRequest>()
                    respond(
                        chat.send(
                            user,
                            path("siteId"),
                            body.clientId.orEmpty(),
                            body.recipientId,
                            body.text.orEmpty(),
                            body.attachmentIds.orEmpty(),
                        )
                    )
                }
            }
            post("/files") {
                call.authorized(auth) { user ->
                    val mime = request.contentType().withoutParameters().toString()
                    val type = MediaType.entries.find { it.mime == mime }
                        ?: throw ChatException(ChatError.INVALID, "Поддерживаются JPEG, PNG и MP4")
                    val channel = receiveChannel()
                    val attachment = withContext(Dispatchers.IO) {
                        chat.upload(user, path("siteId"), type, channel.toInputStream())
                    }
                    respond(attachment)
                }
            }
            get("/files/{fileId}") {
                call.authorized(auth) { user ->
                    respondFile(chat.download(user, path("siteId"), path("fileId")))
                }
            }
        }
    }
}

private suspend fun ApplicationCall.authorized(
    auth: AuthService,
    block: suspend ApplicationCall.(User) -> Unit,
) {
    val user = bearerToken()?.let(auth::userFor)
        ?: return error(HttpStatusCode.Unauthorized, "Войдите заново")
    try {
        block(user)
    } catch (e: ChatException) {
        val status = when (e.error) {
            ChatError.NOT_FOUND -> HttpStatusCode.NotFound
            ChatError.FORBIDDEN -> HttpStatusCode.Forbidden
            ChatError.INVALID -> HttpStatusCode.BadRequest
            ChatError.TOO_LARGE -> HttpStatusCode.PayloadTooLarge
            ChatError.TOO_MANY -> HttpStatusCode.TooManyRequests
        }
        error(status, e.message.orEmpty())
    }
}

private fun ApplicationCall.path(name: String): String = parameters[name].orEmpty()
