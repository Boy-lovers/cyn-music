@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.cyn.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyn.music.designsystem.*
import com.cyn.music.model.RepeatMode
import com.cyn.music.ui.CynState
import com.cyn.music.ui.CynViewModel
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PlayPause(playing: Boolean, size: Int = 68, loading: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (loading) CircularProgressIndicator(Modifier.fillMaxSize().padding(4.dp), color = LocalCyn.current.text, strokeWidth = 2.dp)
        AnimatedContent(playing, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "pp") {
            Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (it) "Jeda" else "Putar", Modifier.size((size * .68f).dp), tint = LocalCyn.current.text)
        }
    }
}

@Composable
fun Controls(s: CynState, vm: CynViewModel) {
    val c = LocalCyn.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton(vm::toggleShuffle) { Icon(Icons.Rounded.Shuffle, "Acak", tint = if (s.shuffle) c.text else c.muted.copy(.6f)) }
        IconButton(vm::previous) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", Modifier.size(38.dp), tint = c.text) }
        PlayPause(s.playing, loading = s.loading, onClick = vm::toggle)
        IconButton(vm::next) { Icon(Icons.Rounded.SkipNext, "Berikutnya", Modifier.size(38.dp), tint = c.text) }
        IconButton(vm::cycleRepeat) {
            Icon(if (s.repeat == RepeatMode.Satu) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Ulangi: ${s.repeat}", tint = if (s.repeat != RepeatMode.Mati) c.text else c.muted.copy(.6f))
        }
    }
}

/** Posisi dibaca dari ExoPlayer; hanya composable ini yang ikut tergambar ulang. */
@Composable
fun SeekBar(s: CynState, vm: CynViewModel) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    var drag by remember(s.song.id) { mutableStateOf<Float?>(null) }
    val duration = progress.durationMs.coerceAtLeast(1)
    val shown = drag ?: (progress.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val position = (shown * duration / 1000).toInt()
    Column {
        CynSlider(shown, { drag = it }, onFinished = {
            drag?.let { vm.seek((it * duration).toLong()) }
            drag = null
        })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(clock(position), Modifier.width(52.dp), color = muted(), style = MaterialTheme.typography.labelMedium)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (s.format.isNotEmpty()) Text(s.format, Modifier.clip(CircleShape).background(LocalCyn.current.line).padding(horizontal = 10.dp, vertical = 3.dp), color = muted(), style = MaterialTheme.typography.labelSmall)
            }
            Text("-" + clock((progress.durationMs / 1000).toInt() - position), Modifier.width(52.dp), color = muted(), style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}

fun clock(sec: Int) = "%d:%02d".format(sec.coerceAtLeast(0) / 60, sec.coerceAtLeast(0) % 60)

/** Visualizer dekoratif yang mengikuti status putar. */
@Composable
fun Waveform(playing: Boolean, modifier: Modifier, color: Color = Accent.iris, bars: Int = 36) {
    val phase = if (playing && !LocalPrefs.current.reduceMotion) {
        val t = rememberInfiniteTransition(label = "wave")
        t.animateFloat(0f, 6.283f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "phase").value
    } else 0f
    Canvas(modifier) {
        val step = size.width / bars
        repeat(bars) { i ->
            val h = size.height * (.2f + .7f * abs(sin(i * .55f + phase) * sin(i * .17f + 1f)))
            drawLine(color, Offset(step * i + step / 2, (size.height - h) / 2), Offset(step * i + step / 2, (size.height + h) / 2), step * .45f, StrokeCap.Round)
        }
    }
}

/** Tarik 1:1 antara mini player (0) dan pemutar penuh (1). */
fun Modifier.sheetDrag(expand: Animatable<Float, AnimationVector1D>): Modifier = composed {
    val scope = rememberCoroutineScope()
    val height = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    pointerInput(height) {
        var start = 0f
        var value = 0f
        fun settle() {
            val open = if (start < .5f) value > .15f else value > .82f
            scope.launch { expand.animateTo(if (open) 1f else 0f, spring(dampingRatio = .85f, stiffness = 320f)) }
        }
        detectVerticalDragGestures(
            onDragStart = { start = expand.value; value = start },
            onDragEnd = { settle() },
            onDragCancel = { settle() },
        ) { change, delta ->
            change.consume()
            value = (value - delta / height).coerceIn(0f, 1f)
            scope.launch { expand.snapTo(value) }
        }
    }
}

@Composable
fun MiniPlayer(s: CynState, vm: CynViewModel, haze: HazeState, expand: Animatable<Float, AnimationVector1D>) {
    val c = LocalCyn.current
    val scope = rememberCoroutineScope()
    var dx by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxWidth()
            .sheetDrag(expand)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = { if (dx < -90) vm.next() else if (dx > 90) vm.previous() },
                ) { _, d -> dx += d }
            }
            .pressable { scope.launch { expand.animateTo(1f, spring(dampingRatio = .85f, stiffness = 320f)) } }
            .liquidGlass(CircleShape, haze),
    ) {
        Row(Modifier.padding(start = 8.dp, top = 7.dp, bottom = 5.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(s.song.art, Modifier.size(42.dp), 21.dp, s.song.artworkUrl)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(s.song.title, Modifier.basicMarquee(iterations = Int.MAX_VALUE), color = c.text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text(s.song.artist, color = c.muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            IconButton({ vm.favorite(s.song) }) { Icon(if (s.song.id in s.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = c.text) }
            PlayPause(s.playing, 42, s.loading, vm::toggle)
            IconButton(vm::next) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = c.text) }
        }
        MiniProgress(vm)
    }
}

@Composable
private fun MiniProgress(vm: CynViewModel) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val color = LocalCyn.current.text
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 28.dp).height(2.dp)) {
        val f = if (progress.durationMs > 0) progress.positionMs.toFloat() / progress.durationMs else 0f
        drawRect(color, size = size.copy(width = size.width * f.coerceIn(0f, 1f)))
    }
}

