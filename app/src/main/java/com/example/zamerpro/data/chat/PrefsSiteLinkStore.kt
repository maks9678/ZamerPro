package com.example.zamerpro.data.chat

import android.content.Context

class PrefsSiteLinkStore(context: Context) : SiteLinkStore {
    private val prefs = context.getSharedPreferences("site_links", Context.MODE_PRIVATE)

    override fun siteFor(phone: String, houseId: String): String? =
        prefs.getString("$phone/$houseId", null)

    override fun link(phone: String, houseId: String, siteId: String) {
        prefs.edit().putString("$phone/$houseId", siteId).apply()
    }
}
