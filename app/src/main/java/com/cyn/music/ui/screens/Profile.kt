package com.cyn.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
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
import com.cyn.music.data.Stats
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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

@Composable
private fun RowScope.Tile(title: String, value: String, onClick: () -> Unit) {
    Column(Modifier.weight(1f).height(104.dp).pressable(onClick = onClick).liquidGlass().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = muted(), style = MaterialTheme.typography.labelMedium)
        Text(value, color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium, maxLines = 2)
    }
}

/** 11 */
@Composable
fun MeScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) {
    val events = s.library.events
    val week = Stats.buckets(events, 1, LocalDate.now()).sum() / 60
    Screen("Kamu", Accent.mint, actions = { RoundButton(Icons.Rounded.Settings, "Pengaturan") { go(Route.Settings) } }) {
        item {
            Column(Modifier.fillMaxWidth().entrance(0), horizontalAlignment = Alignment.CenterHorizontally) {
                Ring(s.todaySeconds / 1800f, Modifier.size(220.dp)) {
                    Text("Hari ini", color = muted())
                    Text("${s.todaySeconds / 60} mnt", color = LocalCyn.current.text, style = MaterialTheme.typography.headlineLarge)
                    Note("target 30 menit")
                }
            }
        }
        item { Heading("Aktivitas") }
        item {
            Column(Modifier.entrance(1), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("Pekan ini", "$week menit") { go(Route.Stats) }
                    Tile("Streak", "${s.streak} hari") { go(Route.Stats) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("Lagu teratas", Stats.topSongs(events).firstOrNull()?.title ?: "Belum ada") { go(Route.History) }
                    Tile("Artis teratas", Stats.topArtists(events).firstOrNull() ?: "Belum ada") { go(Route.Stats) }
                }
            }
        }
        item {
            GlassCard(Modifier.entrance(2)) {
                Item("Statistik", icon = Icons.Rounded.BarChart, onClick = { go(Route.Stats) })
                Item("Riwayat", icon = Icons.Rounded.History, onClick = { go(Route.History) })
                Item("Kilas balik", icon = Icons.Rounded.AutoStories, onClick = { go(Route.Recap) })
                Item("Tampilan & performa", icon = Icons.Rounded.Palette, onClick = { go(Route.Appearance) })
            }
        }
    }
}

/** 12 */
@Composable
fun StatsScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    var period by rememberSaveable { mutableIntStateOf(1) }
    val events = s.library.events
    val values = Stats.buckets(events, period, LocalDate.now())
    val hours = Stats.byHour(events)
    fun scaled(list: List<Int>) = list.map { it / (list.maxOrNull()?.coerceAtLeast(1) ?: 1).toFloat() }
    Screen("Statistik", Accent.sky, onBack = back) {
        item { Segmented(listOf("Hari", "Pekan", "Bulan", "Tahun"), period) { period = it } }
        item {
            GlassCard(Modifier.entrance(1)) {
                Text("${values.sum() / 60} menit didengar", color = LocalCyn.current.text, style = MaterialTheme.typography.headlineMedium)
                key(period) { Bars(scaled(values), Modifier.fillMaxWidth().height(150.dp)) }
                Note(listOf("Pukul 00 sampai 23", "6 hari lalu sampai hari ini", "4 pekan terakhir", "12 bulan terakhir")[period])
            }
        }
        item {
            GlassCard(Modifier.entrance(2)) {
                Heading("Pola dengar per jam")
                Bars(scaled(hours), Modifier.fillMaxWidth().height(100.dp), Accent.aqua)
                Note("Pukul 00 sampai 23")
            }
        }
        item { Heading("Paling sering diputar") }
        Stats.topSongs(events).take(10).forEachIndexed { i, song -> item { SongRow(song, i + 1) { vm.play(song) } } }
    }
}

/** 13 */
@Composable
fun HistoryScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val format = DateTimeFormatter.ofPattern("d MMMM", Locale("id", "ID"))
    val days = s.library.events.asReversed()
        .filter { it.song.title.contains(query, true) || it.song.artist.contains(query, true) }
        .take(200)
        .groupBy { Stats.time(it).toLocalDate() }
    Screen("Riwayat", Accent.coral, onBack = back) {
        item { Field(query, "Cari di riwayat…", { query = it }) }
        if (days.isEmpty()) item { Note("Belum ada riwayat.") }
        days.forEach { (day, events) ->
            item { Heading(day.format(format)) }
            events.forEach { e -> item { SongRow(e.song) { vm.play(e.song) } } }
        }
    }
}
