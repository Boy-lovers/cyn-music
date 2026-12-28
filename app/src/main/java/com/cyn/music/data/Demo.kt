package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song

/** Seluruh data di file ini fiktif (DEMO), bukan data YouTube Music. */
class DemoMusicRepository : MusicRepository {
    override val isDemo = true
    private val all = listOf(
        Song("1", "Kembali ke Sini", "Rayuan Senja", 165, 4, hiRes = true),
        Song("2", "Matahari Tenggelam", "Senja Kala", 242, 0, hiRes = true),
        Song("3", "Ruang Rindu", "Lembayung", 223, 1, hiRes = true),
        Song("4", "Monolog", "Pemantik", 235, 2),
        Song("5", "Riuh", "Sel Privat", 278, 3, hiRes = true),
        Song("6", "Evaluasi Diri", "Hening Kota", 211, 5),
        Song("7", "Jakarta Hari Ini", "Pelita Kota", 272, 0, hiRes = true),
        Song("8", "Beranjak Dewasa", "Nada Andara", 235, 1),
        Song("9", "Sepanjang Napas", "Hening Kota", 218, 3),
        Song("10", "Mesin Waktu", "Rayuan Senja", 191, 2),
    )

    override fun songs() = all
    override fun playlists() = listOf(
        Playlist("jakarta", "Senja di Jakarta", all.drop(5) + all.take(2), 0),
        Playlist("kopi", "Senja & Kopi", all.take(6), 5),
        Playlist("malam", "Perjalanan Malam", all.drop(3), 3),
        Playlist("kerja", "Fokus & Kerja", all.filterIndexed { i, _ -> i % 2 == 0 }, 2),
    )

    override suspend fun search(query: String) = all.filter {
        it.title.contains(query, true) || it.artist.contains(query, true)
    }
}

class DemoLyricsRepository : LyricsRepository {
    override suspend fun lyrics(songId: String) = demoLyrics
}

val demoLyrics = listOf(
    LyricLine(0, "♪", "Intro instrumental"),
    LyricLine(12, "Lampu kota mulai menyala", "Am"),
    LyricLine(26, "Kuingat malam saat itu", "F", 1),
    LyricLine(41, "Hati ini tak lagi sama seperti dulu", "C"),
    LyricLine(58, "Semua kenangan kini telah sirna", "G", 1),
    LyricLine(76, "Bayangmu yang memudar di ujung jalan", "Am"),
    LyricLine(95, "Aku masih menunggu di sini", "F", 1),
    LyricLine(114, "Kembali, kembalilah ke sini", "C"),
    LyricLine(138, "♪", "Outro instrumental"),
)
