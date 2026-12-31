package com.example.zamerpro.testutil

import com.example.zamerpro.data.auth.Session
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.Attachment
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.Invite
import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.chat.Message
import com.example.zamerpro.data.chat.OutgoingFile
import com.example.zamerpro.data.chat.Site
import com.example.zamerpro.data.chat.SiteLinkStore
import com.example.zamerpro.data.net.ApiException
import com.example.zamerpro.di.Result
import java.io.File

class FakeSessionStore(
    var session: Session? = Session("+79000000001", "token"),
) : SessionStore {
    override fun load() = session
    override fun save(session: Session) {
        this.session = session
    }
    override fun clear() {
        session = null
    }
}

class FakeSiteLinkStore : SiteLinkStore {
    val links = HashMap<String, String>()
    override fun siteFor(phone: String, houseId: String) = links["$phone/$houseId"]
    override fun link(phone: String, houseId: String, siteId: String) {
        links["$phone/$houseId"] = siteId
    }
}

class FakeChatApi : ChatApi {
    /** Если задана, все запросы завершаются этой ошибкой. */
    var failure: ApiException? = null
    val sites = mutableListOf<Site>()
    val members = mutableListOf<Member>()
    val invited = mutableListOf<String>()
    val history = mutableListOf<Message>()
    val clientIds = mutableListOf<String>()
    var sendFailure: ApiException? = null
    var sentAttachments = emptyList<String>()
    var uploads = 0

    fun receive(senderId: String, text: String, recipientId: String? = null): Message =
        Message(history.size + 1L, senderId, recipientId, text, emptyList(), 0).also(history::add)

    private fun <T> reply(block: () -> T): Result<T> =
        failure?.let { Result.Error(it) } ?: Result.Success(block())

    override suspend fun setName(token: String, name: String) = reply { }
    override suspend fun sites(token: String) = reply { sites.toList() }
    override suspend fun createSite(token: String, name: String) = reply {
        Site("site${sites.size + 1}", name, "me").also(sites::add)
    }
    override suspend fun deleteSite(token: String, siteId: String) = reply {
        sites.removeAll { it.id == siteId }
        Unit
    }
    override suspend fun invites(token: String) = reply { emptyList<Invite>() }
    override suspend fun invite(token: String, siteId: String, phone: String) = reply {
        invited.add(phone)
        Unit
    }
    override suspend fun answerInvite(token: String, siteId: String, accept: Boolean) = reply { }
    override suspend fun members(token: String, siteId: String) = reply { members.toList() }
    override suspend fun removeMember(token: String, siteId: String, userId: String) = reply {
        members.removeAll { it.userId == userId }
        Unit
    }
    override suspend fun messages(
        token: String,
        siteId: String,
        peerId: String?,
        after: Long?,
        before: Long?,
    ): Result<List<Message>> = reply {
        history.filter { (after == null || it.seq > after) && (before == null || it.seq < before) }
    }
    override suspend fun send(
        token: String,
        siteId: String,
        clientId: String,
        recipientId: String?,
        text: String,
        attachmentIds: List<String>,
    ): Result<Message> {
        clientIds.add(clientId)
        sendFailure?.let { return Result.Error(it) }
        return reply {
            sentAttachments = attachmentIds
            receive("me", text, recipientId)
        }
    }
    override suspend fun upload(token: String, siteId: String, file: OutgoingFile) =
        reply {
            uploads++
            Attachment("file", "JPEG", file.size)
        }
    override suspend fun download(token: String, siteId: String, fileId: String, target: File) = reply { }
}
