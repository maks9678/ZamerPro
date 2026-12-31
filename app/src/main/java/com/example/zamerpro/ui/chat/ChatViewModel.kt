package com.example.zamerpro.ui.chat

import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.data.chat.Message
import com.example.zamerpro.ui.SessionViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val title: String = "",
    val messages: List<Message> = emptyList(),
    val members: Map<String, Member> = emptyMap(),
    val myUserId: String? = null,
    val draft: String = "",
    val isSending: Boolean = false,
    val hasOlder: Boolean = false,
    val error: String? = null,
    val closed: Boolean = false,
)

/** [peerId] == null — общий чат объекта. */
class ChatViewModel(
    private val siteId: String,
    private val peerId: String?,
    private val api: ChatApi,
    sessionStore: SessionStore,
) : SessionViewModel(sessionStore) {

    private val _state = MutableStateFlow(ChatUiState(title = if (peerId == null) "Общий чат" else ""))
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    /**
     * До какого seq загружено с сервера. Ответ на отправку его не двигает: иначе пропали бы
     * чужие сообщения, пришедшие перед нашим.
     */
    private var cursor: Long? = null

    /** Отправка, не получившая ответа: повтор идёт с тем же clientId и не даёт дубля. */
    private var unsent: Pair<String, String>? = null // текст -> clientId

    /** Догружает новые сообщения. Экран вызывает это в цикле, пока открыт. */
    suspend fun sync() {
        if (_state.value.members.isEmpty()) loadMembers()
        val after = cursor
        val page = request(::showError) { api.messages(it, siteId, peerId, after = after) } ?: return
        if (page.isNotEmpty()) cursor = page.last().seq
        if (after == null && page.isNotEmpty()) {
            _state.update { it.copy(hasOlder = page.size >= PAGE) }
        }
        add(page)
        _state.update { it.copy(error = null) }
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

    fun send() {
        val draft = _state.value.draft
        val text = draft.trim()
        if (text.isEmpty() || _state.value.isSending) return
        val clientId = unsent?.takeIf { it.first == text }?.second ?: UUID.randomUUID().toString()
        unsent = text to clientId
        _state.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            try {
                val message = request(::showError) {
                    api.send(it, siteId, clientId, peerId, text, emptyList())
                } ?: return@launch
                unsent = null
                add(listOf(message))
                // Пока шла отправка, могли начать печатать следующее
                _state.update { if (it.draft == draft) it.copy(draft = "") else it }
            } finally {
                _state.update { it.copy(isSending = false) }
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
    }
}
