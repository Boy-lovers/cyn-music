@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.cyn.music.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cyn.music.designsystem.*
import com.cyn.music.model.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

private fun link(song: Song) = if (song.mediaUri == null) "https://music.youtube.com/watch?v=${song.id}" else "${song.title} — ${song.artist}"

fun openYouTubeMusic(context: Context, song: Song) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link(song)))) }
}

fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Bagikan"))
}

private enum class Sheet { Tampilan, Antrean, Equalizer, Timer, Opsi }

/** Pemutar penuh: overlay yang posisinya mengikuti jari lewat [expand]. */
@Composable
fun FullPlayer(s: CynState, vm: CynViewModel, expand: Animatable<Float, AnimationVector1D>, close: () -> Unit) {
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var lyrics by remember { mutableStateOf(false) }
    var ambient by remember { mutableStateOf(false) }
    val context = LocalContext.current
    BackHandler {
        when {
            ambient -> ambient = false
            lyrics -> lyrics = false
            else -> close()
        }
    }
    CynTheme(true, UiPrefs(s.glassOpacity, s.blur, s.radius, s.reduceMotion, s.fontScale)) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { translationY = (1f - expand.value).coerceAtLeast(0f) * size.height }
                .consumeTaps(),
        ) {
            Backdrop(s.song, s.mist)
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
                Column(Modifier.sheetDrag(expand)) {
                    Box(Modifier.align(Alignment.CenterHorizontally).padding(8.dp).size(40.dp, 4.dp).clip(CircleShape).background(Color.White.copy(.4f)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(close) { Icon(Icons.Rounded.KeyboardArrowDown, "Tutup", tint = Color.White) }
                        Text("Lagu sekarang", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium)
                        IconButton({ sheet = Sheet.Tampilan }) { Icon(Icons.Rounded.ViewCarousel, "Tampilan pemutar", tint = Color.White) }
                        IconButton({ share(context, link(s.song)) }) { Icon(Icons.Rounded.IosShare, "Bagikan", tint = Color.White) }
                        IconButton({ sheet = Sheet.Opsi }) { Icon(Icons.Rounded.MoreHoriz, "Opsi", tint = Color.White) }
                    }
                }
                if (lyrics) {
                    LyricsPane(s, vm, Modifier.weight(1f))
                } else {
                    Stage(s, vm, expand, Modifier.weight(1f).fillMaxWidth())
                    if (s.song.mediaUri == null) Box(Modifier.align(Alignment.CenterHorizontally).width(200.dp)) {
                        Segmented(listOf("Audio", "Video"), if (s.play.video) 1 else 0) { vm.setVideo(it == 1) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val panel = if (s.layout == PlayerLayout.Kaca) Modifier.liquidGlass().padding(14.dp) else Modifier
                Column(panel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (s.layout == PlayerLayout.Klasik) Artwork(s.song.art, Modifier.padding(end = 12.dp).size(52.dp), 12.dp, s.song.artworkUrl)
                        Column(Modifier.weight(1f)) {
                            Text(s.song.title, Modifier.basicMarquee(iterations = Int.MAX_VALUE), color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                            Text(s.song.artist, color = muted(), maxLines = 1)
                        }
                        RoundButton(if (s.song.id in s.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka") { vm.favorite(s.song) }
                    }
                    Spacer(Modifier.height(6.dp))
                    SeekBar(s, vm)
                    Controls(s, vm)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeDown, null, Modifier.padding(end = 10.dp), tint = muted())
                        CynSlider(s.volume, { vm.set { copy(volume = it) } }, Modifier.weight(1f))
                        Icon(Icons.Rounded.VolumeUp, null, Modifier.padding(start = 10.dp), tint = muted())
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IconButton({ lyrics = !lyrics }) { Icon(Icons.Rounded.Lyrics, "Lirik", tint = if (lyrics) Color.White else muted()) }
                        IconButton({ ambient = true }) { Icon(Icons.Rounded.BlurOn, "Mode ambient", tint = muted()) }
                        IconButton({ sheet = Sheet.Equalizer }) { Icon(Icons.Rounded.Tune, "Equalizer", tint = muted()) }
                        IconButton({ sheet = Sheet.Timer }) { Icon(Icons.Rounded.Bedtime, "Timer tidur", tint = if (s.sleepLeft > 0 || s.stopAfterSong) Color.White else muted()) }
                    }
                }
                val upcoming = s.queue.getOrNull(s.index + 1)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp).pressable { sheet = Sheet.Antrean }.liquidGlass(RoundedCornerShape(18.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (upcoming != null) Artwork(upcoming.art, Modifier.size(36.dp), 8.dp, upcoming.artworkUrl)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("Setelah ini", color = muted(), style = MaterialTheme.typography.labelSmall)
                        Text(if (s.shuffle) "Acak aktif" else upcoming?.title ?: "Akhir antrean", color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                    Icon(Icons.Rounded.QueueMusic, "Antrean", tint = Color.White)
                }
            }
            AnimatedVisibility(ambient, enter = fadeIn(), exit = fadeOut()) { Ambient(s, vm) { ambient = false } }
        }
        sheet?.let { open ->
            ModalBottomSheet({ sheet = null }, containerColor = Color(0xF216181D)) {
                Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                    when (open) {
                        Sheet.Tampilan -> LayoutSheet(s, vm)
                        Sheet.Antrean -> QueueSheet(s, vm)
                        Sheet.Equalizer -> EqSheet(s, vm)
                        Sheet.Timer -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Timer tidur", style = MaterialTheme.typography.titleLarge)
                            TimerControls(s, vm)
                        }
                        Sheet.Opsi -> OptionsSheet(s, vm) { sheet = it }
                    }
                }
            }
        }
    }
}

