package com.cyn.music.data

import com.cyn.music.model.LyricLine

/** Fungsi murni (tanpa Android) agar bisa diuji. */
object Parsers {
    private val stamp = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:]\\d{1,3})?]")

    fun lrc(source: String): List<LyricLine> = source.lines().flatMap { row ->
        val times = stamp.findAll(row).toList()
        val text = row.replace(stamp, "").trim().ifEmpty { "♪" }
        times.map { LyricLine(it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt(), text) }
    }.sortedBy { it.timeSec }

    fun plain(source: String): List<LyricLine> =
        source.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { LyricLine(-1, it) }

    /** Membersihkan judul video menjadi (judul, artis) untuk pencarian lirik. */
    fun cleanTitle(title: String, artist: String): Pair<String, String> {
        var t = title.replace(Regex("[\\(\\[【《].*?[\\)\\]】》]"), " ")
            .replace(Regex("(?i)\\b(official|music video|lyrics?|audio|video)\\b"), " ")
            .substringBefore("|")
        var a = artist.removeSuffix(" - Topic").replace(Regex("(?i)\\s*(official|vevo)$"), "")
        if (" - " in t) {
            a = t.substringBefore(" - ")
            t = t.substringAfter(" - ")
        }
        t = t.replace(Regex("(?i)\\s(feat|ft)\\.?\\s.*"), "").replace(Regex("\\s+"), " ").trim()
        return t.ifEmpty { title } to a.trim()
    }

    fun videoId(url: String): String? =
        Regex("(?:[?&]v=|youtu\\.be/|/shorts/)([A-Za-z0-9_-]{11})").find(url)?.groupValues?.get(1)
}
