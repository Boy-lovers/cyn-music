package com.cyn.music.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cyn.music.data.demoLyrics
import com.cyn.music.designsystem.*
import com.cyn.music.model.Song
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

/** Membuka pencarian di aplikasi/web YouTube Music (serah terima resmi, tanpa ekstraksi stream). */
fun openYouTubeMusic(context: Context, song: Song) {
    val url = "https://music.youtube.com/search?q=" + Uri.encode("${song.title} ${song.artist}")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Bagikan"))
}

/** 06 */
@Composable
fun PlayerScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val scale by animateFloatAsState(if (s.playing) 1f else .88f, spring(dampingRatio = .75f, stiffness = 200f), label = "art")
    Screen("Pemutar utama", Accent.aqua, onBack = back, actions = { RoundButton(Icons.Rounded.MoreHoriz, "Opsi lagu") { go(Route.Options) } }) {
        item { Segmented(listOf("Audio", "Video"), 0) { if (it == 1) go(Route.Ambient) } }
        item {
            AnimatedContent(
                s.song, Modifier.fillMaxWidth(),
                transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) },
                label = "track",
            ) { song ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Artwork(song.art, Modifier.fillMaxWidth(.86f).aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }, 28.dp, song.artworkUrl)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.song.title, color = LocalCyn.current.text, style = MaterialTheme.typography.headlineMedium)
                    Text("${s.song.artist} · DEMO tanpa suara", color = muted())
                }
                RoundButton(if (s.song.id in s.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka") { vm.favorite(s.song.id) }
            }
        }
        item { SeekBar(s, vm) }
        item { Controls(s, vm) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Lirik", Modifier.weight(1f), Icons.Rounded.Lyrics) { go(Route.Lyrics) }
                PillButton("Antrean", Modifier.weight(1f), Icons.Rounded.QueueMusic) { go(Route.Queue) }
                PillButton("Ambient", Modifier.weight(1f), Icons.Rounded.BlurOn) { go(Route.Ambient) }
            }
        }
        item { PillButton("Dengarkan di YouTube Music", Modifier.fillMaxWidth(), Icons.Rounded.OpenInNew) { openYouTubeMusic(context, s.song) } }
    }
}

/** 07 */
@Composable
fun AmbientScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    val context = LocalContext.current
    val line = demoLyrics.lastOrNull { it.timeSec <= s.position } ?: demoLyrics.first()
    Screen("Mode ambient", Accent.pink, onBack = back) {
        item {
            GlassCard(Modifier.entrance(0)) {
                Box(contentAlignment = Alignment.Center) {
                    Artwork(3, Modifier.fillMaxWidth().aspectRatio(16f / 10f), 18.dp)
                    RoundButton(Icons.Rounded.OpenInNew, "Tonton di YouTube Music", 64.dp) { openYouTubeMusic(context, s.song) }
                }
                DemoNote("Video diputar lewat YouTube Music, bukan di dalam aplikasi")
            }
        }
        item {
            AnimatedContent(line.text, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "line") {
                Text(it, Modifier.fillMaxWidth().padding(24.dp), color = LocalCyn.current.text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            }
        }
        item { Waveform(s.playing, Modifier.fillMaxWidth().height(64.dp), Accent.aqua) }
        item { SliderItem("Volume (pratinjau)", s.volume, 0f..1f, "${(s.volume * 100).toInt()}%") { vm.set { copy(volume = it) } } }
        item { Controls(s, vm) }
    }
}

/** 09 */
@Composable
fun QueueScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Antrean", Accent.aqua, "${s.queue.size} lagu · tahan pegangan lalu geser", onBack = back) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Acak pintar", Modifier.weight(1f), Icons.Rounded.Shuffle, s.shuffle) { vm.set { copy(shuffle = !shuffle) } }
                PillButton("Ulangi: ${s.repeat}", Modifier.weight(1f), Icons.Rounded.Repeat) {
                    vm.set { copy(repeat = com.cyn.music.model.RepeatMode.entries[(repeat.ordinal + 1) % 3]) }
                }
            }
        }
        s.queue.forEachIndexed { i, song ->
            item(key = song.id) {
                var offset by remember { mutableFloatStateOf(0f) }
                val index by rememberUpdatedState(i)
                Row(
                    Modifier.fillMaxWidth().animateItem().graphicsLayer { translationY = offset }
                        .liquidGlass(tint = if (i == s.index) Accent.aqua.copy(.2f) else null).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) { SongRow(song) { vm.play(song, s.queue) } }
                    Icon(
                        Icons.Rounded.DragHandle, "Ubah urutan", tint = muted(),
                        modifier = Modifier.padding(8.dp).pointerInput(song.id) {
                            detectDragGesturesAfterLongPress(onDragEnd = { offset = 0f }, onDragCancel = { offset = 0f }) { change, d ->
                                change.consume()
                                offset += d.y
                                val step = 76.dp.toPx()
                                if (offset > step / 2) { vm.move(index, index + 1); offset -= step }
                                if (offset < -step / 2) { vm.move(index, index - 1); offset += step }
                            }
                        },
                    )
                }
            }
        }
    }
}

/** 10 */
@Composable
fun OptionsScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    Screen("Opsi lagu", Accent.iris, onBack = back) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Artwork(s.song.art, Modifier.size(130.dp), 22.dp)
                Spacer(Modifier.height(10.dp))
                Text("${s.song.title} — ${s.song.artist}", color = LocalCyn.current.text)
            }
        }
        item {
            GlassCard(Modifier.entrance(1)) {
                Item("Putar lagu berikutnya", icon = Icons.Rounded.PlaylistPlay, onClick = { vm.next() })
                Item("Putar lagu serupa", icon = Icons.Rounded.AutoAwesome, onClick = { vm.playAll(vm.songs.filter { it.art == s.song.art }) })
                Item("Tambah ke favorit", icon = Icons.Rounded.FavoriteBorder, onClick = { vm.favorite(s.song.id) }) {
                    if (s.song.id in s.favorites) Icon(Icons.Rounded.Check, "Sudah favorit", tint = Accent.mint)
                }
                Item("Unduh offline", icon = Icons.Rounded.Download, onClick = { vm.notify("Unduhan menunggu penyedia berizin") })
                Item("Mode ambient", icon = Icons.Rounded.BlurOn, onClick = { go(Route.Ambient) })
                Item("Timer tidur", icon = Icons.Rounded.Bedtime, onClick = { go(Route.Timer) })
                Item("Bagikan lagu", icon = Icons.Rounded.IosShare, onClick = { share(context, "Sedang mendengar ${s.song.title} — ${s.song.artist} di Cyn Music") })
            }
        }
    }
}