/** Kabut sampul memakai gambar 24 px yang diperbesar: murah di semua versi Android. */
@Composable
private fun Backdrop(song: Song, mist: Boolean) {
    val base = listOf(Color(0xFF3A2D48), Color(0xFF20372F), Color(0xFF2B2E36), Color(0xFF16304A), Color(0xFF27314A), Color(0xFF3D2012))[song.art.mod(6)]
    Box(Modifier.fillMaxSize().background(base)) {
        if (mist && song.artworkUrl != null) {
            val context = LocalContext.current
            val request = remember(song.artworkUrl) { ImageRequest.Builder(context).data(song.artworkUrl).size(24).crossfade(true).build() }
            AsyncImage(request, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.4f; scaleY = 1.4f }, contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.25f), Color.Black.copy(.82f)))))
    }
}

@Composable
private fun Stage(s: CynState, vm: CynViewModel, expand: Animatable<Float, AnimationVector1D>, modifier: Modifier) {
    val scale by animateFloatAsState(if (s.playing) 1f else .9f, spring(dampingRatio = .75f, stiffness = 200f), label = "art")
    var dx by remember { mutableFloatStateOf(0f) }
    Box(
        modifier.sheetDrag(expand).pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { dx = 0f },
                onDragEnd = { if (dx < -120) vm.next() else if (dx > 120) vm.previous() },
            ) { _, d -> dx += d }
        }.padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (s.play.video && s.song.mediaUri == null) {
            AndroidView(
                factory = { TextureView(it).also { view -> vm.exo.setVideoTextureView(view) } },
                modifier = Modifier.fillMaxWidth().aspectRatio(s.play.videoAspect),
                onRelease = { vm.exo.clearVideoTextureView(it) },
            )
        } else {
            val corner = if (s.layout == PlayerLayout.Klasik) 200.dp else 26.dp
            Artwork(
                s.song.art, Modifier.aspectRatio(1f).graphicsLayer { scaleX = scale; scaleY = scale }, corner, s.song.artworkUrl,
            )
        }
    }
}

@Composable
private fun Ambient(s: CynState, vm: CynViewModel, close: () -> Unit) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(s.song.id) { vm.loadLyrics() }
    val progress by vm.progress.collectAsStateWithLifecycle()
    val now = progress.positionMs / 1000 + s.lyricOffset
    val line = s.lyrics.lastOrNull { it.timeSec >= 0 && it.timeSec <= now }?.text ?: s.song.title
    Box(Modifier.fillMaxSize().consumeTaps()) {
        Backdrop(s.song, true)
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Artwork(s.song.art, Modifier.size(240.dp), 28.dp, s.song.artworkUrl)
            Text(line, Modifier.padding(vertical = 32.dp), color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineMedium)
            Waveform(s.playing, Modifier.fillMaxWidth().height(48.dp), Color.White.copy(.6f))
            Spacer(Modifier.height(24.dp))
            PillButton("Tutup ambient", icon = Icons.Rounded.Close, onClick = close)
        }
    }
}

