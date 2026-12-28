package com.cyn.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

private const val AUDIO_NOTE = "Pengaturan disimpan selama sesi, tetapi belum memproses audio."

/** 16 */
@Composable
fun HiFiScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    Screen("Pemutaran & Hi-Fi", Accent.sky, "Cyn Music", onBack = back) {
        item { DemoNote(AUDIO_NOTE) }
        item { Heading("Kualitas audio") }
        listOf("Hemat", "Seimbang", "Jernih", "Hi-Fi").forEachIndexed { i, name ->
            item {
                Box(Modifier.fillMaxWidth().pressable { vm.set { copy(quality = i) } }.liquidGlass(tint = if (s.quality == i) Accent.sky.copy(.35f) else null).padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Item(name, if (i == 3) "Bergantung pada sumber dan perangkat" else null, Icons.Rounded.GraphicEq) {
                        if (s.quality == i) Icon(Icons.Rounded.Check, "Dipilih", tint = LocalCyn.current.text)
                    }
                }
            }
        }
        item {
            GlassCard {
                listOf("Hi-Res di Wi-Fi", "320 kbps di data seluler", "Presisi 32-bit float", "Utamakan DAC USB", "Normalisasi kenyaringan").forEach {
                    SwitchItem(it, s.on(it)) { vm.flip(it) }
                }
            }
        }
        item { GlassCard { SliderItem("Berbaur (crossfade)", s.crossfade, 0f..12f, "%.1f dtk".format(s.crossfade)) { vm.set { copy(crossfade = it) } } } }
        item { PillButton("Buka equalizer", Modifier.fillMaxWidth(), Icons.Rounded.Tune) { go(Route.EqBasic) } }
    }
}

/** 17 */
@Composable
fun EqBasicScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    Screen("Equalizer basic & ruang", Accent.sky, "Cyn Music", onBack = back) {
        item { Segmented(listOf("Basic", "Pro"), 0) { if (it == 1) go(Route.EqPro) } }
        item { DemoNote(AUDIO_NOTE) }
        item {
            Column(Modifier.entrance(1), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Bass Tebal", "Jernih", "Konser", "Lo-Fi", "Keliling").chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { PillButton(it, Modifier.weight(1f).height(60.dp), Icons.Rounded.GraphicEq, s.preset == it) { vm.set { copy(preset = it) } } }
                    }
                }
            }
        }
        item { Heading("Ruang akustik XY") }
        item {
            GlassCard {
                Text("Atas: lapang · Bawah: dekat", color = muted(), style = MaterialTheme.typography.labelMedium)
                val line = LocalCyn.current.line
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(1f)
                        .pointerInput(Unit) {
                            detectTapGestures { p -> vm.set { copy(padX = (p.x / size.width).coerceIn(0f, 1f), padY = (1f - p.y / size.height).coerceIn(0f, 1f)) } }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val p = change.position
                                vm.set { copy(padX = (p.x / size.width).coerceIn(0f, 1f), padY = (1f - p.y / size.height).coerceIn(0f, 1f)) }
                            }
                        },
                ) {
                    drawLine(line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2f)
                    drawLine(line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f)
                    val dot = Offset(s.padX * size.width, (1f - s.padY) * size.height)
                    drawCircle(Accent.sky.copy(.15f), size.width * (.1f + .2f * s.padY), dot)
                    drawCircle(Accent.sky.copy(.5f), 22.dp.toPx(), dot, style = Stroke(2.dp.toPx()))
                    drawCircle(Accent.sky, 11.dp.toPx(), dot)
                }
                Text("Kiri: hangat · Kanan: terang", color = muted(), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private val bands = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
private val eqPresets = mapOf(
    "Datar" to List(10) { 0f },
    "Pop" to listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, -1f, 1f, 2f),
    "Rock" to listOf(5f, 4f, 2f, 0f, -2f, -1f, 2f, 4f, 5f, 5f),
    "Jazz" to listOf(3f, 2f, 1f, 2f, -2f, -2f, 0f, 1f, 3f, 4f),
)

/** 18 */
@Composable
fun EqProScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    val context = LocalContext.current
    var importing by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    fun setBand(i: Int, v: Float) = vm.set { copy(eq = eq.toMutableList().also { it[i] = v.coerceIn(-12f, 12f) }, eqPreset = "Kustom") }
    Screen("Equalizer pro", Accent.sky, "Cyn Music", onBack = back) {
        item { DemoNote(AUDIO_NOTE) }
        item { Chips(eqPresets.keys.toList(), s.eqPreset) { name -> vm.set { copy(eqPreset = name, eq = eqPresets.getValue(name)) } } }
        item {
            GlassCard(Modifier.entrance(1)) {
                Text("+12 dB", color = muted(), style = MaterialTheme.typography.labelSmall)
                val track = LocalCyn.current.line
                Canvas(
                    Modifier.fillMaxWidth().height(240.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { p -> setBand((p.x / size.width * 10).toInt().coerceIn(0, 9), 12f - p.y / size.height * 24f) }
                        }
                        // Geser mendatar "melukis" kurva; geser tegak tetap menggulir halaman.
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                setBand((change.position.x / size.width * 10).toInt().coerceIn(0, 9), 12f - change.position.y / size.height * 24f)
                            }
                        },
                ) {
                    val step = size.width / 10
                    val points = s.eq.mapIndexed { i, v -> Offset(step * i + step / 2, (12f - v) / 24f * size.height) }
                    val curve = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
                    points.forEach {
                        drawLine(track, Offset(it.x, 0f), Offset(it.x, size.height), 5.dp.toPx(), StrokeCap.Round)
                        drawLine(Accent.iris, it, Offset(it.x, size.height), 5.dp.toPx(), StrokeCap.Round)
                    }
                    drawPath(curve, Accent.sky, style = Stroke(2.dp.toPx()))
                    points.forEach {
                        drawCircle(Accent.sky, 9.dp.toPx(), it)
                        drawCircle(Color.White, 3.dp.toPx(), it)
                    }
                }
                Row { bands.forEach { Text(it, Modifier.weight(1f), color = muted(), style = MaterialTheme.typography.labelSmall) } }
                Text("-12 dB · ketuk atau geser mendatar", color = muted(), style = MaterialTheme.typography.labelSmall)
            }
        }
        item {
            GlassCard {
                listOf("Bass Boost", "Loudness", "Lebarkan suara", "Pembatas puncak").forEach { SwitchItem(it, s.on(it)) { vm.flip(it) } }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Impor EQ", Modifier.weight(1f), Icons.Rounded.FileUpload) { importing = true }
                PillButton("Ekspor EQ", Modifier.weight(1f), Icons.Rounded.IosShare) { share(context, s.eq.joinToString(";")) }
            }
        }
    }
    if (importing) {
        val values = text.split(";").mapNotNull { it.trim().toFloatOrNull() }
        AlertDialog(
            onDismissRequest = { importing = false },
            title = { Text("Impor EQ") },
            text = { OutlinedTextField(text, { text = it }, label = { Text("10 angka dipisah titik koma") }) },
            confirmButton = {
                TextButton({
                    vm.set { copy(eq = values.map { it.coerceIn(-12f, 12f) }, eqPreset = "Kustom") }
                    importing = false
                }, enabled = values.size == 10) { Text("Impor") }
            },
            dismissButton = { TextButton({ importing = false }) { Text("Batal") } },
        )
    }
}
