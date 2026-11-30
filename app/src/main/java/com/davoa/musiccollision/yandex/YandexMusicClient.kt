package com.davoa.musiccollision.yandex

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.OffsetDateTime
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class YandexException(message: String, val code: Int = 0) : IOException(message)

data class YandexDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val intervalSec: Int,
    val expiresInSec: Int,
)

data class YandexTrack(
    val id: String,
    val title: String,
    val artists: String,
    val durationMs: Long,
    val coverUrl: String?,
    val likedAt: Int,
    val albumId: String? = null,
    val artistId: String? = null,
)

data class YandexArtist(val id: String, val name: String, val coverUrl: String?, val genres: List<String>, val likes: Int)

data class YandexAlbum(val id: String, val title: String, val year: Int, val coverUrl: String?, val trackCount: Int)

/**
 * Minimal client for the *unofficial* Yandex Music API (the one the official apps use).
 * Based on the research behind github.com/MarshalX/yandex-music-api.
 * All calls are blocking — run them on a background thread.
 */
class YandexMusicClient(private val token: () -> String?) {

    // ---------- OAuth device flow (code is confirmed on ya.ru/device) ----------

    fun requestDeviceCode(): YandexDeviceCode {
        val deviceId = (1..10).map { ALPHANUM.random() }.joinToString("")
        val json = JSONObject(
            http("POST", "$OAUTH/device/code", form = mapOf(
                "client_id" to CLIENT_ID,
                "device_id" to deviceId,
                "device_name" to "Music Collision",
            ), auth = false),
        )
        return YandexDeviceCode(
            deviceCode = json.getString("device_code"),
            userCode = json.getString("user_code"),
            verificationUrl = json.optString("verification_url", "https://ya.ru/device"),
            intervalSec = json.optInt("interval", 5).coerceAtLeast(2),
            expiresInSec = json.optInt("expires_in", 300),
        )
    }

    /** Returns the token once the user confirmed the code, or null while still pending. */
    fun pollToken(deviceCode: String): String? {
        return try {
            val json = JSONObject(
                http("POST", "$OAUTH/token", form = mapOf(
                    "grant_type" to "device_code",
                    "code" to deviceCode,
                    "client_id" to CLIENT_ID,
                    "client_secret" to CLIENT_SECRET,
                ), auth = false),
            )
            json.getString("access_token")
        } catch (e: YandexException) {
            if (e.message.orEmpty().contains("authorization_pending")) null
            else if (e.message.orEmpty().contains("expired")) throw YandexException("Код устарел, начни вход заново")
            else throw e
        }
    }

    // ---------- library ----------

    fun accountUid(): Long {
        val result = JSONObject(http("GET", "$API/account/status")).getJSONObject("result")
        val uid = result.getJSONObject("account").optLong("uid", 0)
        if (uid == 0L) throw YandexException("Не удалось войти в Яндекс")
        return uid
    }

    fun hasPlus(): Boolean = runCatching {
        JSONObject(http("GET", "$API/account/status")).getJSONObject("result")
            .optJSONObject("plus")?.optBoolean("hasPlus", false) ?: false
    }.getOrDefault(false)

    /** «Мне нравится», newest first. */
    fun likedTracks(): List<YandexTrack> {
        val uid = accountUid()
        val library = JSONObject(http("GET", "$API/users/$uid/likes/tracks"))
            .getJSONObject("result").getJSONObject("library")
        val shorts = library.optJSONArray("tracks") ?: JSONArray()
        val likedAt = LinkedHashMap<String, Int>()
        for (i in 0 until shorts.length()) {
            val s = shorts.getJSONObject(i)
            val id = s.get("id").toString().substringBefore(':')
            likedAt[id] = parseTimestamp(s.optString("timestamp"))
        }

        val result = mutableListOf<YandexTrack>()
        likedAt.keys.chunked(200).forEach { chunk ->
            val arr = JSONObject(
                http("POST", "$API/tracks", form = mapOf(
                    "track-ids" to chunk.joinToString(","),
                    "with-positions" to "false",
                )),
            ).getJSONArray("result")
            for (i in 0 until arr.length()) {
                parseTrack(arr.getJSONObject(i), 0)?.let { t -> result += t.copy(likedAt = likedAt[t.id] ?: 0) }
            }
        }
        return result.sortedByDescending { it.likedAt }
    }

