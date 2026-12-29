package com.cyn.music.data

import android.content.Context
import com.cyn.music.model.PlayEvent
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Library(
    val favorites: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val events: List<PlayEvent> = emptyList(),
    val days: Map<String, Int> = emptyMap(),
    val searches: List<String> = emptyList(),
)

private fun Song.json() = JSONObject().put("id", id).put("t", title).put("a", artist).put("d", durationSec)
    .put("art", art).put("img", artworkUrl ?: "").put("uri", mediaUri ?: "")

private fun JSONObject.song() = Song(
    getString("id"), getString("t"), getString("a"), getInt("d"), getInt("art"),
    artworkUrl = optString("img").ifEmpty { null }, mediaUri = optString("uri").ifEmpty { null },
)

private fun <T> JSONArray?.map(f: (JSONObject) -> T): List<T> =
    if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

private fun <T> List<T>.array(f: (T) -> Any) = JSONArray().also { a -> forEach { a.put(f(it)) } }

/** Penyimpanan lokal sederhana (SharedPreferences + JSON). Dipakai dari thread utama. */
class Store private constructor(context: Context) {
    val prefs = context.getSharedPreferences("cyn", Context.MODE_PRIVATE)
    private val _library = MutableStateFlow(load())
    val library = _library.asStateFlow()

    private fun load(): Library = runCatching {
        val o = JSONObject(prefs.getString("library", null) ?: return Library())
        val days = o.optJSONObject("days") ?: JSONObject()
        val searches = o.optJSONArray("searches") ?: JSONArray()
        Library(
            o.optJSONArray("fav").map { it.song() },
            o.optJSONArray("lists").map { p ->
                Playlist(p.getString("id"), p.getString("n"), p.optJSONArray("s").map { it.song() }, p.getInt("art"), p.optBoolean("pin"))
            },
            o.optJSONArray("events").map { PlayEvent(it.getLong("at"), it.getJSONObject("song").song(), it.getInt("sec")) },
            days.keys().asSequence().associateWith { days.getInt(it) },
            (0 until searches.length()).map { searches.getString(it) },
        )
    }.getOrDefault(Library())

    fun save() {
        val l = _library.value
        val o = JSONObject()
            .put("fav", l.favorites.array { it.json() })
            .put("lists", l.playlists.array { p ->
                JSONObject().put("id", p.id).put("n", p.name).put("art", p.art).put("pin", p.pinned).put("s", p.songs.array { it.json() })
            })
            .put("events", l.events.array { JSONObject().put("at", it.at).put("sec", it.seconds).put("song", it.song.json()) })
            .put("days", JSONObject().also { d -> l.days.forEach { (k, v) -> d.put(k, v) } })
            .put("searches", l.searches.array { it })
        prefs.edit().putString("library", o.toString()).apply()
    }

    fun edit(persist: Boolean = true, change: (Library) -> Library) {
        _library.value = change(_library.value)
        if (persist) save()
    }

    /** Dipanggil tiap detik audio yang benar-benar terdengar. */
    fun listened(song: Song, startedAt: Long) = edit(persist = false) { l ->
        val today = LocalDate.now().toString()
        val last = l.events.lastOrNull()
        val events = if (last != null && last.at == startedAt) l.events.dropLast(1) + last.copy(seconds = last.seconds + 1)
        else (l.events + PlayEvent(startedAt, song, 1)).takeLast(3000)
        l.copy(events = events, days = l.days + (today to (l.days[today] ?: 0) + 1))
    }

    /** Alat uji streak: isi [count] hari terakhir, hapus sisanya. */
    fun setStreak(count: Int) = edit { l ->
        l.copy(days = (0 until count).associate { LocalDate.now().minusDays(it.toLong()).toString() to STREAK_SECONDS })
    }

    companion object {
        private var instance: Store? = null
        fun get(context: Context) = instance ?: Store(context.applicationContext).also { instance = it }
    }
}
