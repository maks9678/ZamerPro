package com.example.zamerpro.data.auth

import android.content.Context

/** Сессия в приватных настройках приложения; файл исключён из резервных копий. */
class PrefsSessionStore(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences("auth_session", Context.MODE_PRIVATE)

    override fun load(): Session? {
        val phone = prefs.getString("phone", null) ?: return null
        val token = prefs.getString("token", null) ?: return null
        return Session(phone, token)
    }

    override fun save(session: Session) {
        prefs.edit().putString("phone", session.phone).putString("token", session.token).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }
}
