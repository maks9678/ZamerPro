package com.example.zamerpro.data.chat

import java.io.InputStream

data class Site(val id: String, val name: String, val ownerId: String)

data class Member(val userId: String, val phone: String, val name: String, val isOwner: Boolean) {
    val title: String get() = name.ifBlank { phone }
}

data class Invite(val siteId: String, val siteName: String, val invitedBy: String)

data class Message(
    val seq: Long,
    val senderId: String,
    val recipientId: String?,
    val text: String,
    val attachments: List<Attachment>,
    val sentAt: Long,
)

/** [type] — имя типа на сервере: JPEG, PNG или MP4. */
data class Attachment(val id: String, val type: String, val size: Long) {
    val isVideo: Boolean get() = type == "MP4"
    val extension: String get() = when (type) { "MP4" -> "mp4"; "PNG" -> "png"; else -> "jpg" }
}

/** Файл на телефоне, который нужно отправить. */
class OutgoingFile(val mime: String, val size: Long, val open: () -> InputStream)
