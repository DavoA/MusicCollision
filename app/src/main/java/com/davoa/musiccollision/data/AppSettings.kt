package com.davoa.musiccollision.data

import android.content.Context

/** Small key-value storage for the user's Telegram keys and the music bot. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun raw(): android.content.SharedPreferences = prefs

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

    // ---- sound ----
    var eqEnabled: Boolean
        get() = prefs.getBoolean("eq_on", false)
        set(v) = prefs.edit().putBoolean("eq_on", v).apply()
    var eqPreset: String
        get() = prefs.getString("eq_preset", "Ровно") ?: "Ровно"
        set(v) = prefs.edit().putString("eq_preset", v).apply()
    var eqBands: List<Int>
        get() = prefs.getString("eq_bands", "")!!.split(",").mapNotNull { it.toIntOrNull() }
        set(v) = prefs.edit().putString("eq_bands", v.joinToString(",")).apply()
    var bassBoost: Int
        get() = prefs.getInt("bass", 0)
        set(v) = prefs.edit().putInt("bass", v).apply()
    var visualizer: Boolean
        get() = prefs.getBoolean("viz", false)
        set(v) = prefs.edit().putBoolean("viz", v).apply()
    /** Fade between tracks, seconds (0 = off). */
    var crossfadeSec: Int
        get() = prefs.getInt("crossfade", 0)
        set(v) = prefs.edit().putInt("crossfade", v).apply()

    /** Mechanical sounds of the theme (keys, cassette, coin, needle). */
    var sfx: Boolean
        get() = prefs.getBoolean("sfx", true)
        set(v) = prefs.edit().putBoolean("sfx", v).apply()
    /** Old-tape effect: hiss + wow & flutter. */
    var tapeEffect: Boolean
        get() = prefs.getBoolean("tape_fx", false)
        set(v) = prefs.edit().putBoolean("tape_fx", v).apply()

    /** Use the cassette-styled notification instead of the standard media one. */
    var cassetteNotification: Boolean
        get() = prefs.getBoolean("cassette_notif", false)
        set(v) = prefs.edit().putBoolean("cassette_notif", v).apply()

    /** Inline bot used for Telegram search. */
    var searchBot: String
        get() = prefs.getString("search_bot", "DeezLoadApp") ?: "DeezLoadApp"
        set(v) = prefs.edit().putString("search_bot", v).apply()

    var sortMode: String
        get() = prefs.getString("sort", "DATE") ?: "DATE"
        set(v) = prefs.edit().putString("sort", v).apply()

    // ---- resume ----
    var resumeKeys: List<String>
        get() = prefs.getString("resume_keys", "")!!.split("\n").filter { it.isNotBlank() }
        set(v) = prefs.edit().putString("resume_keys", v.joinToString("\n")).apply()
    var resumeIndex: Int
        get() = prefs.getInt("resume_index", 0)
        set(v) = prefs.edit().putInt("resume_index", v).apply()
    var resumePositionMs: Long
        get() = prefs.getLong("resume_pos", 0)
        set(v) = prefs.edit().putLong("resume_pos", v).apply()
    var resumeShuffle: Boolean
        get() = prefs.getBoolean("resume_shuffle", false)
        set(v) = prefs.edit().putBoolean("resume_shuffle", v).apply()
    var resumeRepeat: Int
        get() = prefs.getInt("resume_repeat", 0)
        set(v) = prefs.edit().putInt("resume_repeat", v).apply()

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
