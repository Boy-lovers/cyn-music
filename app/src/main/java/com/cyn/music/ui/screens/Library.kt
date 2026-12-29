@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.cyn.music.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onDone() }),
    )
}

/** 03 */
@Composable
fun SearchScreen(s: CynState, vm: CynViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var assistant by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(query) { vm.search(query) }
    Screen("Cari", Accent.iris, "Lagu dan artis dari YouTube") {
        item { Field(query, "Artis atau judul lagu…", { query = it }) { vm.remember(query) } }
        if (query.isNotBlank()) {
            if (s.searching) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            s.searchError?.let { item { GlassCard { Item(it) } } }
            if (!s.searching && s.searchError == null && s.results.isEmpty()) item { Note("Tidak ada hasil.") }
            s.results.forEach { song ->
                item(key = song.id) { SongRow(song, onMore = { vm.playNext(song) }) { vm.remember(query); vm.play(song, s.results) } }
            }
        } else {
            item {
                GlassCard(Modifier.entrance(1).pressable { assistant = true }) {
                    Item("Tanya Cyn Music", "Perintah cepat: putar, jeda, timer", Icons.Rounded.AutoAwesome)
                }
            }
            if (s.library.searches.isNotEmpty()) {
                item { Heading("Pencarian terakhir", "Hapus") { vm.forgetSearches() } }
                s.library.searches.forEach { q -> item { Item(q, icon = Icons.Rounded.History, onClick = { query = q }) } }
            }
        }
    }
    if (assistant) {
        ModalBottomSheet({ assistant = false }, containerColor = LocalCyn.current.surface) {
            var command by remember { mutableStateOf("") }
            var reply by remember { mutableStateOf("Mau dengar apa?") }
            val send = { if (command.isNotBlank()) { vm.ask(command) { reply = it }; command = "" } }
            Column(Modifier.padding(20.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tanya Cyn Music", style = MaterialTheme.typography.titleLarge)
                Text(reply, color = muted())
                Field(command, "Contoh: putar lagu santai", { command = it }) { send() }
                PillButton("Kirim", Modifier.fillMaxWidth(), Icons.Rounded.Send) { send() }
            }
        }
    }
}

/** 04 */
@Composable
fun LibraryScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    var pinning by remember { mutableStateOf(false) }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.scanLocal() else vm.notify("Izin musik ditolak")
    }
    LaunchedEffect(Unit) { vm.scanLocal() }
    val open = { id: String -> vm.open(id); go(Route.Playlist) }
    val mine = vm.collection("mine").second
    val cached = remember(s.library.events.size) { vm.collection("cache").second.size }
    Screen("Pustaka", Accent.mint, actions = {
        RoundButton(Icons.Rounded.Add, "Buat playlist") { vm.createPlaylist("Playlist ${s.library.playlists.size + 1}") }
    }) {
        item { Field(filter, "Judul, artis, atau playlist", { filter = it }) }
        if (filter.isNotBlank()) {
            mine.filter { it.title.contains(filter, true) || it.artist.contains(filter, true) }
                .forEach { song -> item(key = "f" + song.id) { SongRow(song) { vm.play(song, mine) } } }
            s.library.playlists.filter { it.name.contains(filter, true) }
                .forEach { p -> item(key = p.id) { Item(p.name, "Playlist", Icons.Rounded.QueueMusic, { open(p.id) }) } }
        } else {
            item { Heading("Disematkan") }
            item {
                val pinned = s.library.playlists.filter { it.pinned }
                val cards = listOf("fav" to "Favorit kamu") + pinned.map { it.id to it.name }
                Column(Modifier.entrance(1), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    (cards + ("" to "Sematkan")).chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { (id, name) ->
                                val shape = RoundedCornerShape(18.dp)
                                val frame = if (id.isEmpty()) Modifier.border(BorderStroke(1.dp, LocalCyn.current.muted.copy(.5f)), shape) else Modifier.liquidGlass(shape)
                                Column(
                                    Modifier.weight(1f).height(120.dp).pressable { if (id.isEmpty()) pinning = true else open(id) }.then(frame).padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Icon(if (id.isEmpty()) Icons.Rounded.Add else if (id == "fav") Icons.Rounded.Favorite else Icons.Rounded.PushPin, null, tint = LocalCyn.current.text)
                                    Text(name, color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                GlassCard(Modifier.entrance(2)) {
                    Item("Lagu kamu", "${mine.size} lagu", Icons.Rounded.MusicNote, { open("mine") })
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(true, false).forEach { primary ->
                            Row(
                                Modifier.weight(1f).pressable { vm.playAll(mine, !primary) }
                                    .background(if (primary) Color.White else Color(0xFF23262E), CircleShape).padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                val ink = if (primary) Color.Black else Color.White
                                Icon(if (primary) Icons.Rounded.PlayArrow else Icons.Rounded.Shuffle, null, Modifier.size(20.dp), tint = ink)
                                Text(if (primary) " Putar" else " Acak", color = ink, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            item {
                GlassCard {
                    Item("Tanpa internet", "${s.localSongs.size} file di ponsel", Icons.Rounded.PhoneAndroid, {
                        if (s.localSongs.isEmpty()) launcher.launch(permission)
                        open("local")
                    })
                    Item("Lagu di cache", "$cached lagu tersimpan utuh", Icons.Rounded.CloudDone, { open("cache") })
                }
            }
            item { Heading("Yang kamu simpan") }
            if (s.library.playlists.isEmpty()) item { Note("Belum ada playlist. Tekan + untuk membuat.") }
            s.library.playlists.forEach { p ->
                item(key = p.id) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Item(p.name, "${p.songs.size} lagu", Icons.Rounded.QueueMusic, { open(p.id) }) }
                        IconButton({ vm.pin(p.id) }) { Icon(Icons.Rounded.PushPin, "Sematkan", tint = if (p.pinned) LocalCyn.current.accent else muted()) }
                        IconButton({ vm.deletePlaylist(p.id) }) { Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = muted()) }
                    }
                }
            }
        }
    }
    if (pinning) {
        AlertDialog(
            onDismissRequest = { pinning = false },
            title = { Text("Sematkan playlist") },
            text = {
                Column {
                    val rest = s.library.playlists.filterNot { it.pinned }
                    if (rest.isEmpty()) Text("Buat playlist dulu lewat tombol +.")
                    rest.forEach { p -> TextButton({ vm.pin(p.id); pinning = false }) { Text(p.name) } }
                }
            },
            confirmButton = { TextButton({ pinning = false }) { Text("Tutup") } },
        )
    }
}

/** 05 */
@Composable
fun PlaylistScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    val (name, songs) = remember(s.selectedPlaylist, s.library.favorites, s.library.playlists, s.localSongs, s.library.events.size) {
        vm.collection(s.selectedPlaylist)
    }
    Screen(name, Accent.amber, "${songs.size} lagu", onBack = back) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Putar", Modifier.weight(1f), Icons.Rounded.PlayArrow) { vm.playAll(songs) }
                PillButton("Acak", Modifier.weight(1f), Icons.Rounded.Shuffle) { vm.playAll(songs, true) }
            }
        }
        if (songs.isEmpty()) item { Note("Belum ada lagu. Tambahkan lewat menu di pemutar.") }
        songs.forEach { song -> item(key = song.id) { SongRow(song, onMore = { vm.playNext(song) }) { vm.play(song, songs) } } }
    }
}
