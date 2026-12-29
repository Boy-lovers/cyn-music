package com.cyn.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

private val bands = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
private val eqPresets = mapOf(
    "Datar" to List(10) { 0f },
    "Bass Tebal" to listOf(7f, 6f, 5f, 2f, 0f, 0f, 0f, 0f, 1f, 1f),
    "Jernih" to listOf(-1f, -1f, 0f, 0f, 1f, 2f, 3f, 4f, 5f, 4f),
    "Konser" to listOf(3f, 2f, 0f, -1f, 0f, 2f, 3f, 3f, 4f, 3f),
    "Lo-Fi" to listOf(3f, 3f, 2f, 1f, 0f, -1f, -3f, -5f, -8f, -10f),
    "Pop" to listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, -1f, 1f, 2f),
    "Rock" to listOf(5f, 4f, 2f, 0f, -2f, -1f, 2f, 4f, 5f, 5f),
)

@Composable
fun EqPresetChips(s: CynState, vm: CynViewModel) {
    Chips(eqPresets.keys.toList(), s.eqPreset) { name -> vm.set { copy(eqPreset = name, eq = eqPresets.getValue(name)) } }
}

@Composable
fun EqBands(s: CynState, vm: CynViewModel) {
    Column {
        bands.forEachIndexed { i, name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.width(36.dp), color = muted(), style = MaterialTheme.typography.labelMedium)
                CynSlider(s.eq[i], { v -> vm.set { copy(eq = eq.toMutableList().also { it[i] = v }, eqPreset = "Kustom") } }, Modifier.weight(1f), -12f..12f)
                Text("%+.0f".format(s.eq[i]), Modifier.width(36.dp).padding(start = 8.dp), color = muted(), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** 16 */
@Composable
fun HiFiScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    var cacheMb by remember { mutableLongStateOf(vm.cacheMegabytes()) }
    Screen("Pemutaran & Hi-Fi", Accent.sky, if (s.format.isEmpty()) "Cyn Music" else s.format, onBack = back) {
        item { Heading("Kualitas streaming (berlaku di lagu berikutnya)") }
        item { Segmented(listOf("Hemat", "Seimbang", "Jernih", "Hi-Fi"), s.quality) { vm.set { copy(quality = it) } } }
        item { Note("Jernih dan Hi-Fi sama-sama memakai bitrate tertinggi yang disediakan sumber.") }
        item {
            GlassCard {
                SliderItem("Pudar antar lagu", s.fade, 0f..12f, "%.1f dtk".format(s.fade)) { vm.set { copy(fade = it) } }
                SwitchItem("Lewati bagian hening", s.on("Lewati bagian hening")) { vm.flip("Lewati bagian hening") }
                SliderItem("Kecepatan", s.speed, .5f..2f, "%.2fx".format(s.speed)) { vm.set { copy(speed = it) } }
                SliderItem("Nada", s.pitch, .5f..1.5f, "%.2fx".format(s.pitch)) { vm.set { copy(pitch = it) } }
            }
        }
        item {
            GlassCard {
                Item("Cache lagu", "$cacheMb MB dari 512 MB", Icons.Rounded.Storage)
                PillButton("Bersihkan cache", Modifier.fillMaxWidth(), Icons.Rounded.DeleteSweep) {
                    vm.clearCache()
                    cacheMb = vm.cacheMegabytes()
                }
            }
        }
        item { PillButton("Buka equalizer", Modifier.fillMaxWidth(), Icons.Rounded.Tune) { go(Route.EqBasic) } }
    }
}

/** 17 */
@Composable
fun EqBasicScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    fun pad(x: Float, y: Float) = vm.set {
        val tilt = (x - .5f) * 16f
        copy(
            padX = x, padY = y, eqPreset = "Ruang XY", eq = List(10) { (tilt * (it - 4.5f) / 4.5f).coerceIn(-12f, 12f) },
            toggles = if (y > .6f) toggles + "Lebarkan suara" else toggles - "Lebarkan suara",
        )
    }
    Screen("Equalizer basic & ruang", Accent.sky, "Cyn Music", onBack = back) {
        item { Segmented(listOf("Basic", "Pro"), 0) { if (it == 1) go(Route.EqPro) } }
        item { EqPresetChips(s, vm) }
        item { Heading("Ruang akustik XY") }
        item {
            GlassCard {
                Note("Atas: lapang · Bawah: dekat")
                val line = LocalCyn.current.line
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(1f)
                        .pointerInput(Unit) { detectTapGestures { p -> pad((p.x / size.width).coerceIn(0f, 1f), (1f - p.y / size.height).coerceIn(0f, 1f)) } }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                pad((change.position.x / size.width).coerceIn(0f, 1f), (1f - change.position.y / size.height).coerceIn(0f, 1f))
                            }
                        },
                ) {
                    drawLine(line, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2f)
                    drawLine(line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f)
                    val dot = Offset(s.padX * size.width, (1f - s.padY) * size.height)
                    drawCircle(Accent.sky.copy(.15f), size.width * (.1f + .2f * s.padY), dot)
                    drawCircle(Accent.sky, 11.dp.toPx(), dot)
                }
                Note("Kiri: hangat · Kanan: terang")
            }
        }
    }
}

/** 18 */
@Composable
fun EqProScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    val context = LocalContext.current
    var importing by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    Screen("Equalizer pro", Accent.sky, "Cyn Music", onBack = back) {
        item { EqPresetChips(s, vm) }
        item { GlassCard { EqBands(s, vm) } }
        item {
            GlassCard {
                listOf("Bass Boost", "Loudness", "Lebarkan suara").forEach { SwitchItem(it, s.on(it)) { vm.flip(it) } }
                Note("Efek bergantung pada dukungan perangkat.")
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
