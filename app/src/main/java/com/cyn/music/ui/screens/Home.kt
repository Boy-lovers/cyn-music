package com.cyn.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.data.Prefs
import com.cyn.music.data.STREAK_SECONDS
import com.cyn.music.data.Stats
import com.cyn.music.designsystem.Amber
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.pressable
import com.cyn.music.model.Song
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.*
import java.util.Calendar

@Composable
private fun Lamps() {
    val colors = listOf(Color(0xFFFFD166), Color(0xFFEF476F), Color(0xFF06D6A0), Color(0xFF4CC9F0))
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val step = size.width / 16
        drawLine(Color.Gray.copy(.5f), Offset(0f, 2.dp.toPx()), Offset(size.width, 2.dp.toPx()), 1.dp.toPx())
        repeat(16) { i ->
            val bulb = Offset(step * i + step / 2, if (i % 2 == 0) 7.dp.toPx() else 10.dp.toPx())
            drawCircle(colors[i % 4].copy(.22f), 7.dp.toPx(), bulb)
            drawCircle(colors[i % 4], 3.dp.toPx(), bulb)
        }
    }
}

private fun LazyListScope.shelf(title: String, songs: List<Song>, vm: CynViewModel) {
    if (songs.isEmpty()) return
    item { Section(title, "Putar semua") { vm.playAll(songs) } }
    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs.take(12)) { song ->
                Column(Modifier.width(124.dp).pressable { vm.play(songs, song) }) {
                    Cover(song, Modifier.size(124.dp), 18.dp)
                    Text(song.title, color = Ink, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    Text(song.artist, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun HomeScreen(vm: CynViewModel, go: (String) -> Unit) {
    var taste by rememberSaveable { mutableIntStateOf(1) }
    var streakSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.loadFeed() }
    val streak by remember { derivedStateOf { Library.streak } }
    val today by remember { derivedStateOf { Library.todaySeconds } }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = if (hour < 11) "Selamat pagi" else if (hour < 15) "Selamat siang" else if (hour < 18) "Selamat sore" else "Selamat malam"
    val atThisHour = remember(vm.akrab) { Stats.topSongs(Library.events.filter { Stats.time(it).hour == hour }).firstOrNull() }
    val history = Library.history
    val picks = when (taste) {
        0 -> vm.akrab.ifEmpty { history }
        1 -> (vm.akrab.take(4) + vm.suggested).distinctBy { it.id }
        else -> vm.fresh
    }.take(6)

    Page(Amber) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("♪ Cyn Music", Modifier.weight(1f), color = Amber, style = MaterialTheme.typography.headlineMedium)
                Row(Modifier.pressable { streakSheet = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, "Streak", tint = flame(streak).second)
                    Text("$streak", color = Ink)
                }
                IconButton({ go("history") }) { Icon(Icons.Rounded.History, "Riwayat", tint = Ink) }
                IconButton({ go("settings") }) { Icon(Icons.Rounded.Settings, "Pengaturan", tint = Ink) }
            }
        }
        if (Prefs.lamps) item { Lamps() }
        item { Text("$greeting, ${Prefs.name}", color = Ink, style = MaterialTheme.typography.titleMedium) }
        item {
            Row(Modifier.fillMaxWidth().pressable { streakSheet = true }.panel().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(44.dp), tint = flame(streak).second)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("$streak hari beruntun · ${flame(streak).first}", color = Ink, style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { (today / STREAK_SECONDS.toFloat()).coerceAtMost(1f) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = flame(streak).second,
                    )
                    Text("Hari ini ${today.coerceAtMost(STREAK_SECONDS)} dari $STREAK_SECONDS detik", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        val now = vm.current ?: atThisHour ?: history.firstOrNull() ?: vm.trending.firstOrNull()
        if (now != null) {
            item {
                Row(Modifier.fillMaxWidth().panel().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(now, Modifier.size(104.dp), 18.dp)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(if (vm.current != null) "Putar sekarang" else "Lagu jam segini", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Text(now.title, color = Ink, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                        Text(now.artist, color = Muted, maxLines = 1)
                        Button({ if (vm.current == null) vm.play(listOf(now), now) else vm.toggle() }) {
                            Text(if (vm.playing) "Jeda" else "Putar")
                        }
                    }
                }
            }
        }
        item { Section("Selera kamu", "Putar") { vm.playAll(picks) } }
        item { Segmented(listOf("Akrab", "Campur", "Baru"), taste) { taste = it } }
        items(picks) { SongRow(it, picks, vm) }
        shelf("Terakhir diputar", history, vm)
        if (vm.feedLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        vm.feedError?.let { message ->
            item { Text("$message. Ketuk untuk coba lagi.", Modifier.pressable { vm.loadFeed(force = true) }, color = Muted) }
        }
        shelf("Kenalan baru", vm.discover, vm)
        shelf("Rekomendasi YouTube", vm.suggested, vm)
        if (Library.playlists.isNotEmpty()) {
            item { Section("Kumpulan kamu") }
            items(Library.playlists) { p -> NavRow(p.name, "${p.songs.size} lagu", Icons.Rounded.QueueMusic) { go("list:${p.id}") } }
        }
        shelf("Lagu trending", vm.trending, vm)
    }
    if (streakSheet) StreakSheet { streakSheet = false }
}

@Composable
fun SearchScreen(vm: CynViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { vm.search(query) }
    Page(Color(0xFF8C93F5)) {
        item { Text("Cari", color = Ink, style = MaterialTheme.typography.headlineMedium) }
        item {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                placeholder = { Text("Artis atau judul lagu…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Hapus") } },
            )
        }
        if (query.isBlank()) {
            if (Library.searches.isNotEmpty()) item { Section("Pencarian kamu") }
            items(Library.searches) { old -> NavRow(old, icon = Icons.Rounded.History) { query = old } }
        } else {
            if (vm.searching) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            vm.searchError?.let { message -> item { Text(message, color = Color(0xFFFF8A80)) } }
            if (!vm.searching && vm.searchError == null && vm.results.isEmpty()) item { Text("Tidak ada hasil.", color = Muted) }
            items(vm.results) { SongRow(it, vm.results, vm) }
        }
    }
}
