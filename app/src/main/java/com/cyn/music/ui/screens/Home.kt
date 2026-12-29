package com.cyn.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cyn.music.data.STREAK_SECONDS
import com.cyn.music.data.Stats
import com.cyn.music.designsystem.*
import com.cyn.music.model.Song
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun flame(streak: Int): Pair<String, Color> = when {
    streak >= 50 -> "Api Biru" to Color(0xFF3B82F6)
    streak >= 10 -> "Api Ungu" to Color(0xFFA855F7)
    else -> "Lilin" to Color(0xFFFF8C24)
}

@Composable
private fun Lamps() {
    val colors = listOf(Color(0xFFFFD166), Color(0xFFEF476F), Color(0xFF06D6A0), Color(0xFF4CC9F0))
    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
        val step = size.width / 14
        repeat(14) { i ->
            val x = step * i
            drawArc(Color.Gray.copy(.6f), 0f, 180f, false, Offset(x, -6.dp.toPx()), Size(step, 14.dp.toPx()), style = Stroke(1.dp.toPx()))
            val bulb = Offset(x + step / 2, 12.dp.toPx())
            drawCircle(colors[i % 4].copy(.22f), 8.dp.toPx(), bulb)
            drawCircle(colors[i % 4], 3.dp.toPx(), bulb)
        }
    }
}

private fun LazyListScope.songs(prefix: String, list: List<Song>, vm: CynViewModel) {
    list.forEach { song -> item(key = prefix + song.id) { SongRow(song, onMore = { vm.playNext(song) }) { vm.play(song, list) } } }
}

/** 01 + 02 */
@Composable
fun HomeScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit) {
    var filter by rememberSaveable { mutableIntStateOf(1) }
    val now = remember { LocalDateTime.now() }
    val greeting = when (now.hour) { in 4..10 -> "Selamat pagi"; in 11..14 -> "Selamat siang"; in 15..17 -> "Selamat sore"; else -> "Selamat malam" }
    val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID")))
    val familiar = remember(s.library.events.size) { Stats.topSongs(s.library.events).take(12) }
    val taste = when (filter) {
        0 -> familiar.ifEmpty { s.feed }
        2 -> s.fresh
        else -> (familiar.take(5) + s.feed).distinctBy { it.id }
    }.take(8)
    val (flameName, flameColor) = flame(s.streak)
    Screen("Beranda", flameColor, "$greeting · $date", actions = {
        PillButton("Acak", icon = Icons.Rounded.Shuffle) { vm.playAll((familiar + s.feed + s.discover).distinctBy { it.id }, true) }
    }) {
        if (s.on("Lampu hias")) item { Lamps() }
        item {
            GlassCard(Modifier.entrance(0).pressable { go(Route.Stats) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, flameName, Modifier.size(56.dp), tint = flameColor)
                    Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${s.streak} hari beruntun · $flameName", color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(
                            progress = { (s.todaySeconds / STREAK_SECONDS.toFloat()).coerceAtMost(1f) },
                            modifier = Modifier.fillMaxWidth(), color = flameColor, trackColor = LocalCyn.current.line,
                        )
                        Note("Hari ini ${clock(s.todaySeconds.coerceAtMost(STREAK_SECONDS))} dari 2:00 menit")
                    }
                }
            }
        }
        item { Heading("Selera kamu", "Putar") { vm.playAll(taste) } }
        item { Segmented(listOf("Akrab", "Campur", "Baru"), filter) { filter = it } }
        if (s.feedLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        s.feedError?.let { error ->
            item { GlassCard { Item(error); PillButton("Coba lagi", Modifier.fillMaxWidth(), Icons.Rounded.Refresh) { vm.loadFeed() } } }
        }
        songs("t", taste, vm)
        item { Heading("Kenalan baru", "Putar") { vm.playAll(s.discover) } }
        songs("d", s.discover.take(8), vm)
    }
}