@Composable
private fun LayoutSheet(s: CynState, vm: CynViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tampilan pemutar", style = MaterialTheme.typography.titleLarge)
        Segmented(listOf("Tegak", "Klasik", "Kartu Kaca"), s.layout.ordinal) { vm.set { copy(layout = PlayerLayout.entries[it]) } }
        Text("Latar pemutar", color = muted())
        Segmented(listOf("Kabut sampul", "Warna polos"), if (s.mist) 0 else 1) { vm.set { copy(mist = it == 0) } }
    }
}

@Composable
private fun QueueSheet(s: CynState, vm: CynViewModel) {
    Column(Modifier.fillMaxHeight(.8f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Antrean", style = MaterialTheme.typography.titleLarge)
                Text("${s.queue.size} lagu · tahan pegangan lalu geser", color = muted(), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(vm::clearUpcoming) { Text("Kosongkan") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Acak", Modifier.weight(1f), Icons.Rounded.Shuffle, s.shuffle, vm::toggleShuffle)
            PillButton("Ulangi: ${s.repeat}", Modifier.weight(1f), Icons.Rounded.Repeat, s.repeat != com.cyn.music.model.RepeatMode.Mati, vm::cycleRepeat)
        }
        LazyColumn {
            itemsIndexed(s.queue, key = { _, song -> song.id }) { i, song ->
                var offset by remember { mutableFloatStateOf(0f) }
                val index by rememberUpdatedState(i)
                Row(
                    Modifier.animateItem().graphicsLayer { translationY = offset }
                        .background(if (i == s.index) Color.White.copy(.1f) else Color.Transparent, RoundedCornerShape(14.dp)).padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) { SongRow(song) { vm.play(song, s.queue) } }
                    Icon(
                        Icons.Rounded.DragHandle, "Ubah urutan", tint = muted(),
                        modifier = Modifier.padding(8.dp).pointerInput(song.id) {
                            detectDragGesturesAfterLongPress(onDragEnd = { offset = 0f }, onDragCancel = { offset = 0f }) { change, d ->
                                change.consume()
                                offset += d.y
                                val step = 64.dp.toPx()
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

@Composable
private fun EqSheet(s: CynState, vm: CynViewModel) {
    Column(Modifier.fillMaxHeight(.75f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Equalizer", style = MaterialTheme.typography.titleLarge)
        EqPresetChips(s, vm)
        EqBands(s, vm)
        SliderItem("Kecepatan", s.speed, .5f..2f, "%.2fx".format(s.speed)) { vm.set { copy(speed = it) } }
        SliderItem("Nada", s.pitch, .5f..1.5f, "%.2fx".format(s.pitch)) { vm.set { copy(pitch = it) } }
        PillButton("Atur ulang", Modifier.fillMaxWidth()) { vm.set { copy(speed = 1f, pitch = 1f, eq = List(10) { 0f }, eqPreset = "Datar") } }
    }
}

@Composable
private fun OptionsSheet(s: CynState, vm: CynViewModel, show: (Sheet?) -> Unit) {
    val context = LocalContext.current
    var lists by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        SongRow(s.song) {}
        if (lists) {
            s.library.playlists.forEach { p -> Item(p.name, "${p.songs.size} lagu", Icons.Rounded.QueueMusic, { vm.addToPlaylist(p.id, s.song); show(null) }) }
            Item("Playlist baru", icon = Icons.Rounded.Add, onClick = { vm.createPlaylist("Playlist ${s.library.playlists.size + 1}", s.song); show(null) })
        } else {
            Item("Putar lagu serupa", icon = Icons.Rounded.AutoAwesome, onClick = { vm.playSimilar(s.song); show(null) })
            Item("Masukkan ke playlist", icon = Icons.Rounded.PlaylistAdd, onClick = { lists = true })
            Item("Atur suara", icon = Icons.Rounded.Tune, onClick = { show(Sheet.Equalizer) })
            Item("Timer tidur", icon = Icons.Rounded.Bedtime, onClick = { show(Sheet.Timer) })
            Item("Buka di YouTube Music", icon = Icons.Rounded.OpenInNew, onClick = { openYouTubeMusic(context, s.song) })
            Item("Bagikan", icon = Icons.Rounded.IosShare, onClick = { share(context, link(s.song)) })
        }
    }
}
