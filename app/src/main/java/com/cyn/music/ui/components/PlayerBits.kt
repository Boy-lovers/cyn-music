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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.model.RepeatMode
import com.cyn.music.ui.CynState
import com.cyn.music.ui.CynViewModel
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun PlayPause(playing: Boolean, size: Int = 68, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).pressable(onClick = onClick).liquidGlass(CircleShape), contentAlignment = Alignment.Center) {
        AnimatedContent(playing, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "pp") {
            Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (it) "Jeda" else "Putar", Modifier.size((size / 2).dp), tint = LocalCyn.current.text)
        }
    }
}

@Composable
fun Controls(s: CynState, vm: CynViewModel) {
    val c = LocalCyn.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton({ vm.set { copy(shuffle = !shuffle) } }) { Icon(Icons.Rounded.Shuffle, "Acak", tint = if (s.shuffle) c.accent else c.muted) }
        IconButton(vm::previous) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", Modifier.size(36.dp), tint = c.text) }
        PlayPause(s.playing, onClick = vm::toggle)
        IconButton(vm::next) { Icon(Icons.Rounded.SkipNext, "Berikutnya", Modifier.size(36.dp), tint = c.text) }
        IconButton({ vm.set { copy(repeat = RepeatMode.entries[(repeat.ordinal + 1) % 3]) } }) {
            Icon(if (s.repeat == RepeatMode.Satu) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Ulangi: ${s.repeat}", tint = if (s.repeat != RepeatMode.Mati) c.accent else c.muted)
        }
    }
}

@Composable
fun SeekBar(s: CynState, vm: CynViewModel) {
    var drag by remember { mutableStateOf<Float?>(null) }
    Column {
        Slider(
            drag ?: s.position.toFloat(), { drag = it },
            valueRange = 0f..s.song.durationSec.toFloat(),
            onValueChangeFinished = { drag?.let { vm.seek(it.toInt()) }; drag = null },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Accent.aqua),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time(drag?.toInt() ?: s.position), color = muted(), style = MaterialTheme.typography.labelSmall)
            Text(time(s.song.durationSec), color = muted(), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Visualizer dekoratif: mengikuti status putar, bukan hasil analisis audio. */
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

/** Mini player: geser samping ganti lagu, geser ke atas membuka pemutar. */
@Composable
fun MiniPlayer(s: CynState, vm: CynViewModel, haze: HazeState, open: () -> Unit) {
    val c = LocalCyn.current
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = { if (dx < -90) vm.next() else if (dx > 90) vm.previous() },
                ) { _, d -> dx += d }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = { if (dy < -60) open() }) { _, d -> dy += d }
            }
            .pressable(onClick = open)
            .liquidGlass(RoundedCornerShape(18.dp), haze),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(s.song.art, Modifier.size(42.dp), 10.dp, s.song.artworkUrl)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(s.song.title, color = c.text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text(s.song.artist + " · DEMO tanpa suara", color = c.muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            IconButton(vm::toggle) { Icon(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (s.playing) "Jeda" else "Putar", tint = c.text) }
            IconButton(vm::next) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = c.text) }
        }
        Box(Modifier.fillMaxWidth(s.position / s.song.durationSec.toFloat()).height(2.dp).background(c.accent))
    }
}
