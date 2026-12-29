package com.example.zamerpro.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.auth.AuthApi
import com.example.zamerpro.data.auth.AuthException
import com.example.zamerpro.data.auth.Session
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.di.Result
import com.example.zamerpro.domain.auth.PhoneNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthStep { PHONE, CODE, SIGNED_IN }

data class AuthUiState(
    val step: AuthStep = AuthStep.PHONE,
    val phone: String = "",
    val code: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(
    private val api: AuthApi,
    private val store: SessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        store.load()?.let { AuthUiState(step = AuthStep.SIGNED_IN, phone = it.phone) }
            ?: AuthUiState()
    )
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onPhoneChange(phone: String) = _state.update { it.copy(phone = phone, error = null) }

    fun onCodeChange(code: String) =
        _state.update { it.copy(code = code.filter(Char::isDigit).take(6), error = null) }

    fun changePhone() = _state.update { AuthUiState(phone = it.phone) }

    fun requestCode() {
        val phone = PhoneNumber.normalize(_state.value.phone)
        if (phone == null) {
            _state.update { it.copy(error = "Введите российский мобильный номер") }
            return
        }
        launchRequest {
            when (val result = api.requestCode(phone)) {
                is Result.Success ->
                    _state.update { it.copy(step = AuthStep.CODE, phone = phone, code = "") }
                is Result.Error -> showError(result.throwable)
                Result.Loading -> Unit
            }
        }
    }

    fun confirmCode() {
        val current = _state.value
        if (current.code.length != 6) {
            _state.update { it.copy(error = "Введите 6 цифр из сообщения") }
            return
        }
        launchRequest {
            when (val result = api.verify(current.phone, current.code)) {
                is Result.Success -> {
                    store.save(Session(current.phone, result.data))
                    _state.update { it.copy(step = AuthStep.SIGNED_IN, code = "") }
                }
                is Result.Error -> showError(result.throwable)
                Result.Loading -> Unit
            }
        }
    }

    /** Выход на этом устройстве происходит, даже если сервер недоступен. */
    fun logout() {
        val session = store.load()
        launchRequest {
            session?.let { api.logout(it.token) }
            signOutLocally()
        }
    }

    fun deleteAccount() {
        val session = store.load() ?: return signOutLocally()
        launchRequest {
            when (val result = api.deleteAccount(session.token)) {
                is Result.Success -> signOutLocally()
                is Result.Error ->
                    // 401: сессии на сервере уже нет, локальную держать незачем
                    if ((result.throwable as? AuthException)?.status == 401) signOutLocally()
                    else showError(result.throwable)
                Result.Loading -> Unit
            }
        }
    }

    private fun signOutLocally() {
        store.clear()
        _state.value = AuthUiState()
    }

    private fun showError(error: Throwable) =
        _state.update { it.copy(error = error.message ?: "Что-то пошло не так") }

    private fun launchRequest(block: suspend () -> Unit) {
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
