package com.davoa.musiccollision.data

import android.content.Context

/** Small key-value storage for the user's Telegram keys and the music bot. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    val apiId: Int get() = prefs.getInt(KEY_API_ID, 0)
    val apiHash: String get() = prefs.getString(KEY_API_HASH, "") ?: ""
    val hasKeys: Boolean get() = apiId != 0 && apiHash.isNotBlank()

    var botUsername: String
        get() = prefs.getString(KEY_BOT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_BOT, value).apply()

    var yandexToken: String?
        get() = prefs.getString(KEY_YANDEX, null)
        set(value) = prefs.edit().putString(KEY_YANDEX, value).apply()

    /** "JUKEBOX" or "MODERN" */
    var theme: String
        get() = prefs.getString(KEY_THEME, "JUKEBOX") ?: "JUKEBOX"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var favorites: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITES, value).apply()

    fun saveKeys(apiId: Int, apiHash: String) {
        prefs.edit().putInt(KEY_API_ID, apiId).putString(KEY_API_HASH, apiHash).apply()
    }

    fun clearKeys() {
        prefs.edit().remove(KEY_API_ID).remove(KEY_API_HASH).apply()
    }

    private companion object {
        const val KEY_API_ID = "api_id"
        const val KEY_API_HASH = "api_hash"
        const val KEY_BOT = "bot_username"
        const val KEY_YANDEX = "yandex_token"
        const val KEY_FAVORITES = "favorites"
        const val KEY_THEME = "theme"
    }
}
