@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.data.Prefs
import com.cyn.music.data.Stats
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.Panel
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun flame(streak: Int): Pair<String, Color> = when {
    streak >= 50 -> "Api Biru" to Color(0xFF3B82F6)
    streak >= 10 -> "Api Ungu" to Color(0xFFA855F7)
    streak >= 7 -> "Pelita" to Color(0xFFFF8C24)
    else -> "Lilin" to Color(0xFFFF8C24)
}

@Composable
fun StreakSheet(close: () -> Unit) {
    val streak = Library.streak
    val (name, color) = flame(streak)
    val goal = if (streak < 7) 7 else if (streak < 10) 10 else if (streak < 50) 50 else 0
    ModalBottomSheet(close, containerColor = Panel) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.LocalFireDepartment, name, Modifier.size(96.dp), tint = color)
            Text("$streak hari beruntun · $name", color = Ink, style = MaterialTheme.typography.titleMedium)
            Text(if (goal > 0) "${goal - streak} hari lagi ke tingkat berikutnya" else "Tingkat tertinggi", color = Muted)
            Text("Terpanjang ${Stats.longest(Library.days)} hari · Minimal 2 menit per hari", color = Muted)
            Text("Alat uji (menimpa catatan harian)", color = Muted, style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ Library.setStreak(0) }) { Text("Reset 0") }
                OutlinedButton({ Library.setStreak(10) }) { Text("Set 10") }
                OutlinedButton({ Library.setStreak(50) }) { Text("Set 50") }
            }
        }
    }
}

@Composable
fun MeScreen(go: (String) -> Unit) {
    var sheet by remember { mutableStateOf(false) }
    val today = Library.todaySeconds
    val week = Stats.buckets(Library.events, 1, LocalDate.now())
    Page(Color(0xFF45E6A8)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).background(Color(0xFF2E7D5B), CircleShape), contentAlignment = Alignment.Center) {
                    Text(Prefs.name.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Text(Prefs.name, Modifier.weight(1f).padding(start = 12.dp), color = Ink, style = MaterialTheme.typography.titleMedium)
                IconButton({ go("settings") }) { Icon(Icons.Rounded.Settings, "Pengaturan", tint = Ink) }
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Ring(today / 1800f, Modifier.size(210.dp), "${today / 60} mnt", "hari ini · target 30")
            }
        }
        item {
            Column(Modifier.panel().padding(16.dp)) {
                NavRow("${Library.streak} hari beruntun", flame(Library.streak).first, Icons.Rounded.LocalFireDepartment) { sheet = true }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().panel().padding(16.dp)) {
                Text("Pekan ini · ${week.sum() / 60} menit", color = Ink)
                Bars(week, Modifier.fillMaxWidth().height(90.dp).padding(top = 10.dp))
            }
        }
        item {
            Column(Modifier.panel().padding(horizontal = 16.dp, vertical = 6.dp)) {
                NavRow("Statistik", icon = Icons.Rounded.BarChart) { go("stats") }
                NavRow("Riwayat", icon = Icons.Rounded.History) { go("history") }
                NavRow("Kilas Balik", icon = Icons.Rounded.AutoStories) { go("recap") }
            }
        }
    }
    if (sheet) StreakSheet { sheet = false }
}

@Composable
fun StatsScreen(vm: CynViewModel, back: () -> Unit) {
    var period by rememberSaveable { mutableIntStateOf(1) }
    val events = Library.events
    val values = Stats.buckets(events, period, LocalDate.now())
    val songs = Stats.topSongs(events).take(8)
    Page(Color(0xFF5CC8F5)) {
        item { TopBar("Statistik", back) }
        item { Segmented(listOf("Hari", "Pekan", "Bulan"), period) { period = it } }
        item {
            Column(Modifier.fillMaxWidth().panel().padding(16.dp)) {
                Text("${values.sum() / 60} menit didengar", color = Ink, style = MaterialTheme.typography.headlineMedium)
                Bars(values, Modifier.fillMaxWidth().height(140.dp).padding(top = 12.dp))
                Text(listOf("Jam 00 sampai 23", "7 hari terakhir", "4 pekan terakhir")[period], color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().panel().padding(16.dp)) {
                Text("Pola jam dengar", color = Ink)
                Bars(Stats.byHour(events), Modifier.fillMaxWidth().height(90.dp).padding(top = 10.dp))
                Text("Jam 00 sampai 23", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
        item { Section("Artis teratas") }
        items(Stats.topArtists(events).take(5)) { Text(it, color = Ink) }
        item { Section("Lagu teratas") }
        items(songs) { SongRow(it, songs, vm) }
    }
}

@Composable
fun HistoryScreen(vm: CynViewModel, back: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = Library.history.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    val format = DateTimeFormatter.ofPattern("d MMM, HH.mm", Locale("id", "ID"))
    val lastPlayed = Library.events.associate { it.song.id to Stats.time(it).format(format) }
    Page(Color(0xFFFF3B5C)) {
        item { TopBar("Riwayat", back) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Cari di riwayat…") }) }
        if (shown.isEmpty()) item { Text("Belum ada riwayat.", color = Muted) }
        items(shown) { song ->
            lastPlayed[song.id]?.let { Text(it, color = Muted, style = MaterialTheme.typography.labelSmall) }
            SongRow(song, shown, vm)
        }
    }
}
