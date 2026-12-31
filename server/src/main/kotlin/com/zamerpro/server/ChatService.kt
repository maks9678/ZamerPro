package com.zamerpro.server

import java.io.File
import java.io.InputStream
import java.sql.Connection
import java.util.UUID

/**
 * Участники объектов, приглашения и переписка. Данные в базе, файлы на диске.
 *
 * Правила доступа:
 * - объект видят только участники, для остальных его не существует;
 * - приглашает и удаляет участников только создатель объекта;
 * - общий чат виден всем участникам, включая историю до их приглашения;
 * - личное сообщение видят только отправитель и получатель (создатель объекта — нет).
 *
 * Все изменения внутри объекта сначала блокируют его строку. Поэтому seq сообщений растёт
 * в порядке их появления и догрузка по after ничего не пропускает.
 */
class ChatService(
    private val db: Database,
    private val mediaDir: File,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun setName(user: User, name: String) {
        val value = name.checked("Имя", MAX_NAME)
        db.transaction { update("UPDATE users SET name = ? WHERE id = ?", value, user.id) }
    }

    fun createSite(user: User, name: String): Site {
        val site = Site(newId(), name.checked("Название", MAX_NAME), user.id)
        db.transaction {
            update("INSERT INTO sites (id, name, owner_id) VALUES (?, ?, ?)", site.id, site.name, user.id)
            update("INSERT INTO members (site_id, user_id) VALUES (?, ?)", site.id, user.id)
        }
        return site
    }

    fun sitesOf(user: User): List<Site> = db.transaction {
        query(
            "SELECT s.id, s.name, s.owner_id FROM sites s JOIN members m ON m.site_id = s.id " +
                "WHERE m.user_id = ? ORDER BY s.name",
            user.id,
        ) { Site(it.getString(1), it.getString(2), it.getString(3)) }
    }

    fun deleteSite(user: User, siteId: String) {
        val files = db.transaction {
            requireOwner(user, siteId)
            removeSite(siteId)
        }
        files.forEach { it.delete() }
    }

    fun invite(user: User, siteId: String, phone: String) {
        db.transaction {
            requireOwner(user, siteId)
            if (!PHONE.matches(phone)) fail(ChatError.INVALID, "Неверный номер")
            val alreadyMember = query(
                "SELECT 1 FROM members m JOIN users u ON u.id = m.user_id WHERE m.site_id = ? AND u.phone = ?",
                siteId, phone,
            ) { true }.isNotEmpty()
            if (alreadyMember) fail(ChatError.INVALID, "Уже участник")
            update("DELETE FROM invites WHERE site_id = ? AND phone = ?", siteId, phone)
            update("INSERT INTO invites (site_id, phone, invited_by) VALUES (?, ?, ?)", siteId, phone, user.id)
        }
    }

    fun invitesFor(user: User): List<Invite> = db.transaction {
        query(
            "SELECT s.id, s.name, u.name, u.phone FROM invites i " +
                "JOIN sites s ON s.id = i.site_id JOIN users u ON u.id = i.invited_by " +
                "WHERE i.phone = ? ORDER BY s.name",
            user.phone,
        ) { Invite(it.getString(1), it.getString(2), it.getString(3).ifEmpty { it.getString(4) }) }
    }

    fun answerInvite(user: User, siteId: String, accept: Boolean) {
        db.transaction {
            lockSite(siteId)
            val removed = update("DELETE FROM invites WHERE site_id = ? AND phone = ?", siteId, user.phone)
            if (removed == 0) fail(ChatError.NOT_FOUND, "Приглашение не найдено")
            if (accept) update("INSERT INTO members (site_id, user_id) VALUES (?, ?)", siteId, user.id)
        }
    }

    fun members(user: User, siteId: String): List<Member> = db.transaction {
        val ownerId = requireMember(user, siteId)
        query(
            "SELECT u.id, u.phone, u.name FROM members m JOIN users u ON u.id = m.user_id " +
                "WHERE m.site_id = ? ORDER BY u.name, u.phone",
            siteId,
        ) { Member(it.getString(1), it.getString(2), it.getString(3), it.getString(1) == ownerId) }
    }

    /** Создатель удаляет участника, или участник выходит сам. */
    fun removeMember(user: User, siteId: String, memberId: String) {
        db.transaction {
            lockSite(siteId)
            val ownerId = requireMember(user, siteId)
            if (memberId != user.id && ownerId != user.id) {
                fail(ChatError.FORBIDDEN, "Удалять участников может только создатель")
            }
            if (memberId == ownerId) {
                fail(ChatError.INVALID, "Создатель не может выйти, можно только удалить объект")
            }
            val removed = update("DELETE FROM members WHERE site_id = ? AND user_id = ?", siteId, memberId)
            if (removed == 0) fail(ChatError.NOT_FOUND, "Участник не найден")
        }
    }

    /** [clientId] создаёт приложение: повтор запроса при плохой связи не даст дубль. */
    fun send(
        user: User,
        siteId: String,
        clientId: String,
        recipientId: String?,
        text: String,
        attachmentIds: List<String> = emptyList(),
    ): Message = db.transaction {
        lockSite(siteId)
        requireMember(user, siteId)
        if (clientId.isBlank() || clientId.length > MAX_NAME) fail(ChatError.INVALID, "Нет clientId")
        selectMessages(
            "site_id = ? AND sender_id = ? AND client_id = ?",
            listOf(siteId, user.id, clientId),
        ).firstOrNull()?.let { return@transaction it }

        if (recipientId != null) checkPeer(user, siteId, recipientId)
        val body = text.trim()
        if (body.length > MAX_TEXT) fail(ChatError.TOO_LARGE, "Слишком длинный текст")
        if (body.isEmpty() && attachmentIds.isEmpty()) fail(ChatError.INVALID, "Пустое сообщение")
        if (attachmentIds.size > MAX_ATTACHMENTS) fail(ChatError.TOO_MANY, "Слишком много файлов")

        update(
            "INSERT INTO messages (site_id, sender_id, recipient_id, client_id, body, sent_at) " +
                "VALUES (?, ?, ?, ?, ?, ?)",
            siteId, user.id, recipientId, clientId, body, now(),
        )
        val seq = query(
            "SELECT seq FROM messages WHERE site_id = ? AND sender_id = ? AND client_id = ?",
            siteId, user.id, clientId,
        ) { it.getLong(1) }.single()
        attachmentIds.distinct().forEach { id ->
            val attached = update(
                "UPDATE files SET message_seq = ? " +
                    "WHERE id = ? AND site_id = ? AND uploader_id = ? AND message_seq IS NULL",
                seq, id, siteId, user.id,
            )
            if (attached == 0) fail(ChatError.NOT_FOUND, "Файл не найден")
        }
        selectMessages("seq = ?", listOf(seq)).single()
    }

    /**
     * Общий чат ([peerId] == null) или личный с участником [peerId], по возрастанию seq.
     * [after] — догрузить новые; [before] — пролистать старые; без них — последние.
     */
    fun messages(
        user: User,
        siteId: String,
        peerId: String?,
        after: Long? = null,
        before: Long? = null,
        limit: Int = PAGE,
    ): List<Message> = db.transaction {
        requireMember(user, siteId)
        var where = "site_id = ?"
        val args = mutableListOf<Any>(siteId)
        if (peerId == null) {
            where += " AND recipient_id IS NULL"
        } else {
            where += " AND ((sender_id = ? AND recipient_id = ?) OR (sender_id = ? AND recipient_id = ?))"
            args.addAll(listOf(user.id, peerId, peerId, user.id))
        }
        val size = limit.coerceIn(1, PAGE)
        if (after != null) {
            selectMessages("$where AND seq > ?", args + after, "seq ASC", size)
        } else {
            if (before != null) {
                where += " AND seq < ?"
                args += before
            }
            selectMessages(where, args, "seq DESC", size).asReversed()
        }
    }

    /** Сохраняет файл. Транзакция не держится, пока идёт загрузка, чтобы видео не тормозило чат. */
    fun upload(user: User, siteId: String, type: MediaType, input: InputStream): Attachment {
        db.transaction { checkUploadAllowed(user, siteId) }
        val id = newId()
        mediaDir.mkdirs()
        val file = File(mediaDir, "$id.${type.extension}")
        try {
            val size = copyLimited(input, file, type)
            db.transaction {
                lockSite(siteId)
                checkUploadAllowed(user, siteId)
                update(
                    "INSERT INTO files (id, site_id, uploader_id, type, size) VALUES (?, ?, ?, ?, ?)",
                    id, siteId, user.id, type.name, size,
                )
            }
            return Attachment(id, type, size)
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
    }

    fun download(user: User, siteId: String, attachmentId: String): File = db.transaction {
        requireMember(user, siteId)
        query(
            "SELECT f.type FROM files f LEFT JOIN messages m ON m.seq = f.message_seq " +
                "WHERE f.id = ? AND f.site_id = ? AND (f.uploader_id = ? OR " +
                "(m.seq IS NOT NULL AND (m.recipient_id IS NULL OR m.recipient_id = ?)))",
            attachmentId, siteId, user.id, user.id,
        ) { fileOf(attachmentId, it.getString(1)) }
            .firstOrNull() ?: fail(ChatError.NOT_FOUND, "Файл не найден")
    }

    /** При удалении аккаунта: свои объекты удаляются, из чужих пользователь выходит. */
    fun deleteUser(user: User) {
        val files = db.transaction {
            val owned = query("SELECT id FROM sites WHERE owner_id = ?", user.id) { it.getString(1) }
            val unsent = query(
                "SELECT id, type FROM files WHERE uploader_id = ? AND message_seq IS NULL",
                user.id,
            ) { fileOf(it.getString(1), it.getString(2)) }
            val removed = owned.flatMap { removeSite(it) }
            update("DELETE FROM files WHERE uploader_id = ? AND message_seq IS NULL", user.id)
            update("DELETE FROM members WHERE user_id = ?", user.id)
            update("DELETE FROM invites WHERE phone = ?", user.phone)
            update("UPDATE users SET name = '' WHERE id = ?", user.id)
            removed + unsent
        }
        files.forEach { it.delete() }
    }

    /** Возвращает файлы объекта: удалять их с диска можно только после фиксации транзакции. */
    private fun Connection.removeSite(siteId: String): List<File> {
        val files = query("SELECT id, type FROM files WHERE site_id = ?", siteId) {
            fileOf(it.getString(1), it.getString(2))
        }
        update("DELETE FROM sites WHERE id = ?", siteId) // остальное удаляется каскадом
        return files
    }

    private fun fileOf(id: String, type: String) = File(mediaDir, "$id.${MediaType.valueOf(type).extension}")

    private fun Connection.selectMessages(
        where: String,
        args: List<Any>,
        order: String = "seq ASC",
        limit: Int = PAGE,
    ): List<Message> {
        val messages = query(
            "SELECT seq, sender_id, recipient_id, body, sent_at FROM messages " +
                "WHERE $where ORDER BY $order LIMIT $limit",
            *args.toTypedArray(),
        ) {
            Message(
                it.getLong(1), it.getString(2), it.getString(3), it.getString(4),
                emptyList(), it.getLong(5),
            )
        }
        if (messages.isEmpty()) return messages
        val marks = messages.joinToString { "?" }
        val attachments = query(
            "SELECT message_seq, id, type, size FROM files WHERE message_seq IN ($marks) ORDER BY id",
            *messages.map { it.seq }.toTypedArray(),
        ) {
            it.getLong(1) to Attachment(it.getString(2), MediaType.valueOf(it.getString(3)), it.getLong(4))
        }.groupBy({ it.first }, { it.second })
        return messages.map { it.copy(attachments = attachments[it.seq].orEmpty()) }
    }

    private fun Connection.lockSite(siteId: String) {
        query("SELECT id FROM sites WHERE id = ? FOR UPDATE", siteId) { true }
    }

    /** Возвращает id создателя объекта. */
    private fun Connection.requireMember(user: User, siteId: String): String = query(
        "SELECT s.owner_id FROM sites s JOIN members m ON m.site_id = s.id WHERE s.id = ? AND m.user_id = ?",
        siteId, user.id,
    ) { it.getString(1) }.firstOrNull() ?: fail(ChatError.NOT_FOUND, "Объект не найден")

    private fun Connection.requireOwner(user: User, siteId: String) {
        lockSite(siteId)
        if (requireMember(user, siteId) != user.id) {
            fail(ChatError.FORBIDDEN, "Это может только создатель объекта")
        }
    }

    private fun Connection.checkPeer(user: User, siteId: String, peerId: String) {
        if (peerId == user.id) fail(ChatError.INVALID, "Нельзя написать самому себе")
        val isMember = query(
            "SELECT 1 FROM members WHERE site_id = ? AND user_id = ?", siteId, peerId,
        ) { true }.isNotEmpty()
        if (!isMember) fail(ChatError.NOT_FOUND, "Участник не найден")
    }

    private fun Connection.checkUploadAllowed(user: User, siteId: String) {
        requireMember(user, siteId)
        val unsent = query(
            "SELECT COUNT(*) FROM files WHERE site_id = ? AND uploader_id = ? AND message_seq IS NULL",
            siteId, user.id,
        ) { it.getInt(1) }.single()
        if (unsent >= MAX_ATTACHMENTS * 2) fail(ChatError.TOO_MANY, "Слишком много неотправленных файлов")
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
