package com.cyn.music.data

import android.content.ContentUris
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cyn.music.model.Song
import org.json.JSONArray
import org.json.JSONObject

/** Riwayat, favorit, dan pencarian yang tersimpan di perangkat. Ubah dari thread utama. */
object Library {
    private var prefs: SharedPreferences? = null
    var history by mutableStateOf(emptyList<Song>())
        private set
    var favorites by mutableStateOf(emptyList<Song>())
        private set
    var searches by mutableStateOf(emptyList<String>())
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences("cyn", Context.MODE_PRIVATE)
        prefs = stored
        history = songs(stored.getString("history", "[]"))
        favorites = songs(stored.getString("favorites", "[]"))
        searches = runCatching {
            val a = JSONArray(stored.getString("searches", "[]"))
            (0 until a.length()).map { a.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun songs(text: String?): List<Song> = runCatching {
        val a = JSONArray(text ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Song(o.getString("id"), o.getString("title"), o.getString("artist"), o.getString("art"), o.getString("uri"))
        }
    }.getOrDefault(emptyList())

    private fun json(list: List<Song>): String {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("artist", it.artist).put("art", it.art).put("uri", it.uri)) }
        return a.toString()
    }

    fun played(song: Song) {
        history = (listOf(song) + history.filter { it.id != song.id }).take(100)
        prefs?.edit()?.putString("history", json(history))?.apply()
    }

    fun toggleFavorite(song: Song) {
        favorites = if (favorites.any { it.id == song.id }) favorites.filter { it.id != song.id } else listOf(song) + favorites
        prefs?.edit()?.putString("favorites", json(favorites))?.apply()
    }

    fun searched(query: String) {
        if (query.isBlank()) return
        searches = (listOf(query.trim()) + searches.filter { it != query.trim() }).take(8)
        val a = JSONArray()
        searches.forEach { a.put(it) }
        prefs?.edit()?.putString("searches", a.toString())?.apply()
    }
}

fun scanMusic(context: Context): List<Song> = runCatching {
    val base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val columns = arrayOf(
        MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM_ID,
    )
    val found = mutableListOf<Song>()
    context.contentResolver.query(base, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, MediaStore.Audio.Media.TITLE)?.use { c ->
        while (c.moveToNext()) {
            val id = c.getLong(0)
            val art = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), c.getLong(3))
            found.add(
                Song("local:$id", c.getString(1) ?: "Tanpa judul", c.getString(2) ?: "Artis tidak diketahui", art.toString(), ContentUris.withAppendedId(base, id).toString()),
            )
        }
    }
    found.toList()
}.getOrDefault(emptyList())
