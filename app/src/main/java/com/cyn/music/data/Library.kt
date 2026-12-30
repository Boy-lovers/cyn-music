package com.cyn.music.data

import android.content.ContentUris
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cyn.music.model.PlayEvent
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** Data pengguna yang tersimpan di perangkat. Ubah dari thread utama. */
object Library {
    private var prefs: SharedPreferences? = null
    var history by mutableStateOf(emptyList<Song>())
        private set
    var favorites by mutableStateOf(emptyList<Song>())
        private set
    var searches by mutableStateOf(emptyList<String>())
        private set
    var playlists by mutableStateOf(emptyList<Playlist>())
        private set
    var events by mutableStateOf(emptyList<PlayEvent>())
        private set
    var days by mutableStateOf(emptyMap<String, Int>())
        private set

    val todaySeconds: Int get() = days[LocalDate.now().toString()] ?: 0
    val streak: Int get() = Stats.streak(days, LocalDate.now())

    fun init(context: Context) {
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences("cyn", Context.MODE_PRIVATE)
        prefs = stored
        history = songs(array(stored.getString("history", null)))
        favorites = songs(array(stored.getString("favorites", null)))
        val s = array(stored.getString("searches", null))
        searches = (0 until s.length()).map { s.optString(it) }
        runCatching {
            val p = array(stored.getString("playlists", null))
            playlists = (0 until p.length()).map {
                val o = p.getJSONObject(it)
                Playlist(o.getString("id"), o.getString("name"), songs(o.getJSONArray("songs")))
            }
            val e = array(stored.getString("events", null))
            events = (0 until e.length()).map {
                val o = e.getJSONObject(it)
                PlayEvent(o.getLong("at"), song(o.getJSONObject("song")), o.getInt("sec"))
            }
            val d = JSONObject(stored.getString("days", null) ?: "{}")
            val map = mutableMapOf<String, Int>()
            for (key in d.keys()) map[key] = d.getInt(key)
            days = map
        }
    }

    private fun array(text: String?): JSONArray = runCatching { JSONArray(text ?: "[]") }.getOrDefault(JSONArray())

    private fun song(o: JSONObject) = Song(o.getString("id"), o.getString("title"), o.getString("artist"), o.getString("art"), o.getString("uri"))

    private fun songs(a: JSONArray): List<Song> = runCatching { (0 until a.length()).map { song(a.getJSONObject(it)) } }.getOrDefault(emptyList())

    private fun obj(s: Song): JSONObject = JSONObject().put("id", s.id).put("title", s.title).put("artist", s.artist).put("art", s.art).put("uri", s.uri)

    private fun json(list: List<Song>): JSONArray {
        val a = JSONArray()
        list.forEach { a.put(obj(it)) }
        return a
    }

    private fun write(key: String, value: String) {
        prefs?.edit()?.putString(key, value)?.apply()
    }

    fun played(item: Song) {
        val song = item.audioOnly()
        history = (listOf(song) + history.filter { it.id != song.id }).take(200)
        write("history", json(history).toString())
    }

    /** Dipanggil layanan tiap satu detik audio yang benar-benar berbunyi. */
    fun listened(item: Song, startedAt: Long) {
        val song = item.audioOnly()
        val last = events.lastOrNull()
        events = if (last != null && last.at == startedAt && last.song.id == song.id) {
            events.dropLast(1) + last.copy(seconds = last.seconds + 1)
        } else {
            (events + PlayEvent(startedAt, song, 1)).takeLast(2000)
        }
        val today = LocalDate.now().toString()
        days = days + (today to (days[today] ?: 0) + 1)
    }

    fun saveListening() {
        val a = JSONArray()
        events.forEach { a.put(JSONObject().put("at", it.at).put("sec", it.seconds).put("song", obj(it.song))) }
        write("events", a.toString())
        val d = JSONObject()
        days.forEach { entry -> d.put(entry.key, entry.value) }
        write("days", d.toString())
    }

    fun toggleFavorite(item: Song) {
        val song = item.audioOnly()
        favorites = if (favorites.any { it.id == song.id }) favorites.filter { it.id != song.id } else listOf(song) + favorites
        write("favorites", json(favorites).toString())
    }

    fun searched(query: String) {
        if (query.isBlank()) return
        searches = (listOf(query.trim()) + searches.filter { it != query.trim() }).take(8)
        val a = JSONArray()
        searches.forEach { a.put(it) }
        write("searches", a.toString())
    }

    private fun savePlaylists() {
        val a = JSONArray()
        playlists.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("songs", json(it.songs))) }
        write("playlists", a.toString())
    }

    fun createPlaylist(name: String, first: Song? = null) {
        playlists = playlists + Playlist("p${System.currentTimeMillis()}", name, listOfNotNull(first))
        savePlaylists()
    }

    fun addToPlaylist(id: String, song: Song) {
        playlists = playlists.map { p -> if (p.id == id && p.songs.none { it.id == song.id }) p.copy(songs = p.songs + song) else p }
        savePlaylists()
    }

    fun deletePlaylist(id: String) {
        playlists = playlists.filter { it.id != id }
        savePlaylists()
    }

    fun setStreak(count: Int) {
        days = (0 until count).associate { LocalDate.now().minusDays(it.toLong()).toString() to STREAK_SECONDS }
        saveListening()
    }

    fun clearHistory() {
        history = emptyList()
        searches = emptyList()
        events = emptyList()
        write("history", "[]")
        write("searches", "[]")
        write("events", "[]")
    }
}

/** [includeShort] false menyaring voice note, rekaman WhatsApp, dan audio di bawah 60 detik. */
@Suppress("DEPRECATION")
fun scanMusic(context: Context, includeShort: Boolean): List<Song> = runCatching {
    val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val columns = arrayOf(
        MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DATA,
    )
    val found = mutableListOf<Song>()
    context.contentResolver.query(base, columns, null, null, MediaStore.Audio.Media.TITLE)?.use { c ->
        while (c.moveToNext()) {
            val path = c.getString(5).orEmpty()
            val file = path.substringAfterLast('/')
            val voice = path.contains("WhatsApp", true) || file.startsWith("AUD-") || file.startsWith("PTT-") || c.getLong(4) < 60_000
            if (voice && !includeShort) continue
            val id = c.getLong(0)
            val art = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), c.getLong(3))
            found.add(
                Song("local:$id", c.getString(1) ?: "Tanpa judul", c.getString(2) ?: "Artis tidak diketahui", art.toString(), ContentUris.withAppendedId(base, id).toString()),
            )
        }
    }
    found.toList()
}.getOrDefault(emptyList())
