package com.cyn.music

import com.cyn.music.data.Parsers
import com.cyn.music.data.Stats
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EngineLogicTest {
    @Test fun lrcDiurutkanDanBanyakStempel() =
        assertEquals(listOf(5 to "b", 62 to "a", 70 to "b"), Parsers.lrc("[01:02.50]a\n[00:05.00][01:10.00]b").map { it.timeSec to it.text })

    @Test fun judulDibersihkan() =
        assertEquals("See You Again" to "Wiz Khalifa", Parsers.cleanTitle("Wiz Khalifa - See You Again (Official Video)", "Atlantic"))

    @Test fun idVideo() = assertEquals("dQw4w9WgXcQ", Parsers.videoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ&x=1"))

    @Test fun streakBertahanSampaiHariIniSelesai() {
        val today = LocalDate.of(2026, 12, 29)
        val days = mapOf("2026-12-28" to 120, "2026-12-27" to 300, "2026-12-29" to 30)
        assertEquals(2, Stats.streak(days, today))
        assertEquals(3, Stats.streak(days + ("2026-12-29" to 120), today))
        assertEquals(0, Stats.streak(mapOf("2026-12-26" to 500), today))
    }
}
