package com.cyn.music.model

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
    /** Indeks palet sampul cadangan, dipakai bila [artworkUrl] kosong. */
    val art: Int,
    val artworkUrl: String? = null,
    val mediaUri: String? = null,
    val hiRes: Boolean = false,
    val isDemo: Boolean = false,
)

data class Playlist(val id: String, val name: String, val songs: List<Song>, val art: Int, val pinned: Boolean = false)

/** [timeSec] bernilai -1 untuk lirik tanpa waktu. */
data class LyricLine(val timeSec: Int, val text: String, val note: String? = null, val singer: Int = 0)

/** Satu sesi putar nyata. [seconds] hanya waktu yang benar-benar terdengar. */
data class PlayEvent(val at: Long, val song: Song, val seconds: Int)

enum class ThemeMode { Terang, Gelap, Otomatis }
enum class LyricStyle { Baris, Chat }
enum class LyricAlign { Kiri, Tengah, Kanan }
enum class RepeatMode { Mati, Semua, Satu }
enum class PlayerLayout { Tegak, Klasik, Kaca }
