package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.designsystem.Amber
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.pressable
import com.cyn.music.model.Song
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.Cover
import java.util.Calendar

private fun Modifier.card(): Modifier = this.background(Color(0xFF16181E), RoundedCornerShape(22.dp))

@Composable
private fun Page(glow: Color, content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(glow.copy(.14f), Color.Transparent), endY = 900f))
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 200.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
private fun Title(text: String, color: Color = Color.White) {
    Text(text, color = color, style = MaterialTheme.typography.headlineMedium)
}

@Composable
private fun SongRow(song: Song, list: List<Song>, vm: CynViewModel) {
    Row(Modifier.fillMaxWidth().pressable { vm.play(list, song) }, verticalAlignment = Alignment.CenterVertically) {
        Cover(song, Modifier.size(54.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(song.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        IconButton({ vm.playNext(song) }) { Icon(Icons.Rounded.PlaylistAdd, "Putar setelah ini", tint = Muted) }
    }
}

@Composable
fun HomeScreen(vm: CynViewModel, openSearch: () -> Unit) {
    val history = Library.history
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = if (hour < 11) "Selamat pagi" else if (hour < 15) "Selamat siang" else if (hour < 18) "Selamat sore" else "Selamat malam"
    Page(Amber) {
        item { Title("♪ Cyn Music", Amber) }
        item { Text(greeting, color = Color.White, style = MaterialTheme.typography.titleMedium) }
        val now = vm.current ?: history.firstOrNull()
        if (now == null) {
            item {
                Column(Modifier.fillMaxWidth().pressable(openSearch).card().padding(20.dp)) {
                    Text("Belum ada lagu", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Ketuk untuk mencari lagu pertamamu.", color = Muted)
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth().card().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(now, Modifier.size(110.dp), 18.dp)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text("Putar sekarang", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Text(now.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                        Text(now.artist, color = Muted, maxLines = 1)
                        Button({ if (vm.current == null) vm.play(history, now) else vm.toggle() }) {
                            Text(if (vm.playing) "Jeda" else "Putar")
                        }
                    }
                }
            }
        }
        if (history.isNotEmpty()) {
            item { Text("Terakhir diputar", color = Color.White, style = MaterialTheme.typography.titleMedium) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(history.take(12)) { song ->
                        Column(Modifier.width(108.dp).pressable { vm.play(history, song) }) {
                            Cover(song, Modifier.size(108.dp), 16.dp)
                            Text(song.title, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
            items(history.take(20)) { SongRow(it, history, vm) }
        }
    }
}

@Composable
fun SearchScreen(vm: CynViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { vm.search(query) }
    Page(Color(0xFF8C93F5)) {
        item { Title("Cari") }
        item {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                placeholder = { Text("Artis atau judul lagu…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Hapus") } },
            )
        }
        if (query.isBlank()) {
            if (Library.searches.isNotEmpty()) item { Text("Pencarian kamu", color = Color.White, style = MaterialTheme.typography.titleMedium) }
            items(Library.searches) { old ->
                Text(old, Modifier.fillMaxWidth().pressable { query = old }.padding(vertical = 10.dp), color = Color.White)
            }
        } else {
            if (vm.searching) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            vm.searchError?.let { message -> item { Text(message, color = Color(0xFFFF8A80)) } }
            if (!vm.searching && vm.searchError == null && vm.results.isEmpty()) item { Text("Tidak ada hasil.", color = Muted) }
            items(vm.results) { SongRow(it, vm.results, vm) }
        }
    }
}

@Composable
fun LibraryScreen(vm: CynViewModel) {
    LaunchedEffect(Unit) { vm.scan() }
    val favorites = Library.favorites
    Page(Color(0xFF45E6A8)) {
        item { Title("Pustaka") }
        item { Text("Favorit kamu · ${favorites.size}", color = Color.White, style = MaterialTheme.typography.titleMedium) }
        if (favorites.isEmpty()) item { Text("Ketuk hati di pemutar untuk menyimpan lagu.", color = Muted) }
        items(favorites) { SongRow(it, favorites, vm) }
        item { Text("Lagu di ponsel · ${vm.local.size}", color = Color.White, style = MaterialTheme.typography.titleMedium) }
        if (vm.local.isEmpty()) {
            item { Text("Belum terbaca. Pastikan izin musik diberikan, lalu ketuk untuk memindai ulang.", Modifier.pressable { vm.scan() }, color = Muted) }
        }
        items(vm.local) { SongRow(it, vm.local, vm) }
    }
}

@Composable
fun MeScreen() {
    Page(Color(0xFF45E6A8)) {
        item { Title("Kamu") }
        item {
            Column(Modifier.fillMaxWidth().card().padding(20.dp)) {
                Text("${Library.history.size} lagu di riwayat", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text("Streak, statistik, dan Kilas Balik hadir di Tahap 2.", color = Muted)
            }
        }
    }
}