    private fun parseTrack(t: JSONObject, likedAt: Int): YandexTrack? {
        if (!t.optBoolean("available", true)) return null
        val id = t.get("id").toString()
        val version = t.optString("version").takeIf { it.isNotBlank() && it != "null" }
        val artists = t.optJSONArray("artists")?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("name") }.joinToString(", ")
        }.orEmpty()
        val cover = t.optString("coverUri").takeIf { it.isNotBlank() && it != "null" }
            ?.let { "https://" + it.replace("%%", "400x400") }
        val albumId = t.optJSONArray("albums")?.optJSONObject(0)?.opt("id")?.toString()
        val artistId = t.optJSONArray("artists")?.optJSONObject(0)?.opt("id")?.toString()
        return YandexTrack(
            id = id,
            title = t.optString("title", "Без названия") + (version?.let { " ($it)" } ?: ""),
            artists = artists,
            durationMs = t.optLong("durationMs", 0),
            coverUrl = cover,
            likedAt = likedAt,
            albumId = albumId,
            artistId = artistId,
        )
    }

    // ---------- artists & albums ----------

    private fun cover(o: JSONObject?, key: String = "uri"): String? =
        o?.optString(key)?.takeIf { it.isNotBlank() && it != "null" }?.let { "https://" + it.replace("%%", "400x400") }

    private fun parseArtist(a: JSONObject): YandexArtist {
        val genres = a.optJSONArray("genres")?.let { g -> (0 until g.length()).map { g.optString(it) } }.orEmpty()
        return YandexArtist(a.opt("id").toString(), a.optString("name"), cover(a.optJSONObject("cover")), genres, a.optInt("likesCount"))
    }

    /** Best matching artist for a name (used for Telegram tracks, which only have a name). */
    fun findArtist(name: String): YandexArtist? {
        val result = JSONObject(http("GET", "$API/search?text=${enc(name)}&type=artist&page=0")).optJSONObject("result") ?: return null
        val arr = result.optJSONObject("artists")?.optJSONArray("results") ?: return null
        return arr.optJSONObject(0)?.let { parseArtist(it) }
    }

    /** Artist page: info, popular tracks and albums (the whole catalogue, not only your library). */
    fun artistInfo(id: String): Triple<YandexArtist, List<YandexTrack>, List<YandexAlbum>> {
        val r = JSONObject(http("GET", "$API/artists/$id/brief-info")).getJSONObject("result")
        val artist = parseArtist(r.getJSONObject("artist"))
        val pop = r.optJSONArray("popularTracks") ?: JSONArray()
        val tracks = (0 until pop.length()).mapNotNull { pop.optJSONObject(it)?.let { t -> parseTrack(t, 0) } }
        val al = r.optJSONArray("albums") ?: JSONArray()
        val albums = (0 until al.length()).mapNotNull { i ->
            al.optJSONObject(i)?.let { a ->
                YandexAlbum(a.opt("id").toString(), a.optString("title"), a.optInt("year"), cover(a, "coverUri"), a.optInt("trackCount"))
            }
        }
        // more tracks than the ~10 popular ones
        val more = runCatching {
            val t = JSONObject(http("GET", "$API/artists/$id/tracks?page=0&page-size=60")).getJSONObject("result").optJSONArray("tracks") ?: JSONArray()
            (0 until t.length()).mapNotNull { t.optJSONObject(it)?.let { x -> parseTrack(x, 0) } }
        }.getOrDefault(emptyList())
        return Triple(artist, (tracks + more).distinctBy { it.id }, albums)
    }

    fun albumTracks(id: String): List<YandexTrack> {
        val r = JSONObject(http("GET", "$API/albums/$id/with-tracks")).getJSONObject("result")
        val volumes = r.optJSONArray("volumes") ?: return emptyList()
        val out = mutableListOf<YandexTrack>()
        for (v in 0 until volumes.length()) {
            val vol = volumes.optJSONArray(v) ?: continue
            for (i in 0 until vol.length()) vol.optJSONObject(i)?.let { parseTrack(it, 0) }?.let { out += it }
        }
        return out
    }

    // ---------- catalogue search ----------

    fun search(text: String): List<YandexTrack> {
        val url = "$API/search?text=${enc(text)}&type=track&page=0&nocorrect=false"
        val result = JSONObject(http("GET", url)).optJSONObject("result") ?: return emptyList()
        val arr = result.optJSONObject("tracks")?.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { parseTrack(it, 0) } }
    }

    // ---------- My Wave (rotor) ----------

    /** Next batch of "Моя волна". [afterTrackId] = the track that just played (continues the flow). */
    fun waveTracks(afterTrackId: String? = null): Pair<String, List<YandexTrack>> {
        val q = if (afterTrackId != null) "queue=${enc(afterTrackId)}" else "settings2=True"
        val result = JSONObject(http("GET", "$API/rotor/station/$WAVE/tracks?$q")).getJSONObject("result")
        val batch = result.optString("batchId")
        val seq = result.optJSONArray("sequence") ?: JSONArray()
        val now = (System.currentTimeMillis() / 1000).toInt()
        val tracks = (0 until seq.length()).mapNotNull { i -> seq.optJSONObject(i)?.optJSONObject("track")?.let { parseTrack(it, now) } }
        return batch to tracks
    }

    /** Tells Yandex what happened so the wave learns (radioStarted, trackStarted, trackFinished, skip). */
    fun waveFeedback(type: String, trackId: String?, batchId: String?, playedSec: Double = 0.0) {
        runCatching {
            val body = JSONObject().put("type", type).put("timestamp", java.time.Instant.now().toString())
            if (trackId != null) body.put("trackId", trackId)
            if (type == "radioStarted") body.put("from", "mobile-radio-user-onyourwave")
            if (playedSec > 0) body.put("totalPlayedSeconds", playedSec)
            val qs = if (!batchId.isNullOrBlank()) "?batch-id=${enc(batchId)}" else ""
            http("POST", "$API/rotor/station/$WAVE/feedback$qs", json = body.toString())
        }
    }

    // ---------- likes ----------

    fun like(trackId: String, albumId: String?, liked: Boolean) {
        val uid = accountUid()
        val id = if (albumId != null) "$trackId:$albumId" else trackId
        val action = if (liked) "add-multiple" else "remove"
        http("POST", "$API/users/$uid/likes/tracks/$action", form = mapOf("track-ids" to id))
    }


    // ---------- lyrics ----------

    /** Synced lyrics in LRC format (or null when Yandex has none). */
    fun lyricsLrc(trackId: String): String? {
        val ts = System.currentTimeMillis() / 1000
        val sign = hmacSha256Base64(ANDROID_SIGN_KEY, "$trackId$ts")
        val url = "$API/tracks/$trackId/lyrics?format=LRC&timeStamp=$ts&sign=${enc(sign)}"
        val result = runCatching { JSONObject(http("GET", url)).optJSONObject("result") }.getOrNull() ?: return null
        val download = result.optString("downloadUrl").takeIf { it.isNotBlank() } ?: return null
        return runCatching { http("GET", download, auth = false) }.getOrNull()
    }

    // ---------- playback ----------

    /** A fresh direct link to the audio file. Links expire, so call this right before playing. */
    fun streamUrl(trackId: String): String {
        return try {
            fileInfoUrl(trackId)
        } catch (e: Exception) {
            legacyMp3Url(trackId)
        }
    }

    /** New method used by the desktop app: signed /get-file-info (best quality available, unencrypted). */
    private fun fileInfoUrl(trackId: String): String {
        val ts = System.currentTimeMillis() / 1000
        val quality = "hq"
        val transport = "raw"
        val message = "$ts$trackId$quality${CODECS.joinToString("")}$transport"
        val sign = hmacSha256Base64(DESKTOP_SIGN_KEY, message).dropLast(1)
        val url = "$API/get-file-info?ts=$ts&trackId=${enc(trackId)}&quality=$quality" +
            "&codecs=${enc(CODECS.joinToString(","))}&transports=$transport&sign=${enc(sign)}"
        val info = JSONObject(http("GET", url, headers = mapOf("X-Yandex-Music-Client" to DESKTOP_CLIENT)))
            .getJSONObject("result").getJSONObject("downloadInfo")
        return info.optString("url").takeIf { it.isNotBlank() }
            ?: info.optJSONArray("urls")?.optString(0)
            ?: throw YandexException("Нет ссылки на файл")
    }

    /** Older method: /download-info -> XML -> signed get-mp3 link. */
    private fun legacyMp3Url(trackId: String): String {
        val variants = JSONObject(http("GET", "$API/tracks/$trackId/download-info")).getJSONArray("result")
        var best: JSONObject? = null
        for (i in 0 until variants.length()) {
            val v = variants.getJSONObject(i)
            if (v.optString("codec") != "mp3" || v.optBoolean("preview", false)) continue
            if (best == null || v.optInt("bitrateInKbps") > best.optInt("bitrateInKbps")) best = v
        }
        val chosen = best ?: throw YandexException("Трек недоступен (нужна подписка Плюс?)")
        val xml = http("GET", chosen.getString("downloadInfoUrl"))
        fun tag(name: String) = Regex("<$name>(.*?)</$name>").find(xml)?.groupValues?.get(1)
            ?: throw YandexException("Неожиданный ответ Яндекса")
        val host = tag("host")
        val path = tag("path")
        val tsPart = tag("ts")
        val s = tag("s")
        val sign = md5Hex(SIGN_SALT + path.substring(1) + s)
        return "https://$host/get-mp3/$sign/$tsPart$path"
    }

    // ---------- http ----------

    private fun http(
        method: String,
        url: String,
        form: Map<String, String>? = null,
        headers: Map<String, String> = emptyMap(),
        json: String? = null,
        auth: Boolean = true,
    ): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Accept-Language", "ru")
            if (auth) {
                val t = token() ?: throw YandexException("Нет входа в Яндекс", 401)
                conn.setRequestProperty("Authorization", "OAuth $t")
            }
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (json != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(json.toByteArray()) }
            }
            if (form != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                val body = form.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = when (code) {
                    401, 403 -> if (auth) "Вход в Яндекс устарел, войди заново" else text
                    else -> text.ifBlank { "Ошибка Яндекса ($code)" }
                }
                throw YandexException(msg.take(300), code)
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val OAUTH = "https://oauth.yandex.ru"
        const val API = "https://api.music.yandex.net"

        // Public OAuth credentials of the official Yandex Music Android app
        const val WAVE = "user:onyourwave"
        const val CLIENT_ID = "23cabbbdc6cd418abb4b39c32c41195d"
        const val CLIENT_SECRET = "53bc75238f0c4d08a118e51fe9203300"

        const val SIGN_SALT = "XGRlBW9FXlekgbPrRHuSiA"
        const val ANDROID_SIGN_KEY = "p93jhgh689SBReK6ghtw62"
        const val DESKTOP_SIGN_KEY = "kzqU4XhfCaY6B6JTHODeq5"
        const val DESKTOP_CLIENT = "YandexMusicDesktopAppWindows/5.95.0"
        val CODECS = listOf("flac", "flac-mp4", "aac-mp4", "he-aac-mp4", "aac", "he-aac", "mp3")
        val ALPHANUM = ('a'..'z') + ('A'..'Z') + ('0'..'9')

        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

        fun hmacSha256Base64(key: String, message: String): String {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key.toByteArray(), "HmacSHA256"))
            return Base64.encodeToString(mac.doFinal(message.toByteArray()), Base64.NO_WRAP)
        }

        fun md5Hex(s: String): String =
            MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

        fun parseTimestamp(s: String?): Int = runCatching {
            (OffsetDateTime.parse(s).toEpochSecond()).toInt()
        }.getOrDefault(0)
    }
}
