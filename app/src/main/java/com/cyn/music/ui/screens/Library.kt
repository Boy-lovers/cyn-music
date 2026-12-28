package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

@Composable
fun Field(value: String, hint: String, onChange: (String) -> Unit, onDone: () -> Unit = {}) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
        placeholder = { Text(hint) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

/** 03 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(vm: CynViewModel, go: (Route) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var recent by rememberSaveable { mutableStateOf(listOf<String>()) }
    var assistant by rememberSaveable { mutableStateOf(false) }
    val hits = if (query.isBlank()) emptyList() else vm.songs.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    Screen("Cari", Accent.iris, "Jelajahi musik & podcast") {
        item { Field(query, "Artis, lagu, atau podcast…", { query = it }) { if (query.isNotBlank()) recent = (listOf(query) + recent).distinct().take(5) } }
        if (query.isNotBlank()) {
            if (hits.isEmpty()) item { GlassCard { Item("Tidak ada hasil", "Coba judul atau artis lain. Katalog demo belum berisi podcast.") } }
            hits.forEach { song -> item(key = song.id) { SongRow(song) { vm.play(song) } } }
        } else {
            item {
                Row(
                    Modifier.fillMaxWidth().entrance(1).pressable { assistant = true }
                        .liquidGlass(tint = Accent.iris.copy(.25f)).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFE9F29B))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text("Tanya Cyn Music", color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium)
                        Text("Asisten musik (perintah lokal, mode demo)", color = muted(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Column(Modifier.entrance(2), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Category("Suasana & gaya", Icons.Rounded.MusicNote, Color(0xFFB0388F), Color(0xFF5B2A8C)) { go(Route.Discover) }
                        Category("Tangga lagu", Icons.Rounded.TrendingUp, Color(0xFF22A86A), Color(0xFF12705F)) { vm.playAll(vm.songs) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Category("Rilis baru", Icons.Rounded.EventAvailable, Color(0xFFD97A1E), Color(0xFFA8452A)) { vm.playAll(vm.songs.reversed()) }
                        Category("Sudah kamu dengar", Icons.Rounded.Headphones, Color(0xFF3E6DB5), Color(0xFF473A8E)) { go(Route.History) }
                    }
                }
            }
            item { Heading("Trending") }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Rindu", "Senja", "Jakarta").forEach { PillButton("#$it") { query = it } }
                }
            }
            if (recent.isNotEmpty()) {
                item { Heading("Pencarian terakhir", "Hapus") { recent = emptyList() } }
                recent.forEach { item { Item(it, icon = Icons.Rounded.History, onClick = { query = it }) } }
            }
        }
    }
    if (assistant) {
        ModalBottomSheet({ assistant = false }, containerColor = LocalCyn.current.surface) {
            var command by remember { mutableStateOf("") }
            var reply by remember { mutableStateOf("Mau dengar apa?") }
            val send = { if (command.isNotBlank()) { reply = vm.ask(command); command = "" } }
            Column(Modifier.padding(20.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tanya Cyn Music", style = MaterialTheme.typography.titleLarge)
                Text(reply, color = muted())
                Chips(listOf("Lagu santai", "Timer 30 menit", "Putar monolog"), "") { reply = vm.ask(it) }
                Field(command, "Tulis perintah…", { command = it }) { send() }
                PillButton("Kirim", Modifier.fillMaxWidth(), Icons.Rounded.Send) { send() }
            }
        }
    }
}

@Composable
private fun RowScope.Category(name: String, icon: ImageVector, a: Color, b: Color, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).height(116.dp).pressable(onClick = onClick).liquidGlass(tint = Color.Transparent)
            .background(Brush.linearGradient(listOf(a, b))).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = Color.White)
        Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
}

/** 04 */
@Composable
fun LibraryScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val favorites = vm.songs.filter { it.id in s.favorites }
    val open = { id: String -> vm.set { copy(selectedPlaylist = id) }; go(Route.Playlist) }
    Screen("Pustaka", Accent.mint, actions = {
        RoundButton(Icons.Rounded.Add, "Buat playlist") { vm.notify("Pembuatan playlist menyusul bersama database") }
        Spacer(Modifier.width(8.dp))
        RoundButton(Icons.Rounded.Tune, "Pengaturan audio") { go(Route.HiFi) }
    }) {
        item { Segmented(listOf("Semua", "Playlist", "Artis", "Album"), tab) { tab = it } }
        if (tab == 0) {
            item {
                GlassCard(Modifier.entrance(1)) {
                    Item("Lagu kamu", "${favorites.size} lagu favorit", Icons.Rounded.MusicNote)
                    val list = favorites.ifEmpty { vm.songs }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton("Putar", Modifier.weight(1f), Icons.Rounded.PlayArrow) { vm.playAll(list) }
                        PillButton("Acak", Modifier.weight(1f), Icons.Rounded.Shuffle) { vm.playAll(list, true) }
                    }
                }
            }
            item { Item("Tanpa internet", "Unduhan belum tersedia", Icons.Rounded.CloudDownload, { vm.notify("Unduhan menunggu penyedia berizin") }) }
            item { Item("Lagu di cache", "Belum ada cache (0 dari 2 GB)", Icons.Rounded.Storage, { vm.notify("Cache masih kosong") }) }
        }
        if (tab <= 1) vm.playlists.forEach { p ->
            item(key = p.id) {
                Row(Modifier.fillMaxWidth().pressable { open(p.id) }, verticalAlignment = Alignment.CenterVertically) {
                    Artwork(p.art, Modifier.size(56.dp))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) { Item(p.name, "${p.songs.size} lagu") }
                    Icon(Icons.Rounded.BookmarkBorder, null, tint = muted())
                }
            }
        }
        if (tab == 2) vm.songs.groupBy { it.artist }.forEach { (artist, list) ->
            item { Item(artist, "${list.size} lagu", Icons.Rounded.Person, { vm.playAll(list) }) }
        }
        if (tab == 3) item { Item("Belum ada album", "Album muncul setelah sumber musik tersambung", Icons.Rounded.Album) }
        item { DemoNote() }
    }
}

/** 05 */
@Composable
fun PlaylistScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    val p = vm.playlists.first { it.id == s.selectedPlaylist }
    val liked = "playlist:${p.id}"
    Screen("Detail playlist", Accent.amber, onBack = back, actions = { RoundButton(Icons.Rounded.Search, "Cari") { go(Route.Search) } }) {
        item {
            Column(Modifier.fillMaxWidth().entrance(0), horizontalAlignment = Alignment.CenterHorizontally) {
                Artwork(p.art, Modifier.size(210.dp), 20.dp)
                Spacer(Modifier.height(14.dp))
                Text(p.name, color = LocalCyn.current.text, style = MaterialTheme.typography.headlineMedium)
                Text("Playlist contoh · ${p.songs.sumOf { it.durationSec } / 60} menit", color = muted())
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("Putar", Modifier.weight(1f), Icons.Rounded.PlayArrow) { vm.playAll(p.songs) }
                PillButton("Acak", Modifier.weight(1f), Icons.Rounded.Shuffle) { vm.playAll(p.songs, true) }
                RoundButton(if (liked in s.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka") { vm.favorite(liked) }
                RoundButton(Icons.Rounded.Download, "Unduh") { vm.notify("Unduhan menunggu penyedia berizin") }
            }
        }
        p.songs.forEachIndexed { i, song ->
            item(key = song.id) { SongRow(song, i + 1, { vm.play(song, p.songs); go(Route.Options) }) { vm.play(song, p.songs) } }
        }
        item { DemoNote() }
    }
}
