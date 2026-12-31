package com.example.zamerpro.data.chat

/**
 * Какой общий объект на сервере соответствует объекту на телефоне.
 * Отдельно для каждого номера: после смены аккаунта чужие связи не используются.
 */
interface SiteLinkStore {
    fun siteFor(phone: String, houseId: String): String?
    fun link(phone: String, houseId: String, siteId: String)
}