private val tabs: List<Pair<String, ImageVector>> = listOf("Beranda" to Icons.Rounded.Home, "Pustaka" to Icons.Rounded.LibraryMusic, "Kamu" to Icons.Rounded.Person)

/** Dock kaca: lensa bisa digeser lalu menempel dengan pegas. */
@Composable
fun Dock(selected: Int, searching: Boolean, haze: HazeState, onTab: (Int) -> Unit, onSearch: () -> Unit) {
    val c = LocalCyn.current
    val scope = rememberCoroutineScope()
    val position = remember { Animatable(selected.coerceAtLeast(0).toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val lensScale by animateFloatAsState(if (dragging) 1.1f else 1f, spring(dampingRatio = .6f), label = "lens")
    val select by rememberUpdatedState(onTab)
    val spec = spring<Float>(dampingRatio = .78f, stiffness = 380f)
    LaunchedEffect(selected) { if (selected >= 0) position.animateTo(selected.toFloat(), spec) }
    val prism = Brush.sweepGradient(listOf(Color(0x9900E5FF), Color(0x99FF4FD8), Color(0x99FFE66B), Color(0x80FFFFFF), Color(0x9900E5FF)))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f).height(64.dp).liquidGlass(CircleShape, haze).padding(5.dp)) {
            val width = maxWidth / 3
            val px = with(LocalDensity.current) { width.toPx() }
            if (selected >= 0 || dragging) Box(
                Modifier.offset { IntOffset((position.value * px).roundToInt(), 0) }.width(width).fillMaxHeight()
                    .graphicsLayer { scaleX = lensScale; scaleY = lensScale }
                    .clip(CircleShape).background(c.text.copy(.11f)).border(1.2.dp, prism, CircleShape),
            )
            Row(
                Modifier.fillMaxSize().pointerInput(px) {
                    var value = 0f
                    fun release() {
                        dragging = false
                        val target = value.roundToInt().coerceIn(0, 2)
                        scope.launch { position.animateTo(target.toFloat(), spec) }
                        select(target)
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true; value = (it.x / px - .5f).coerceIn(0f, 2f) },
                        onDragEnd = { release() },
                        onDragCancel = { release() },
                    ) { change, d ->
                        change.consume()
                        value = (value + d / px).coerceIn(0f, 2f)
                        scope.launch { position.snapTo(value) }
                    }
                },
            ) {
                tabs.forEachIndexed { i, (label, icon) ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable { select(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(icon, label, tint = if (i == selected) c.text else c.muted)
                        Text(label, color = if (i == selected) c.text else c.muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Box(Modifier.size(64.dp).pressable(onClick = onSearch).liquidGlass(CircleShape, haze), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Search, "Cari", tint = if (searching) c.accent else c.text)
        }
    }
}
