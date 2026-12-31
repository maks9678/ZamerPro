package com.example.zamerpro.ui.sites

import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.Member
import com.example.zamerpro.domain.auth.PhoneNumber
import com.example.zamerpro.ui.SessionViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SiteUiState(
    val isLoading: Boolean = false,
    val name: String = "",
    val members: List<Member> = emptyList(),
    val myUserId: String? = null,
    val isOwner: Boolean = false,
    val message: String? = null,
    /** Объекта больше нет в списке пользователя, экран нужно закрыть. */
    val closed: Boolean = false,
)

class SiteViewModel(
    private val siteId: String,
    private val api: ChatApi,
    sessionStore: SessionStore,
) : SessionViewModel(sessionStore) {

    private val _state = MutableStateFlow(SiteUiState())
    val state: StateFlow<SiteUiState> = _state.asStateFlow()

    fun refresh() = run { load() }

    fun invite(input: String) {
        val phone = PhoneNumber.normalize(input)
        if (phone == null) {
            show("Введите российский мобильный номер")
            return
        }
        run {
            request(::show) { api.invite(it, siteId, phone) } ?: return@run
            show("Приглашение отправлено. Человек увидит его после входа по этому номеру")
        }
    }

    fun remove(userId: String) = run {
        request(::show) { api.removeMember(it, siteId, userId) } ?: return@run
        load()
    }

    fun leave() = run {
        val me = _state.value.myUserId ?: return@run
        request(::show) { api.removeMember(it, siteId, me) } ?: return@run
        _state.update { it.copy(closed = true) }
    }

    fun delete() = run {
        request(::show) { api.deleteSite(it, siteId) } ?: return@run
        _state.update { it.copy(closed = true) }
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    private suspend fun load() {
        val sites = request(::show) { api.sites(it) } ?: return
        val site = sites.find { it.id == siteId }
        if (site == null) {
            _state.update { it.copy(closed = true) }
            return
        }
        val members = request(::show) { api.members(it, siteId) } ?: return
        val me = members.find { it.phone == session?.phone }
        _state.update {
            it.copy(name = site.name, members = members, myUserId = me?.userId, isOwner = me?.isOwner == true)
        }
    }

    override fun onSignedOut() = _state.update { it.copy(closed = true) }

    private fun show(message: String) = _state.update { it.copy(message = message) }

    private fun run(block: suspend () -> Unit) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
