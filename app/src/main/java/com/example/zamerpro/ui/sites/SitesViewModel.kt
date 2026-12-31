package com.example.zamerpro.ui.sites

import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.Invite
import com.example.zamerpro.data.chat.Site
import com.example.zamerpro.data.chat.SiteLinkStore
import com.example.zamerpro.ui.SessionViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SitesUiState(
    val signedIn: Boolean = true,
    val isLoading: Boolean = false,
    val sites: List<Site> = emptyList(),
    val invites: List<Invite> = emptyList(),
    val error: String? = null,
    /** Объект, на экран которого нужно перейти. */
    val openSiteId: String? = null,
)

class SitesViewModel(
    private val api: ChatApi,
    sessionStore: SessionStore,
    private val links: SiteLinkStore,
) : SessionViewModel(sessionStore) {

    private val _state = MutableStateFlow(SitesUiState(signedIn = sessionStore.load() != null))
    val state: StateFlow<SitesUiState> = _state.asStateFlow()

    fun refresh() {
        if (session == null) return onSignedOut()
        _state.update { it.copy(signedIn = true) }
        run { load() }
    }

    fun answer(siteId: String, accept: Boolean) = run {
        request(::showError) { api.answerInvite(it, siteId, accept) } ?: return@run
        load()
    }

    fun setName(name: String) = run {
        request(::showError) { api.setName(it, name) }
    }

    /** Открывает общий объект для объекта на телефоне, при первом обращении создаёт его. */
    fun shareHouse(houseId: String, name: String) = run {
        val phone = session?.phone ?: return@run onSignedOut()
        val sites = request(::showError) { api.sites(it) } ?: return@run
        val linked = links.siteFor(phone, houseId)?.takeIf { id -> sites.any { it.id == id } }
        val siteId = linked
            ?: request(::showError) { api.createSite(it, name) }?.id
            ?: return@run
        links.link(phone, houseId, siteId)
        _state.update { it.copy(openSiteId = siteId) }
    }

    fun onSiteOpened() = _state.update { it.copy(openSiteId = null) }

    fun onErrorShown() = _state.update { it.copy(error = null) }

    private suspend fun load() {
        val sites = request(::showError) { api.sites(it) } ?: return
        val invites = request(::showError) { api.invites(it) } ?: return
        _state.update { it.copy(sites = sites, invites = invites) }
    }

    override fun onSignedOut() {
        _state.value = SitesUiState(signedIn = false)
    }

    private fun showError(message: String) = _state.update { it.copy(error = message) }

    private fun run(block: suspend () -> Unit) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
