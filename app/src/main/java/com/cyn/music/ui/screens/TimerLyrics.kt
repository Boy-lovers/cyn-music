package com.cyn.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyn.music.designsystem.*
import com.cyn.music.model.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

/** 19 */
@Composable
fun TimerScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Timer tidur & rutinitas", Accent.sky, "Cyn Music", onBack = back) {
        item {
            Box(Modifier.fillMaxWidth().entrance(0), contentAlignment = Alignment.Center) {
                Ring(if (s.sleepTotal > 0) s.sleepLeft / s.sleepTotal.toFloat() else 0f, Modifier.size(240.dp)) {
                    Text(
                        if (s.stopAfterSong) "1 lagu" else if (s.sleepLeft > 0) time(s.sleepLeft) else "Mati",
                        color = Accent.sky, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, lineHeight = 56.sp),
                    )
                    Text(if (s.stopAfterSong) "Berhenti setelah lagu ini" else "Sisa waktu", color = muted())
                }
            }
        }
        item {
            Segmented(listOf("Waktu", "Selesai lagu ini"), if (s.stopAfterSong) 1 else 0) {
                vm.set { copy(stopAfterSong = it == 1, sleepLeft = 0, sleepTotal = 0) }
            }
        }
        if (!s.stopAfterSong) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 20, 30, 60).forEach { m -> PillButton("$m mnt", Modifier.weight(1f), selected = s.sleepTotal == m * 60) { vm.sleep(m) } }
            }
        }
        item { PillButton("Matikan timer", Modifier.fillMaxWidth(), Icons.Rounded.TimerOff) { vm.set { copy(sleepLeft = 0, sleepTotal = 0, stopAfterSong = false) } } }
        item { Heading("Musik pagi & otomatisasi") }
        item {
            GlassCard {
                listOf("Musik pagi" to "06.00", "Santai malam" to "22.00, berhenti setelah 30 menit", "Saat Bluetooth tersambung" to "Lanjutkan pemutaran", "Layar malam" to "Redupkan saat timer aktif").forEach { (name, detail) ->
                    SwitchItem(name, s.on(name), subtitle = detail) { vm.flip(name) }
                }
                DemoNote("Rutinitas belum dijadwalkan ke sistem Android.")
            }
        }
    }
}

/** 20 */
@Composable
fun LyricSettingsScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Pengaturan lirik", Accent.iris, "Cyn Music", onBack = back) {
        item {
            GlassCard(Modifier.entrance(0)) {
                Text(
                    "Kuingat malam\nsaat itu…", Modifier.fillMaxWidth().padding(vertical = 28.dp), color = Accent.sky,
                    textAlign = when (s.lyricAlign) { LyricAlign.Kiri -> TextAlign.Start; LyricAlign.Tengah -> TextAlign.Center; LyricAlign.Kanan -> TextAlign.End },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = s.lyricSize.sp, lineHeight = (s.lyricSize * 1.4f).sp),
                )
            }
        }
        item { Segmented(listOf("Gaya baris", "Gaya chat"), s.lyricStyle.ordinal) { vm.set { copy(lyricStyle = LyricStyle.entries[it]) } } }
        item { Segmented(listOf("Kiri", "Tengah", "Kanan"), s.lyricAlign.ordinal) { vm.set { copy(lyricAlign = LyricAlign.entries[it]) } } }
        item {
            GlassCard {
                SliderItem("Ukuran teks", s.lyricSize, 14f..32f, "${s.lyricSize.toInt()} sp") { vm.set { copy(lyricSize = it) } }
                SwitchItem("Lirik di layar kunci", s.on("Lirik di layar kunci"), Icons.Rounded.PhoneAndroid, "Pratinjau saja") { vm.flip("Lirik di layar kunci") }
            }
        }
    }
}
