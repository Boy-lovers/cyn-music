package com.cyn.music.data

import com.cyn.music.model.PlayEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

const val STREAK_SECONDS = 120

object Stats {
    /** Hari beruntun dengan >= 2 menit. Hari ini yang belum tercapai tidak memutus rantai. */
    fun streak(days: Map<String, Int>, today: LocalDate): Int {
        fun met(d: LocalDate) = (days[d.toString()] ?: 0) >= STREAK_SECONDS
        var day = if (met(today)) today else today.minusDays(1)
        var count = 0
        while (met(day)) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    fun time(event: PlayEvent, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime =
        Instant.ofEpochMilli(event.at).atZone(zone)

    /** Detik per batang. 0 = hari ini per jam, 1 = 7 hari, 2 = 4 pekan, 3 = 12 bulan. */
    fun buckets(events: List<PlayEvent>, period: Int, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        val out = IntArray(listOf(24, 7, 4, 12)[period])
        events.forEach { e ->
            val t = time(e, zone)
            val ago = ChronoUnit.DAYS.between(t.toLocalDate(), today).toInt()
            val months = (today.year - t.year) * 12 + today.monthValue - t.monthValue
            val i = when (period) {
                0 -> if (ago == 0) t.hour else -1
                1 -> if (ago in 0..6) 6 - ago else -1
                2 -> if (ago in 0..27) 3 - ago / 7 else -1
                else -> if (months in 0..11) 11 - months else -1
            }
            if (i >= 0) out[i] += e.seconds
        }
        return out.toList()
    }

    fun byHour(events: List<PlayEvent>): List<Int> {
        val out = IntArray(24)
        events.forEach { out[time(it).hour] += it.seconds }
        return out.toList()
    }

    fun topSongs(events: List<PlayEvent>) = events.groupBy { it.song.id }.values
        .sortedByDescending { list -> list.sumOf { it.seconds } }.map { it.first().song }

    fun topArtists(events: List<PlayEvent>) = events.groupBy { it.song.artist }
        .mapValues { (_, list) -> list.sumOf { it.seconds } }.entries.sortedByDescending { it.value }.map { it.key }
}
