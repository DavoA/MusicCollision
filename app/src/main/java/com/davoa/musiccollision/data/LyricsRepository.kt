package com.davoa.musiccollision.data

import com.davoa.musiccollision.yandex.YandexMusicClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricLine(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val synced: Boolean, val source: String)

/**
 * Lyrics: Yandex Music for Yandex tracks, then the free public LRCLIB database (lrclib.net)
 * for everything else. Results are cached in memory.
 */
class LyricsRepository(private val yandex: YandexMusicClient) {
    private val cache = HashMap<String, Lyrics?>()

    /** Blocking — call from a background thread. */
    fun find(track: Track, durationSec: Int): Lyrics? {
        synchronized(cache) { if (cache.containsKey(track.key)) return cache[track.key] }
        val result = runCatching {
            (if (track.source == TrackSource.YANDEX) yandex.lyricsLrc(track.remoteId)?.let { parse(it, "Яндекс Музыка") } else null)
                ?: lrclib(track, durationSec)
        }.getOrNull()
        synchronized(cache) { cache[track.key] = result }
        return result
    }

    private fun lrclib(track: Track, durationSec: Int): Lyrics? {
        val title = track.title.substringBefore(" (").trim()
        val artist = track.performer.split(",", "&").firstOrNull()?.trim().orEmpty()
        if (title.isBlank()) return null
        if (artist.isNotBlank()) {
            val q = "artist_name=${enc(artist)}&track_name=${enc(title)}" + if (durationSec > 0) "&duration=$durationSec" else ""
            get("https://lrclib.net/api/get?$q")?.let { body -> fromLrclib(JSONObject(body))?.let { return it } }
        }
        val search = get("https://lrclib.net/api/search?q=${enc("$artist $title".trim())}") ?: return null
        val arr = JSONArray(search)
        for (i in 0 until minOf(arr.length(), 5)) {
            fromLrclib(arr.getJSONObject(i))?.let { return it }
        }
        return null
    }

    private fun fromLrclib(o: JSONObject): Lyrics? {
        val synced = o.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (synced != null) return parse(synced, "LRCLIB")
        val plain = o.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" } ?: return null
        return Lyrics(plain.lines().map { LyricLine(-1, it) }, synced = false, source = "LRCLIB")
    }

    private fun get(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "MusicCollision/1.0 (https://github.com/DavoA/MusicCollision)")
            if (c.responseCode !in 200..299) null else c.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            c.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    companion object {
        private val TAG = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

        fun parse(lrc: String, source: String): Lyrics? {
            val lines = mutableListOf<LyricLine>()
            lrc.lines().forEach { raw ->
                val tags = TAG.findAll(raw).toList()
                if (tags.isEmpty()) return@forEach
                val text = raw.substring(tags.last().range.last + 1).trim()
                tags.forEach { m ->
                    val min = m.groupValues[1].toLong()
                    val sec = m.groupValues[2].toLong()
                    val frac = m.groupValues[3]
                    val ms = when (frac.length) { 0 -> 0L; 1 -> frac.toLong() * 100; 2 -> frac.toLong() * 10; else -> frac.take(3).toLong() }
                    lines += LyricLine(min * 60_000 + sec * 1000 + ms, text)
                }
            }
            if (lines.isEmpty()) {
                val plain = lrc.lines().filter { it.isNotBlank() }
                return if (plain.isEmpty()) null else Lyrics(plain.map { LyricLine(-1, it) }, false, source)
            }
            return Lyrics(lines.sortedBy { it.timeMs }, synced = true, source = source)
        }
    }
}
