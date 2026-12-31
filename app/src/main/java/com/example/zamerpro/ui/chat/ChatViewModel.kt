package com.example.zamerpro.ui.chat

import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.Attachment
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.chat.Message
import com.example.zamerpro.data.chat.OutgoingFile
import com.example.zamerpro.ui.SessionViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class ChatUiState(
    val title: String = "",
    val messages: List<Message> = emptyList(),
    val members: Map<String, Member> = emptyMap(),
    val myUserId: String? = null,
    val draft: String = "",
    /** Выбранные, но ещё не отправленные файлы. */
    val pending: List<PendingFile> = emptyList(),
    /** Скачанные вложения: id -> файл в кэше. */
    val files: Map<String, File> = emptyMap(),
    val loadingFiles: Set<String> = emptySet(),
    val isSending: Boolean = false,
    val hasOlder: Boolean = false,
    val error: String? = null,
    val closed: Boolean = false,
)

/** [uploadedId] заполняется после загрузки, чтобы повтор отправки не загружал файл снова. */
data class PendingFile(val key: String, val file: OutgoingFile, val uploadedId: String? = null) {
    val isVideo: Boolean get() = file.mime == "video/mp4"
}

/** [peerId] == null — общий чат объекта. */
class ChatViewModel(
    private val siteId: String,
    private val peerId: String?,
    private val api: ChatApi,
    sessionStore: SessionStore,
    private val cacheDir: File,
) : SessionViewModel(sessionStore) {

    private val _state = MutableStateFlow(ChatUiState(title = if (peerId == null) "Общий чат" else ""))
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    /**
     * До какого seq загружено с сервера. Ответ на отправку его не двигает: иначе пропали бы
     * чужие сообщения, пришедшие перед нашим.
     */
    private var cursor: Long? = null

    /** Отправка, не получившая ответа: повтор идёт с тем же clientId и не даёт дубля. */
    private var unsent: Pair<String, String>? = null // содержимое -> clientId

    /** Текст ошибки опроса: только её следующий удачный опрос убирает с экрана. */
    private var syncError: String? = null

    /** Догружает новые сообщения. Экран вызывает это в цикле, пока открыт. */
    suspend fun sync() {
        if (_state.value.members.isEmpty()) loadMembers()
        val after = cursor
        val page = request({ syncError = it; showError(it) }) {
            api.messages(it, siteId, peerId, after = after)
        } ?: return
        if (page.isNotEmpty()) cursor = page.last().seq
        if (after == null && page.isNotEmpty()) {
            _state.update { it.copy(hasOlder = page.size >= PAGE) }
        }
        add(page)
        _state.update { if (it.error == syncError) it.copy(error = null) else it }
        syncError = null
        // Написал кто-то, кого не было при открытии чата
        if (page.any { it.senderId !in _state.value.members }) loadMembers()
    }

    fun loadOlder() {
        val first = _state.value.messages.firstOrNull()?.seq ?: return
        _state.update { it.copy(hasOlder = false) }
        viewModelScope.launch {
            val page = request(::showError) { api.messages(it, siteId, peerId, before = first) }
            if (page == null) {
                _state.update { it.copy(hasOlder = true) }
            } else {
                add(page)
                _state.update { it.copy(hasOlder = page.size >= PAGE) }
            }
        }
    }

    fun onDraftChange(text: String) = _state.update { it.copy(draft = text.take(MAX_TEXT)) }

    /** Добавляет файлы к следующему сообщению; неподходящие отклоняет с объяснением. */
    fun attach(files: List<OutgoingFile>) {
        var error: String? = null
        val accepted = files.filter { file ->
            val limit = LIMITS[file.mime]
            when {
                limit == null -> error = "Можно отправить только JPEG, PNG и MP4"
                file.size > limit -> error = "Фото — до 10 МБ, видео — до 100 МБ"
            }
            limit != null && file.size <= limit
        }.map { PendingFile(UUID.randomUUID().toString(), it) }
        _state.update {
            val all = it.pending + accepted
            if (all.size > MAX_FILES) error = "Не больше $MAX_FILES файлов в сообщении"
            it.copy(pending = all.take(MAX_FILES), error = error)
        }
    }

    fun removePending(key: String) =
        _state.update { state -> state.copy(pending = state.pending.filterNot { it.key == key }) }

    fun send() {
        val current = _state.value
        val draft = current.draft
        val text = draft.trim()
        val files = current.pending
        if ((text.isEmpty() && files.isEmpty()) || current.isSending) return
        val content = text + files.joinToString { it.key }
        val clientId = unsent?.takeIf { it.first == content }?.second ?: UUID.randomUUID().toString()
        unsent = content to clientId
        _state.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            try {
                val ids = files.map { upload(it) ?: return@launch }
                val message = request(::showError) {
                    api.send(it, siteId, clientId, peerId, text, ids)
                } ?: return@launch
                unsent = null
                add(listOf(message))
                val sent = files.map { it.key }.toSet()
                // Пока шла отправка, могли начать печатать следующее или выбрать ещё файл
                _state.update { state ->
                    state.copy(
                        draft = if (state.draft == draft) "" else state.draft,
                        pending = state.pending.filterNot { it.key in sent },
                    )
                }
            } finally {
                _state.update { it.copy(isSending = false) }
            }
        }
    }

    /** Возвращает id файла на сервере или null при ошибке. */
    private suspend fun upload(pending: PendingFile): String? {
        // Берём из состояния: при повторе файл мог уже загрузиться
        val known = _state.value.pending.find { it.key == pending.key }?.uploadedId
        if (known != null) return known
        val attachment = request(::showError) { api.upload(it, siteId, pending.file) } ?: return null
        _state.update { state ->
            state.copy(
                pending = state.pending.map {
                    if (it.key == pending.key) it.copy(uploadedId = attachment.id) else it
                }
            )
        }
        return attachment.id
    }

    /** Скачивает вложение в кэш, если его там ещё нет. */
    fun load(attachment: Attachment) {
        val id = attachment.id
        if (id in _state.value.files || id in _state.value.loadingFiles) return
        val target = File(cacheDir, "chat/$id.${attachment.extension}")
        if (target.exists()) {
            _state.update { it.copy(files = it.files + (id to target)) }
            return
        }
        _state.update { it.copy(loadingFiles = it.loadingFiles + id) }
        viewModelScope.launch {
            try {
                request(::showError) { api.download(it, siteId, id, target) } ?: return@launch
                _state.update { it.copy(files = it.files + (id to target)) }
            } finally {
                _state.update { it.copy(loadingFiles = it.loadingFiles - id) }
            }
        }
    }

    private suspend fun loadMembers() {
        val members = request(::showError) { api.members(it, siteId) } ?: return
        val byId = members.associateBy { it.userId }
        _state.update { state ->
            state.copy(
                members = byId,
                myUserId = members.find { it.phone == session?.phone }?.userId,
                title = peerId?.let { byId[it]?.title ?: "Личный чат" } ?: state.title,
            )
        }
    }

    private fun add(page: List<Message>) = _state.update { state ->
        state.copy(messages = (state.messages + page).distinctBy { it.seq }.sortedBy { it.seq })
    }

    override fun onSignedOut() = _state.update { it.copy(closed = true) }

    private fun showError(message: String) = _state.update { it.copy(error = message) }

    private companion object {
        const val PAGE = 50
        const val MAX_TEXT = 4000
        const val MAX_FILES = 10
        const val MB = 1024L * 1024
        // Те же ограничения проверяет сервер
        val LIMITS = mapOf("image/jpeg" to 10 * MB, "image/png" to 10 * MB, "video/mp4" to 100 * MB)
    }
}
