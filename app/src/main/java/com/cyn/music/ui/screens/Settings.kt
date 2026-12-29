package com.cyn.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

@Composable
fun TimerControls(s: CynState, vm: CynViewModel) {
    var minutes by remember { mutableFloatStateOf(30f) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30, 60).forEach { m -> PillButton("$m mnt", Modifier.weight(1f), selected = s.sleepTotal == m * 60) { vm.sleep(m) } }
        }
        SliderItem("Durasi lain", minutes, 5f..120f, "${minutes.toInt()} menit") { minutes = it }
        PillButton("Mulai ${minutes.toInt()} menit", Modifier.fillMaxWidth(), Icons.Rounded.Bedtime) { vm.sleep(minutes.toInt()) }
        SwitchItem("Berhenti setelah lagu ini", s.stopAfterSong) { vm.stopAfter(!s.stopAfterSong) }
        PillButton("Matikan timer", Modifier.fillMaxWidth(), Icons.Rounded.TimerOff) { vm.stopAfter(false) }
    }
}

/** 19 */
@Composable
fun TimerScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Timer tidur", Accent.sky, "Suara memudar 10 detik terakhir", onBack = back) {
        item {
            Box(Modifier.fillMaxWidth().entrance(0), contentAlignment = Alignment.Center) {
                Ring(if (s.sleepTotal > 0) s.sleepLeft / s.sleepTotal.toFloat() else 0f, Modifier.size(220.dp)) {
                    Text(
                        if (s.stopAfterSong) "1 lagu" else if (s.sleepLeft > 0) time(s.sleepLeft) else "Mati",
                        color = Accent.sky, style = MaterialTheme.typography.headlineLarge,
                    )
                }
            }
        }
        item { TimerControls(s, vm) }
    }
}

@Composable
fun SettingsScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    Screen("Pengaturan", Accent.iris, onBack = back) {
        item {
            GlassCard {
                SwitchItem("Lampu hias di Beranda", s.on("Lampu hias"), Icons.Rounded.Lightbulb) { vm.flip("Lampu hias") }
                Item("Pemutaran & Hi-Fi", icon = Icons.Rounded.HighQuality, onClick = { go(Route.HiFi) })
                Item("Equalizer", icon = Icons.Rounded.GraphicEq, onClick = { go(Route.EqBasic) })
                Item("Timer tidur", icon = Icons.Rounded.Bedtime, onClick = { go(Route.Timer) })
                Item("Pengaturan lirik", icon = Icons.Rounded.Lyrics, onClick = { go(Route.LyricSettings) })
                Item("Tampilan & performa", icon = Icons.Rounded.Palette, onClick = { go(Route.Appearance) })
            }
        }
        item { Heading("Data & uji streak") }
        item {
            GlassCard {
                Text("Streak sekarang: ${s.streak} hari. Tombol uji menimpa catatan harian.", color = muted())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Reset 0", Modifier.weight(1f)) { vm.setStreak(0) }
                    PillButton("Set 10", Modifier.weight(1f)) { vm.setStreak(10) }
                    PillButton("Set 50", Modifier.weight(1f)) { vm.setStreak(50) }
                }
            }
        }
    }
}
