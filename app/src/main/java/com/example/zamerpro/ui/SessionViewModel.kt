package com.example.zamerpro.ui

import androidx.lifecycle.ViewModel
import com.example.zamerpro.data.auth.Session
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.net.ApiException
import com.example.zamerpro.di.Result

/** Общая часть экранов, которым нужен вход: токен и обработка отказа сервера. */
abstract class SessionViewModel(protected val sessionStore: SessionStore) : ViewModel() {

    protected val session: Session? get() = sessionStore.load()

    /** Возвращает данные или null, передав текст ошибки в [onError]. */
    protected suspend fun <T> request(
        onError: (String) -> Unit,
        block: suspend (token: String) -> Result<T>,
    ): T? {
        val token = session?.token
        if (token == null) {
            onSignedOut()
            return null
        }
        return when (val result = block(token)) {
            is Result.Success -> result.data
            is Result.Error -> {
                if ((result.throwable as? ApiException)?.status == 401) {
                    sessionStore.clear()
                    onSignedOut()
                } else {
                    onError(result.throwable.message ?: "Что-то пошло не так")
                }
                null
            }
            Result.Loading -> null
        }
    }

    protected abstract fun onSignedOut()
}
