package com.cyn.music.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

/** 01 */
@Composable
fun HomeScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) = Screen(
    "Cyn Music", subtitle = "Hai, Baskara!",
    actions = {
        RoundButton(Icons.Rounded.Notifications, "Notifikasi") { vm.notify("Belum ada notifikasi") }
        Spacer(Modifier.width(8.dp))
        RoundButton(Icons.Rounded.Person, "Profil") { go(Route.Me) }
    },
) {
    item {
        GlassCard(Modifier.entrance(0).pressable { go(Route.Stats) }) {
            Item("5 hari beruntun", "Contoh streak (DEMO)", Icons.Rounded.LocalFireDepartment) { Icon(Icons.Rounded.ChevronRight, null, tint = muted()) }
        }
    }
    item {
        GlassCard(Modifier.entrance(1)) {
            Heading("Putar sekarang", "Buka") { go(Route.Player) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Artwork(s.song.art, Modifier.size(112.dp), 18.dp)
                Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.song.title, color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium)
                    Text(s.song.artist, color = muted())
                    PillButton(if (s.playing) "Jeda" else "Putar", icon = if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, onClick = vm::toggle)
                }
            }
        }
    }
    item { Heading("Terakhir diputar", "Riwayat") { go(Route.History) } }
    item {
        Row(Modifier.entrance(2).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            (s.history.distinctBy { it.id }.ifEmpty { vm.songs.take(5) }).forEach { song ->
                Column(Modifier.width(104.dp).pressable { vm.play(song) }) {
                    Artwork(song.art, Modifier.size(104.dp), 16.dp)
                    Text(song.title, color = LocalCyn.current.text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
    item { PillButton("Temukan musik baru", Modifier.fillMaxWidth(), Icons.Rounded.Explore) { go(Route.Discover) } }
    item { DemoNote() }
}

/** 02 */
@Composable
fun DiscoverScreen(vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf("Akrab") }
    var mood by rememberSaveable { mutableStateOf("Senang") }
    val list = when (filter) {
        "Baru" -> vm.songs.takeLast(5).reversed()
        "Campur" -> vm.songs.filterIndexed { i, _ -> i % 2 == 0 }
        else -> vm.songs.take(5)
    }
    Screen("Temukan", onBack = back, actions = { RoundButton(Icons.Rounded.Search, "Cari") { go(Route.Search) } }) {
        item { Chips(listOf("Akrab", "Campur", "Baru"), filter) { filter = it } }
        item {
            Row(
                Modifier.fillMaxWidth().entrance(1).pressable { vm.playAll(list, true) }.liquidGlass()
                    .border(1.5.dp, Accent.amber.copy(.8f), RoundedCornerShape(LocalPrefs.current.radius.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(0, Modifier.size(96.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Kenalan baru", color = LocalCyn.current.text, style = MaterialTheme.typography.titleLarge)
                    Text("Acak pilihan demo untuk dicoba", color = muted())
                }
            }
        }
        item { Heading("Selera kamu") }
        list.forEachIndexed { i, song -> item(key = song.id) { SongRow(song, i + 1, { vm.playNext(song) }) { vm.play(song) } } }
        item { Heading("Suasana hati") }
        item { Chips(listOf("Senang", "Bersantai", "Perjalanan", "Mengisi energi"), mood) { mood = it; vm.playAll(vm.songs, true) } }
        listOf("Lagu jam segini" to 1, "Racikan pendengar" to 2, "Trending" to 3).forEach { (name, i) ->
            item { GlassCard { Item(name, "Koleksi contoh", Icons.Rounded.QueueMusic, { vm.playAll(vm.playlists[i].songs) }) { Icon(Icons.Rounded.PlayArrow, "Putar", tint = muted()) } } }
        }
        item { DemoNote("DEMO: urutan ini tetap, bukan rekomendasi personal") }
    }
}
