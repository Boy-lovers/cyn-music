@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.cyn.music.ui.screens

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cyn.music.data.Library
import com.cyn.music.data.Prefs
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.Oled
import com.cyn.music.designsystem.pressable
import com.cyn.music.model.Song
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.Cover
import com.cyn.music.ui.components.CynSlider
import com.cyn.music.ui.components.Segmented
import com.cyn.music.ui.components.SmoothMarquee
import com.cyn.music.ui.components.TapIcon

private fun clock(ms: Long): String = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

@Composable
fun FullPlayer(song: Song, vm: CynViewModel, header: Modifier, art: Modifier, onClose: () -> Unit) {
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showSound by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Oled).pointerInput(Unit) { detectTapGestures { } }) {
        Mist(song)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp)) {
            Row(header.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TapIcon(onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Tutup", tint = Color.White) }
                Text("Sedang diputar", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium)
                TapIcon({ showTimer = true }) { Icon(Icons.Rounded.Bedtime, "Timer tidur", tint = Color.White) }
                TapIcon({ showQueue = true }) { Icon(Icons.Rounded.QueueMusic, "Antrean", tint = Color.White) }
            }
            if (!song.isLocal) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(220.dp)) {
                    Segmented(listOf("Audio", "Video"), if (song.isVideo) 1 else 0, Color.White) { vm.setVideo(it == 1) }
                }
            }
            if (showLyrics) {
                Lyrics(song, vm, Modifier.weight(1f).fillMaxWidth())
            } else {
                Box(header.weight(1f).fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                    val scale = if (vm.playing) 1f else .92f
                    if (song.isVideo) {
                        AndroidView(
                            factory = { TextureView(it).also { view -> vm.attachVideo(view) } },
                            modifier = Modifier.fillMaxWidth().aspectRatio(vm.videoAspect),
                            onRelease = { vm.detachVideo(it) },
                        )
                    } else {
                        val corner = if (Prefs.layout == 1) 200.dp else 28.dp
                        Cover(song, art.aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }, corner)
                    }
                }
            }
            val card = if (Prefs.layout == 2) {
                Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White.copy(.1f)).padding(14.dp)
            } else {
                Modifier
            }
            Column(card) {
            vm.error?.let { Text(it, color = Color(0xFFFF8A80), maxLines = 3) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SmoothMarquee(song.title, Color.White, MaterialTheme.typography.headlineMedium)
                    Text(song.artist, color = Muted, maxLines = 1)
                    if (Prefs.lyricOnCover) LiveLine(song, vm)
                }
                val liked = Library.favorites.any { it.id == song.id }
                TapIcon({ Library.toggleFavorite(song) }) {
                    Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = Color.White)
                }
            }
            Seek(song, vm)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TapIcon({ vm.toggleShuffle() }) { Icon(Icons.Rounded.Shuffle, "Acak", tint = if (vm.shuffle) Color.White else Muted) }
                TapIcon({ vm.previous() }) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", Modifier.size(38.dp), tint = Color.White) }
                Box(Modifier.size(72.dp).pressable { vm.toggle() }, contentAlignment = Alignment.Center) {
                    if (vm.buffering) CircularProgressIndicator(Modifier.fillMaxSize(), color = Color.White, strokeWidth = 2.dp)
                    Icon(if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", Modifier.size(52.dp), tint = Color.White)
                }
                TapIcon({ vm.next() }) { Icon(Icons.Rounded.SkipNext, "Berikutnya", Modifier.size(38.dp), tint = Color.White) }
                TapIcon({ vm.cycleRepeat() }) {
                    Icon(
                        if (vm.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Ulangi",
                        tint = if (vm.repeat == Player.REPEAT_MODE_OFF) Muted else Color.White,
                    )
                }
            }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TapIcon({ showLyrics = !showLyrics }) { Icon(Icons.Rounded.Lyrics, "Lirik", tint = if (showLyrics) Color.White else Muted) }
                TapIcon({ showSound = true }) { Icon(Icons.Rounded.Tune, "Suara", tint = Color.White) }
                TapIcon({ showShare = true }) { Icon(Icons.Rounded.IosShare, "Bagikan kartu lagu", tint = Color.White) }
            }
        }
        if (showQueue) Queue(vm) { showQueue = false }
        if (showSound) SoundSheet { showSound = false }
        if (showShare) ShareSheet(song) { showShare = false }
        if (showTimer) {
            ModalBottomSheet({ showTimer = false }, containerColor = Color(0xFF15171D)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Timer tidur", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    TimerControls(Color.White)
                }
            }
        }
    }
}

@Composable
private fun Mist(song: Song) {
    val context = LocalContext.current
    val request = remember(song.art) { ImageRequest.Builder(context).data(song.art).size(12).build() }
    AsyncImage(request, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.6f; scaleY = 1.6f }, contentScale = ContentScale.Crop)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.68f), Color.Black.copy(.94f)))))
}

@Composable
private fun LiveLine(song: Song, vm: CynViewModel) {
    LaunchedEffect(song.id) { vm.loadLyrics() }
    val line = vm.lyrics.lastOrNull { it.ms >= 0 && it.ms <= vm.position }?.text ?: return
    Text(line, color = Color.White.copy(.85f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
}

@Composable
fun lyricStyle(): TextStyle = MaterialTheme.typography.headlineMedium.copy(
    fontSize = Prefs.lyricSize.sp,
    lineHeight = (Prefs.lyricSize * 1.35f).sp,
    textAlign = if (Prefs.lyricAlign == 1) TextAlign.Center else if (Prefs.lyricAlign == 2) TextAlign.End else TextAlign.Start,
)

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
                val chat = Prefs.lyricChat
                val right = chat && i % 2 == 1
                val bubble = if (chat) {
                    Modifier.fillMaxWidth(.82f).clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(if (i == active) .2f else .08f)).padding(12.dp)
                } else {
                    Modifier.fillMaxWidth().padding(vertical = 8.dp)
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = if (right) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(
                        line.text,
                        Modifier.pressable { if (line.ms >= 0) vm.seek(line.ms) }.then(bubble),
                        color = if (i == active || line.ms < 0) Color.White else Color.White.copy(.4f),
                        style = lyricStyle(),
                    )
                }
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
                        TapIcon({ vm.move(i, i - 1) }) { Icon(Icons.Rounded.KeyboardArrowUp, "Naikkan", tint = Muted) }
                        TapIcon({ vm.remove(i) }) { Icon(Icons.Rounded.Close, "Hapus", tint = Muted) }
                    }
                }
            }
        }
    }
}
