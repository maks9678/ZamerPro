package com.zamerpro.server

/** Объект на сервере: общий для всех приглашённых участников. */
data class Site(val id: String, val name: String, val ownerId: String)

data class Member(val userId: String, val phone: String, val name: String, val isOwner: Boolean)

data class Invite(val siteId: String, val siteName: String, val invitedBy: String)

/** [recipientId] == null — сообщение всем участникам объекта, иначе личное. */
data class Message(
    val seq: Long,
    val senderId: String,
    val recipientId: String?,
    val text: String,
    val attachments: List<Attachment>,
    val sentAt: Long,
)

data class Attachment(val id: String, val type: MediaType, val size: Long)

enum class MediaType(val mime: String, val extension: String, val maxBytes: Long) {
    JPEG("image/jpeg", "jpg", 10L * 1024 * 1024),
    PNG("image/png", "png", 10L * 1024 * 1024),
    MP4("video/mp4", "mp4", 100L * 1024 * 1024);

    /** Проверка по первым байтам: заголовку Content-Type от клиента доверять нельзя. */
    fun matches(head: ByteArray): Boolean = when (this) {
        JPEG -> head.startsWith(0xFF, 0xD8, 0xFF)
        PNG -> head.startsWith(0x89, 0x50, 0x4E, 0x47)
        MP4 -> head.size >= 8 && String(head, 4, 4, Charsets.US_ASCII) == "ftyp"
    }

    private fun ByteArray.startsWith(vararg bytes: Int) =
        size >= bytes.size && bytes.indices.all { this[it] == bytes[it].toByte() }
}

enum class ChatError { NOT_FOUND, FORBIDDEN, INVALID, TOO_LARGE, TOO_MANY }

class ChatException(val error: ChatError, message: String) : Exception(message)
