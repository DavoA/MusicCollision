package com.davoa.musiccollision.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One listen of a track (counted after 30 seconds). */
data class PlayEvent(
    val key: String,
    val title: String,
    val performer: String,
    val source: TrackSource,
    val at: Long,
    var listenedMs: Long,
)

data class TopItem(val name: String, val sub: String, val count: Int, val minutes: Int, val key: String? = null)

data class Stats(
    val totalMinutes: Int,
    val plays: Int,
    val uniqueTracks: Int,
    val topTracks: List<TopItem>,
    val topArtists: List<TopItem>,
    val telegramShare: Float,
    val favoriteHour: Int?,
    val streakDays: Int,
)

enum class StatsPeriod(val title: String, val days: Int?) {
    WEEK("Неделя", 7), MONTH("Месяц", 30), YEAR("Год", 365), ALL("Всё время", null)
}

/** Listening history stored as a small JSON file in the app's private folder. */
class PlayHistory(context: Context) {
    private val file = File(context.filesDir, "history.json")
    private val events: MutableList<PlayEvent> = load()

    @Synchronized
    fun add(track: Track, listenedMs: Long): PlayEvent {
        val e = PlayEvent(track.key, track.title, track.performer, track.source, System.currentTimeMillis(), listenedMs)
        events += e
        if (events.size > 20_000) events.subList(0, events.size - 20_000).clear()
        save()
        return e
    }

    @Synchronized
    fun update(event: PlayEvent, listenedMs: Long) {
        event.listenedMs = listenedMs
        save()
    }

    @Synchronized
    fun stats(period: StatsPeriod): Stats {
        val from = period.days?.let { System.currentTimeMillis() - it * 86_400_000L } ?: 0L
        val list = events.filter { it.at >= from }
        val byTrack = list.groupBy { it.key }
        val topTracks = byTrack.values
            .map { evs -> TopItem(evs.last().title, evs.last().performer, evs.size, (evs.sumOf { it.listenedMs } / 60_000).toInt(), evs.last().key) }
            .sortedWith(compareByDescending<TopItem> { it.count }.thenByDescending { it.minutes })
            .take(10)
        val topArtists = list
            .flatMap { e -> e.performer.split(",", "&", " feat. ", " ft. ").map { it.trim() to e }.filter { it.first.isNotBlank() } }
            .groupBy({ it.first }, { it.second })
            .map { (name, evs) -> TopItem(name, "${evs.map { it.key }.distinct().size} треков", evs.size, (evs.sumOf { it.listenedMs } / 60_000).toInt()) }
            .sortedByDescending { it.count }
            .take(10)
        val hours = list.groupingBy { java.util.Calendar.getInstance().apply { timeInMillis = it.at }.get(java.util.Calendar.HOUR_OF_DAY) }.eachCount()
        val days = list.map { it.at / 86_400_000L }.toSortedSet()
        var streak = 0
        var day = System.currentTimeMillis() / 86_400_000L
        while (day in days) { streak++; day-- }
        return Stats(
            totalMinutes = (list.sumOf { it.listenedMs } / 60_000).toInt(),
            plays = list.size,
            uniqueTracks = byTrack.size,
            topTracks = topTracks,
            topArtists = topArtists,
            telegramShare = if (list.isEmpty()) 0f else list.count { it.source == TrackSource.TELEGRAM } / list.size.toFloat(),
            favoriteHour = hours.maxByOrNull { it.value }?.key,
            streakDays = streak,
        )
    }

    @Synchronized
    fun exportJson(): String = if (file.exists()) file.readText() else "[]"

    @Synchronized
    fun importJson(json: String) {
        file.writeText(json)
        events.clear()
        events.addAll(load())
    }

    @Synchronized
    fun clear() {
        events.clear()
        save()
    }

    private fun load(): MutableList<PlayEvent> = runCatching {
        val arr = JSONArray(file.readText())
        MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PlayEvent(
                o.getString("k"), o.optString("t"), o.optString("p"),
                runCatching { TrackSource.valueOf(o.optString("s")) }.getOrDefault(TrackSource.TELEGRAM),
                o.getLong("at"), o.optLong("ms"),
            )
        }
    }.getOrElse { mutableListOf() }

    private fun save() {
        runCatching {
            val arr = JSONArray()
            events.forEach { e ->
                arr.put(JSONObject().put("k", e.key).put("t", e.title).put("p", e.performer).put("s", e.source.name).put("at", e.at).put("ms", e.listenedMs))
            }
            val tmp = File(file.parentFile, "history.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file)
        }
    }
}

/** Backup: favourites, history, theme, sound and other settings (no keys or tokens). */
object Backup {
    private val keys = listOf("theme", "eq_on", "eq_preset", "eq_bands", "bass", "viz", "crossfade", "sfx", "tape_fx", "cassette_notif", "bot_username")

    fun export(settings: AppSettings, history: PlayHistory): String {
        val prefs = settings.raw()
        val s = JSONObject()
        keys.forEach { k -> prefs.all[k]?.let { s.put(k, it) } }
        return JSONObject()
            .put("app", "MusicCollision")
            .put("version", 1)
            .put("createdAt", System.currentTimeMillis())
            .put("settings", s)
            .put("favorites", JSONArray(settings.favorites.toList()))
            .put("history", JSONArray(history.exportJson()))
            .toString(2)
    }

    fun import(text: String, settings: AppSettings, history: PlayHistory) {
        val o = JSONObject(text)
        require(o.optString("app") == "MusicCollision") { "not a backup" }
        val s = o.optJSONObject("settings") ?: JSONObject()
        val e = settings.raw().edit()
        s.keys().forEach { k ->
            if (k !in keys) return@forEach
            when (val v = s.get(k)) {
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putInt(k, v.toInt())
                is String -> e.putString(k, v)
            }
        }
        e.apply()
        o.optJSONArray("favorites")?.let { arr -> settings.favorites = (0 until arr.length()).map { arr.getString(it) }.toSet() }
        o.optJSONArray("history")?.let { history.importJson(it.toString()) }
    }
}
