package com.example.zamerpro.data.auth

data class Session(val phone: String, val token: String)

interface SessionStore {
    fun load(): Session?
    fun save(session: Session)
    fun clear()
}
