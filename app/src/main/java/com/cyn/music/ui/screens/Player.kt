@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cyn.music.data.Library
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.Oled
import com.cyn.music.designsystem.pressable
import com.cyn.music.model.Song
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.Cover
import com.cyn.music.ui.components.CynSlider

private fun clock(ms: Long): String = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable
fun FullPlayer(song: Song, vm: CynViewModel, header: Modifier, onClose: () -> Unit) {
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Oled).pointerInput(Unit) { detectTapGestures { } }) {
        Mist(song)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
            Row(header.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Tutup", tint = Color.White) }
                Text("Sedang diputar", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium)
                IconButton({ showQueue = true }) { Icon(Icons.Rounded.QueueMusic, "Antrean", tint = Color.White) }
            }
            Row(Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).background(Color.White.copy(.1f)).padding(4.dp)) {
                Text("Audio", Modifier.background(Color.White.copy(.18f), CircleShape).padding(horizontal = 22.dp, vertical = 6.dp), color = Color.White)
                Text("Video · Tahap 3", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Muted)
            }
            if (showLyrics) {
                Lyrics(song, vm, Modifier.weight(1f).fillMaxWidth())
            } else {
                Box(header.weight(1f).fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                    val scale = if (vm.playing) 1f else .92f
                    Cover(song, Modifier.aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }, 28.dp)
                }
            }
            vm.error?.let { Text(it, color = Color(0xFFFF8A80), maxLines = 3) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, Modifier.basicMarquee(), color = Color.White, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                    Text(song.artist, color = Muted, maxLines = 1)
                }
                val liked = Library.favorites.any { it.id == song.id }
                IconButton({ Library.toggleFavorite(song) }) {
                    Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = Color.White)
                }
            }
            Seek(song, vm)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton({ vm.toggleShuffle() }) { Icon(Icons.Rounded.Shuffle, "Acak", tint = if (vm.shuffle) Color.White else Muted) }
                IconButton({ vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", Modifier.size(38.dp), tint = Color.White) }
                Box(Modifier.size(72.dp).pressable { vm.toggle() }, contentAlignment = Alignment.Center) {
                    if (vm.buffering) CircularProgressIndicator(Modifier.fillMaxSize(), color = Color.White, strokeWidth = 2.dp)
                    Icon(if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", Modifier.size(52.dp), tint = Color.White)
                }
                IconButton({ vm.next() }) { Icon(Icons.Rounded.SkipNext, "Berikutnya", Modifier.size(38.dp), tint = Color.White) }
                IconButton({ vm.cycleRepeat() }) {
                    Icon(
                        if (vm.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Ulangi",
                        tint = if (vm.repeat == Player.REPEAT_MODE_OFF) Muted else Color.White,
                    )
                }
            }
            TextButton({ showLyrics = !showLyrics }, Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.Rounded.Lyrics, null, tint = Color.White)
                Text(if (showLyrics) "  Tampilkan sampul" else "  Lirik", color = Color.White)
            }
        }
        if (showQueue) Queue(vm) { showQueue = false }
    }
}

@Composable
private fun Mist(song: Song) {
    val context = LocalContext.current
    val request = remember(song.art) { ImageRequest.Builder(context).data(song.art).size(24).build() }
    AsyncImage(request, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.4f; scaleY = 1.4f }, contentScale = ContentScale.Crop)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.45f), Color.Black.copy(.88f)))))
}

@Composable
private fun Seek(song: Song, vm: CynViewModel) {
    var drag by remember(song.id) { mutableStateOf<Float?>(null) }
    val duration = vm.duration
    val progress = drag ?: if (duration > 0) vm.position.toFloat() / duration else 0f
    CynSlider(progress, { drag = it }) {
        drag?.let { vm.seek((it * duration).toLong()) }
        drag = null
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(clock((progress * duration).toLong()), color = Muted, style = MaterialTheme.typography.labelSmall)
        Text(vm.format, color = Muted, style = MaterialTheme.typography.labelSmall)
        Text("-" + clock((duration * (1 - progress)).toLong()), color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Lyrics(song: Song, vm: CynViewModel, modifier: Modifier) {
    LaunchedEffect(song.id) { vm.loadLyrics() }
    val lines = vm.lyrics
    val active = lines.indexOfLast { it.ms >= 0 && it.ms <= vm.position }
    val list = rememberLazyListState()
    LaunchedEffect(active) { if (active >= 0) list.animateScrollToItem((active - 2).coerceAtLeast(0)) }
    if (lines.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(vm.lyricsState, Modifier.pressable { vm.loadLyrics(force = true) }, color = Muted)
        }
    } else {
        LazyColumn(modifier.padding(vertical = 8.dp), state = list) {
            itemsIndexed(lines) { i, line ->
                Text(
                    line.text,
                    Modifier.fillMaxWidth().pressable { if (line.ms >= 0) vm.seek(line.ms) }.padding(vertical = 8.dp),
                    color = if (i == active || line.ms < 0) Color.White else Color.White.copy(.4f),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        }
    }
}

@Composable
private fun Queue(vm: CynViewModel, close: () -> Unit) {
    ModalBottomSheet(close, containerColor = Color(0xFF15171D)) {
        Column(Modifier.fillMaxHeight(.75f).padding(horizontal = 20.dp)) {
            Text("Antrean · ${vm.queue.size} lagu", color = Color.White, style = MaterialTheme.typography.titleMedium)
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(vm.queue) { i, song ->
                    Row(Modifier.fillMaxWidth().pressable { vm.jump(i) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(song, Modifier.size(44.dp), 10.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(song.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (i == vm.index) "Sekarang" else song.artist, color = Muted, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton({ vm.move(i, i - 1) }) { Icon(Icons.Rounded.KeyboardArrowUp, "Naikkan", tint = Muted) }
                        IconButton({ vm.remove(i) }) { Icon(Icons.Rounded.Close, "Hapus", tint = Muted) }
                    }
                }
            }
        }
    }
}
