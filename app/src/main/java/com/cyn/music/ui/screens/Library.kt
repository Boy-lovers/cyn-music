package com.cyn.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.*

@Composable
fun LibraryScreen(vm: CynViewModel, go: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    Page(Color(0xFF45E6A8)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pustaka", Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.headlineMedium)
                TapIcon({ naming = true }) { Icon(Icons.Rounded.Add, "Playlist baru", tint = Ink) }
            }
        }
        item { Segmented(listOf("Semua", "Playlist", "Artis", "Favorit"), tab) { tab = it } }
        if (tab == 0) {
            item {
                Column(Modifier.panel().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    NavRow("Lagu disukai", "${Library.favorites.size} lagu", Icons.Rounded.Favorite) { go("list:fav") }
                    NavRow("Riwayat putar", "${Library.history.size} lagu", Icons.Rounded.History) { go("history") }
                    NavRow("Lagu di ponsel", "Izin diminta saat dibuka", Icons.Rounded.PhoneAndroid) { go("local") }
                }
            }
        }
        if (tab <= 1) {
            item { Section("Playlist kamu", "+ Baru") { naming = true } }
            if (Library.playlists.isEmpty()) item { Text("Belum ada playlist.", color = Muted) }
            items(Library.playlists) { p -> NavRow(p.name, "${p.songs.size} lagu", Icons.Rounded.QueueMusic) { go("list:${p.id}") } }
        }
        if (tab == 2) {
            val artists = (Library.favorites + Library.history).distinctBy { it.id }.groupBy { it.artist }.toList()
            if (artists.isEmpty()) item { Text("Belum ada artis. Putar lagu dulu.", color = Muted) }
            items(artists) { entry -> NavRow(entry.first, "${entry.second.size} lagu", Icons.Rounded.Person) { vm.playAll(entry.second) } }
        }
        if (tab == 3) {
            if (Library.favorites.isEmpty()) item { Text("Ketuk hati di pemutar untuk menyimpan lagu.", color = Muted) }
            items(Library.favorites) { SongRow(it, Library.favorites, vm) }
        }
    }
    if (naming) {
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text("Playlist baru") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Nama playlist") }) },
            confirmButton = {
                FlatButton({
                    Library.createPlaylist(name.trim())
                    name = ""
                    naming = false
                }, enabled = name.isNotBlank()) { Text("Buat") }
            },
            dismissButton = { FlatButton({ naming = false }) { Text("Batal") } },
        )
    }
}

@Composable
fun PlaylistScreen(id: String, vm: CynViewModel, back: () -> Unit) {
    val playlist = Library.playlists.firstOrNull { it.id == id }
    val songs = if (id == "fav") Library.favorites else playlist?.songs.orEmpty()
    Page(Color(0xFFFFA63D)) {
        item { TopBar(if (id == "fav") "Lagu disukai" else playlist?.name ?: "Playlist", back) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolidButton({ vm.playAll(songs) }) { Text("Putar") }
                LineButton({ vm.playAll(songs.shuffled()) }) { Text("Acak") }
                if (playlist != null) {
                    FlatButton({ Library.deletePlaylist(id); back() }) { Text("Hapus playlist") }
                }
            }
        }
        if (songs.isEmpty()) item { Text("Belum ada lagu. Tambahkan lewat menu titik tiga pada lagu.", color = Muted) }
        items(songs) { SongRow(it, songs, vm) }
    }
}

@Composable
fun LocalScreen(vm: CynViewModel, back: () -> Unit) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) }
    var short by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(granted, short) {
        if (granted) {
            vm.includeShort = short
            vm.scan()
        }
    }
    Page(Color(0xFF5CC8F5)) {
        item { TopBar("Lagu di ponsel", back) }
        if (!granted) {
            item { Text("Cyn Music perlu izin membaca audio untuk menampilkan lagu di ponsel.", color = Muted) }
            item { SolidButton({ ask.launch(permission) }) { Text("Beri izin") } }
        } else {
            item { SwitchRow("Tampilkan voice note & audio pendek", short) { short = it } }
            if (vm.local.isEmpty()) item { Text("Tidak ada lagu ditemukan.", color = Muted) }
            items(vm.local) { SongRow(it, vm.local, vm) }
        }
    }
}
