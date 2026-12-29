package com.cyn.music.data

import com.cyn.music.model.PlayEvent
import com.cyn.music.model.Song
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

const val STREAK_SECONDS = 120

object Stats {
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

    fun longest(days: Map<String, Int>): Int {
        val met = days.filterValues { it >= STREAK_SECONDS }.keys.map { LocalDate.parse(it) }.sorted()
        var best = 0
        var run = 0
        met.forEachIndexed { i, day ->
            run = if (i > 0 && met[i - 1].plusDays(1) == day) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }

    fun time(event: PlayEvent): ZonedDateTime = Instant.ofEpochMilli(event.at).atZone(ZoneId.systemDefault())

    /** 0 = hari ini per jam, 1 = 7 hari, 2 = 12 bulan diringkas 4 pekan. Nilai dalam detik. */
    fun buckets(events: List<PlayEvent>, period: Int, today: LocalDate): List<Int> {
        val out = IntArray(if (period == 0) 24 else if (period == 1) 7 else 4)
        for (event in events) {
            val t = time(event)
            val ago = ChronoUnit.DAYS.between(t.toLocalDate(), today).toInt()
            val i = when (period) {
                0 -> if (ago == 0) t.hour else -1
                1 -> if (ago in 0..6) 6 - ago else -1
                else -> if (ago in 0..27) 3 - ago / 7 else -1
            }
            if (i >= 0) out[i] += event.seconds
        }
        return out.toList()
    }

    fun byHour(events: List<PlayEvent>): List<Int> {
        val out = IntArray(24)
        for (event in events) out[time(event).hour] += event.seconds
        return out.toList()
    }

    fun topSongs(events: List<PlayEvent>): List<Song> = events.groupBy { it.song.id }.values
        .sortedByDescending { list -> list.sumOf { it.seconds } }.map { it.first().song }

    fun topArtists(events: List<PlayEvent>): List<String> = events.groupBy { it.song.artist }
        .map { entry -> entry.key to entry.value.sumOf { it.seconds } }
        .sortedByDescending { it.second }.map { it.first }
}
