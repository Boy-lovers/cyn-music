package com.cyn.music.model

data class Song(val id: String, val title: String, val artist: String, val art: String, val uri: String) {
    val isLocal: Boolean get() = uri.startsWith("content:")
}

/** [ms] bernilai -1 untuk lirik tanpa waktu. */
data class LyricLine(val ms: Long, val text: String)

data class PlayEvent(val at: Long, val song: Song, val seconds: Int)

data class Playlist(val id: String, val name: String, val songs: List<Song>)
