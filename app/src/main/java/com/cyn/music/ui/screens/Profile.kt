package com.cyn.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

@Composable
fun Ring(progress: Float, modifier: Modifier, center: @Composable () -> Unit) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(600), label = "ring")
    val track = LocalCyn.current.line
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = stroke)
            drawArc(Brush.linearGradient(listOf(Accent.mint, Accent.sky)), -90f, 360f * p, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { center() }
    }
}

/** 11 */
@Composable
fun MeScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    Screen("Kamu", Accent.mint, actions = { RoundButton(Icons.Rounded.Notifications, "Notifikasi") { vm.notify("Belum ada notifikasi") } }) {
        item {
            Column(Modifier.fillMaxWidth().entrance(0), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(96.dp).liquidGlass(CircleShape, tint = Accent.mint.copy(.25f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, "Foto profil", Modifier.size(52.dp), tint = LocalCyn.current.text)
                }
                Text("@baskara_cyn", color = LocalCyn.current.text, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Dengar bersama", icon = Icons.Rounded.Headphones) { vm.notify("Perlu backend realtime") }
                    PillButton("Titik temu", icon = Icons.Rounded.Place) { vm.notify("Perlu backend realtime") }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Ring(s.sessionSec / (30f * 60f), Modifier.size(220.dp)) {
                    Text("Sesi ini", color = muted())
                    Text("${s.sessionSec / 60} mnt", color = LocalCyn.current.text, style = MaterialTheme.typography.headlineLarge)
                    Text("Target 30 menit (simulasi)", color = muted(), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            GlassCard(Modifier.entrance(2)) {
                Item("Statistik", icon = Icons.Rounded.BarChart, onClick = { go(Route.Stats) })
                Item("Riwayat", icon = Icons.Rounded.History, onClick = { go(Route.History) })
                Item("Kilas balik", icon = Icons.Rounded.AutoStories, onClick = { go(Route.Recap) })
                Item("Tebak lagu", "Perlu klip berlisensi", Icons.Rounded.MusicNote, { vm.notify("Belum tersedia") })
                Item("Equalizer", icon = Icons.Rounded.GraphicEq, onClick = { go(Route.EqBasic) })
                Item("Pemutaran & Hi-Fi", icon = Icons.Rounded.HighQuality, onClick = { go(Route.HiFi) })
                Item("Timer tidur & rutinitas", icon = Icons.Rounded.Bedtime, onClick = { go(Route.Timer) })
                Item("Pengaturan lirik", icon = Icons.Rounded.Lyrics, onClick = { go(Route.LyricSettings) })
                Item("Tampilan & performa", icon = Icons.Rounded.Palette, onClick = { go(Route.Appearance) })
            }
        }
        item { PillButton(if (showMap) "Tutup daftar layar" else "Lihat semua 25 layar", Modifier.fillMaxWidth(), Icons.Rounded.Apps) { showMap = !showMap } }
        if (showMap) Route.entries.forEach { r ->
            item { Item("%02d  %s".format(r.ordinal + 1, r.label), onClick = { go(r) }) }
        }
    }
}

/** 12 */
@Composable
fun StatsScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    var period by rememberSaveable { mutableIntStateOf(1) }
    val total = listOf(48, 275, 1180, 9430)[period]
    val bars = listOf(
        listOf(.1f, .3f, .7f, .4f, .9f, .5f),
        listOf(.3f, .45f, .35f, .65f, .6f, 1f, .4f),
        listOf(.5f, .7f, .85f, .6f),
        listOf(.4f, .5f, .45f, .6f, .7f, .65f, .8f, .75f, .9f, .7f, .85f, 1f),
    )[period]
    val labels = listOf("00  04  08  12  16  20", "Sen · Sel · Rab · Kam · Jum · Sab · Min", "Minggu 1 sampai 4", "Januari sampai Desember")[period]
    Screen("Statistik", Accent.sky, onBack = back) {
        item { Segmented(listOf("Hari", "Pekan", "Bulan", "Tahun"), period) { period = it } }
        item {
            GlassCard(Modifier.entrance(1)) {
                Text("$total menit didengar", color = LocalCyn.current.text, style = MaterialTheme.typography.headlineMedium)
                DemoNote("Angka contoh. Sesi ini: ${s.sessionSec / 60} menit simulasi.")
                androidx.compose.runtime.key(period) { Bars(bars, Modifier.fillMaxWidth().height(150.dp)) }
                Text(labels, color = muted(), style = MaterialTheme.typography.labelSmall)
            }
        }
        item {
            GlassCard(Modifier.entrance(2)) {
                Heading("Pola dengar per jam")
                Bars(List(24) { listOf(.2f, .1f, .1f, .5f, .9f, .6f, .8f, .4f)[it / 3] * (1f - (it % 3) * .15f) }, Modifier.fillMaxWidth().height(100.dp), Accent.aqua)
                Text("00 sampai 23", color = muted(), style = MaterialTheme.typography.labelSmall)
            }
        }
        item { Heading("Lagu teratas (contoh)") }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                vm.songs.take(5).forEachIndexed { i, song ->
                    Column(Modifier.width(104.dp).pressable { vm.play(song) }) {
                        Artwork(song.art, Modifier.size(104.dp))
                        Text("#${i + 1} ${song.title}", color = LocalCyn.current.text, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** 13 */
@Composable
fun HistoryScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = s.history.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    Screen("Riwayat", Accent.coral, onBack = back) {
        item { Field(query, "Cari di riwayat…", { query = it }) }
        item { Heading("Sesi ini") }
        if (list.isEmpty()) item {
            GlassCard {
                Item(if (s.history.isEmpty()) "Belum ada riwayat" else "Tidak ditemukan", "Lagu yang kamu putar muncul di sini")
                PillButton("Putar lagu demo", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) { vm.playAll(vm.songs) }
            }
        }
        list.forEach { song -> item { SongRow(song) { vm.play(song) } } }
    }
}
