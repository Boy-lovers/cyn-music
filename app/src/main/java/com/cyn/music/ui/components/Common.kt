package com.cyn.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.designsystem.Cyan
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.Panel
import com.cyn.music.designsystem.pressable
import com.cyn.music.model.Song
import com.cyn.music.ui.CynViewModel

fun Modifier.panel(): Modifier = clip(RoundedCornerShape(22.dp))
    .background(Panel)
    .background(Brush.verticalGradient(listOf(Color.White.copy(.05f), Color.Transparent)))

@Composable
fun Page(glow: Color, content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(glow.copy(.16f), Color.Transparent), endY = 900f))
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 200.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
fun TopBar(title: String, back: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TapIcon(back) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Ink) }
        Text(title, color = Ink, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun Section(text: String, action: String = "", onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = Ink, style = MaterialTheme.typography.titleMedium)
        if (action.isNotEmpty()) Text(action, Modifier.pressable(onAction).padding(6.dp), color = Cyan)
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, ink: Color = Ink, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(ink.copy(.08f)).padding(4.dp)) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier.weight(1f).pressable { onSelect(i) }.clip(CircleShape)
                    .background(if (i == selected) ink.copy(.16f) else Color.Transparent).padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (i == selected) ink else Muted, maxLines = 1, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
fun NavRow(title: String, subtitle: String = "", icon: ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressable(onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Muted)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = Ink)
            if (subtitle.isNotEmpty()) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
    }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, ink: Color = Ink, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = ink)
        Switch(checked, onChange, Modifier.bounce())
    }
}

@Composable
fun SongRow(song: Song, list: List<Song>, vm: CynViewModel) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().pressable { vm.play(list, song) }, verticalAlignment = Alignment.CenterVertically) {
        Cover(song, Modifier.size(54.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(song.title, color = Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        Box {
            TapIcon({ menu = true }) { Icon(Icons.Rounded.MoreVert, "Opsi lagu", tint = Muted) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Putar setelah ini") }, { vm.playNext(song); menu = false }, Modifier.bounce())
                DropdownMenuItem(
                    { Text(if (Library.favorites.any { it.id == song.id }) "Batal suka" else "Suka") },
                    { Library.toggleFavorite(song); menu = false },
                    Modifier.bounce(),
                )
                Library.playlists.forEach { p ->
                    DropdownMenuItem({ Text("Tambah ke ${p.name}") }, { Library.addToPlaylist(p.id, song); menu = false })
                }
                DropdownMenuItem(
                    { Text("Playlist baru dengan lagu ini") },
                    { Library.createPlaylist("Playlist ${Library.playlists.size + 1}", song); menu = false },
                )
            }
        }
    }
}

@Composable
fun Bars(values: List<Int>, modifier: Modifier) {
    val top = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(modifier) {
        val step = size.width / values.size.coerceAtLeast(1)
        values.forEachIndexed { i, value ->
            val height = size.height * value / top
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF45E6A8), Color(0xFF8C93F5))),
                Offset(i * step + step * .2f, size.height - height), Size(step * .6f, height), CornerRadius(step * .25f),
            )
        }
    }
}

@Composable
fun Ring(fraction: Float, modifier: Modifier, label: String, caption: String) {
    val track = Ink.copy(.1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val stroke = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = stroke)
            drawArc(Color(0xFF45E6A8), -90f, 360f * fraction.coerceIn(0f, 1f), false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Ink, style = MaterialTheme.typography.headlineMedium)
            Text(caption, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
