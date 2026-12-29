package com.cyn.music.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.cyn.music.model.Song

fun scanLocalMusic(context: Context): List<Song> {
    val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val columns = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION)
    val out = mutableListOf<Song>()
    context.contentResolver.query(uri, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, MediaStore.Audio.Media.TITLE)?.use { c ->
        while (c.moveToNext()) {
            val id = c.getLong(0)
            out += Song(
                "local:$id", c.getString(1) ?: "Tanpa judul", c.getString(2) ?: "Artis tidak diketahui",
                (c.getLong(3) / 1000).toInt(), id.mod(6L).toInt(), mediaUri = ContentUris.withAppendedId(uri, id).toString(),
            )
        }
    }
    return out
}
