package com.zamerpro.server

import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Участники объектов, приглашения и переписка. Данные в памяти, файлы на диске.
 *
 * Правила доступа:
 * - объект видят только участники, для остальных его не существует;
 * - приглашает и удаляет участников только создатель объекта;
 * - общий чат виден всем участникам, включая историю до их приглашения;
 * - личное сообщение видят только отправитель и получатель (создатель объекта — нет).
 */
class ChatService(
    private val mediaDir: File,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private class SiteState(var site: Site) {
        val members = LinkedHashMap<String, String>() // id пользователя -> телефон
        val invites = HashMap<String, String>() // телефон -> id пригласившего
        val messages = ArrayList<Message>()
        val files = HashMap<String, StoredFile>()
        val sentByClientId = HashMap<String, Message>()
    }

    private class StoredFile(
        val attachment: Attachment,
        val uploaderId: String,
        val file: File,
        var message: Message? = null,
    )

    private val sites = HashMap<String, SiteState>()
    private val names = HashMap<String, String>() // id пользователя -> имя
    private var lastSeq = 0L

    @Synchronized
    fun setName(user: User, name: String) {
        names[user.id] = name.checked("Имя", MAX_NAME)
    }

    @Synchronized
    fun createSite(user: User, name: String): Site {
        val site = Site(newId(), name.checked("Название", MAX_NAME), user.id)
        sites[site.id] = SiteState(site).also { it.members[user.id] = user.phone }
        return site
    }

    @Synchronized
    fun sitesOf(user: User): List<Site> =
        sites.values.filter { user.id in it.members }.map { it.site }.sortedBy { it.name }

    @Synchronized
    fun deleteSite(user: User, siteId: String) {
        remove(ownedState(user, siteId))
    }

    @Synchronized
    fun invite(user: User, siteId: String, phone: String) {
        val state = ownedState(user, siteId)
        if (!PHONE.matches(phone)) fail(ChatError.INVALID, "Неверный номер")
        if (phone in state.members.values) fail(ChatError.INVALID, "Уже участник")
        state.invites[phone] = user.id
    }

    @Synchronized
    fun invitesFor(user: User): List<Invite> = sites.values.mapNotNull { state ->
        state.invites[user.phone]?.let { inviter ->
            Invite(state.site.id, state.site.name, names[inviter] ?: state.members[inviter].orEmpty())
        }
    }

    @Synchronized
    fun answerInvite(user: User, siteId: String, accept: Boolean) {
        val state = sites[siteId]
        if (state?.invites?.remove(user.phone) == null) {
            fail(ChatError.NOT_FOUND, "Приглашение не найдено")
        }
        if (accept) state.members[user.id] = user.phone
    }

    @Synchronized
    fun members(user: User, siteId: String): List<Member> {
        val state = memberState(user, siteId)
        return state.members.map { (id, phone) ->
            Member(id, phone, names[id].orEmpty(), id == state.site.ownerId)
        }
    }

    /** Создатель удаляет участника, или участник выходит сам. */
    @Synchronized
    fun removeMember(user: User, siteId: String, memberId: String) {
        val state = memberState(user, siteId)
        if (memberId != user.id && state.site.ownerId != user.id) {
            fail(ChatError.FORBIDDEN, "Удалять участников может только создатель")
        }
        if (memberId == state.site.ownerId) {
            fail(ChatError.INVALID, "Создатель не может выйти, можно только удалить объект")
        }
        if (state.members.remove(memberId) == null) fail(ChatError.NOT_FOUND, "Участник не найден")
    }

    /** [clientId] создаёт приложение: повтор запроса при плохой связи не даст дубль. */
    @Synchronized
    fun send(
        user: User,
        siteId: String,
        clientId: String,
        recipientId: String?,
        text: String,
        attachmentIds: List<String> = emptyList(),
    ): Message {
        val state = memberState(user, siteId)
        if (clientId.isBlank() || clientId.length > MAX_NAME) fail(ChatError.INVALID, "Нет clientId")
        state.sentByClientId["${user.id}/$clientId"]?.let { return it }

        if (recipientId != null) checkPeer(state, user, recipientId)
        val body = text.trim()
        if (body.length > MAX_TEXT) fail(ChatError.TOO_LARGE, "Слишком длинный текст")
        if (body.isEmpty() && attachmentIds.isEmpty()) fail(ChatError.INVALID, "Пустое сообщение")
        if (attachmentIds.size > MAX_ATTACHMENTS) fail(ChatError.TOO_MANY, "Слишком много файлов")

        val files = attachmentIds.distinct().map { id ->
            state.files[id]?.takeIf { it.uploaderId == user.id && it.message == null }
                ?: fail(ChatError.NOT_FOUND, "Файл не найден")
        }
        val message = Message(
            ++lastSeq, user.id, recipientId, body, files.map { it.attachment }, now(),
        )
        files.forEach { it.message = message }
        state.messages.add(message)
        state.sentByClientId["${user.id}/$clientId"] = message
        return message
    }

    /**
     * Общий чат ([peerId] == null) или личный с участником [peerId], по возрастанию seq.
     * [after] — догрузить новые; [before] — пролистать старые; без них — последние.
     */
    @Synchronized
    fun messages(
        user: User,
        siteId: String,
        peerId: String?,
        after: Long? = null,
        before: Long? = null,
        limit: Int = PAGE,
    ): List<Message> {
        val state = memberState(user, siteId)
        val chat = state.messages.filter { message ->
            if (peerId == null) {
                message.recipientId == null
            } else {
                (message.senderId == user.id && message.recipientId == peerId) ||
                    (message.senderId == peerId && message.recipientId == user.id)
            }
        }
        val size = limit.coerceIn(1, PAGE)
        return if (after != null) {
            chat.filter { it.seq > after }.take(size)
        } else {
            chat.filter { before == null || it.seq < before }.takeLast(size)
        }
    }

    /** Сохраняет файл. Вызывается без общей блокировки, чтобы загрузка видео не тормозила чат. */
    fun upload(user: User, siteId: String, type: MediaType, input: InputStream): Attachment {
        synchronized(this) { checkUploadAllowed(user, siteId) }
        val id = newId()
        mediaDir.mkdirs()
        val file = File(mediaDir, "$id.${type.extension}")
        try {
            val size = copyLimited(input, file, type)
            synchronized(this) {
                val state = checkUploadAllowed(user, siteId)
                val attachment = Attachment(id, type, size)
                state.files[id] = StoredFile(attachment, user.id, file)
                return attachment
            }
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
    }

    @Synchronized
    fun download(user: User, siteId: String, attachmentId: String): File {
        val state = memberState(user, siteId)
        val stored = state.files[attachmentId]
        val message = stored?.message
        val visible = stored != null && (
            stored.uploaderId == user.id ||
                message != null && (message.recipientId == null || message.recipientId == user.id)
            )
        if (stored == null || !visible) fail(ChatError.NOT_FOUND, "Файл не найден")
        return stored.file
    }

    /** При удалении аккаунта: свои объекты удаляются, из чужих пользователь выходит. */
    @Synchronized
    fun deleteUser(user: User) {
        sites.values.filter { it.site.ownerId == user.id }.forEach(::remove)
        sites.values.forEach {
            it.members.remove(user.id)
            it.invites.remove(user.phone)
        }
        names.remove(user.id)
    }

    private fun checkUploadAllowed(user: User, siteId: String): SiteState {
        val state = memberState(user, siteId)
        val unsent = state.files.values.count { it.uploaderId == user.id && it.message == null }
        if (unsent >= MAX_ATTACHMENTS * 2) fail(ChatError.TOO_MANY, "Слишком много неотправленных файлов")
        return state
    }

    private fun copyLimited(input: InputStream, file: File, type: MediaType): Long {
        val head = input.readNBytes(HEAD_BYTES)
        if (!type.matches(head)) fail(ChatError.INVALID, "Файл не соответствует типу")
        var size = head.size.toLong()
        file.outputStream().use { output ->
            output.write(head)
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                size += read
                if (size > type.maxBytes) fail(ChatError.TOO_LARGE, "Файл слишком большой")
                output.write(buffer, 0, read)
            }
        }
        return size
    }

    private fun remove(state: SiteState) {
        state.files.values.forEach { it.file.delete() }
        sites.remove(state.site.id)
    }

    private fun memberState(user: User, siteId: String): SiteState =
        sites[siteId]?.takeIf { user.id in it.members } ?: fail(ChatError.NOT_FOUND, "Объект не найден")

    private fun ownedState(user: User, siteId: String): SiteState =
        memberState(user, siteId).also {
            if (it.site.ownerId != user.id) fail(ChatError.FORBIDDEN, "Это может только создатель объекта")
        }

    private fun checkPeer(state: SiteState, user: User, peerId: String) {
        if (peerId == user.id) fail(ChatError.INVALID, "Нельзя написать самому себе")
        if (peerId !in state.members) fail(ChatError.NOT_FOUND, "Участник не найден")
    }

    private fun String.checked(field: String, max: Int): String {
        val value = trim()
        if (value.isEmpty() || value.length > max) {
            fail(ChatError.INVALID, "$field: от 1 до $max символов")
        }
        return value
    }

    private fun fail(error: ChatError, message: String): Nothing = throw ChatException(error, message)

    private fun newId() = UUID.randomUUID().toString()

    private companion object {
        val PHONE = Regex("""\+79\d{9}""")
        const val MAX_NAME = 100
        const val MAX_TEXT = 4000
        const val MAX_ATTACHMENTS = 10
        const val PAGE = 50
        const val HEAD_BYTES = 12
    }
}
