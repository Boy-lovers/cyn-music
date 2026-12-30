package com.cyn.music.ui.screens

import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.data.Prefs
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.media.IslandController
import com.cyn.music.media.IslandState
import com.cyn.music.ui.components.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().panel().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun Slide(title: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, onChange: (Float) -> Unit) {
    Column {
        Row {
            Text(title, Modifier.weight(1f), color = Ink)
            Text(shown, color = Muted)
        }
        val span = range.endInclusive - range.start
        CynSlider((value - range.start) / span, { onChange(range.start + it * span) }, Ink) {}
    }
}

@Composable
private fun IslandSettings() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(AndroidSettings.canDrawOverlays(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            allowed = AndroidSettings.canDrawOverlays(context)
            delay(700)
        }
    }
    DisposableEffect(Unit) {
        IslandState.previewing = true
        onDispose { IslandState.previewing = false }
    }
    Group {
        SwitchRow("Dynamic Island", Prefs.island && allowed) { on ->
            Prefs.island = on
            if (on && !allowed) context.startActivity(IslandController.permissionIntent(context))
        }
        Text(
            if (allowed) "Muncul saat ada lagu di pemutar. Ketuk kapsul untuk membuka kartu."
            else "Butuh izin \"Tampilkan di atas aplikasi lain\". Diminta saat sakelar diaktifkan.",
            color = Muted,
        )
        SwitchRow("Tampilkan juga di dalam Cyn Music", Prefs.islandInApp) { Prefs.islandInApp = it }
        Slide("Posisi dari atas", Prefs.islandY, 0f..90f, "${Prefs.islandY.toInt()} dp") { Prefs.islandY = it }
        Slide("Lebar kapsul", Prefs.islandWidth, 190f..320f, "${Prefs.islandWidth.toInt()} dp") { Prefs.islandWidth = it }
        Segmented(listOf("Malam", "Siang", "Embun", "Kristal", "Senja"), Prefs.islandStyle) { Prefs.islandStyle = it }
        Text("Bila kapsul diletakkan di area bilah status, ketukan ditangkap sistem. Turunkan posisinya sampai bisa diketuk.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

private fun folderSize(folder: File): Long = folder.walkTopDown().filter { it.isFile }.map { it.length() }.sum()

@Composable
fun SettingsScreen(page: String, go: (String) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cache by remember { mutableLongStateOf(0L) }
    LaunchedEffect(page) { if (page == "data") cache = withContext(Dispatchers.IO) { folderSize(context.cacheDir) } }
    val titles = mapOf(
        "settings" to "Pengaturan", "playback" to "Pemutaran", "lyricset" to "Lirik", "appearance" to "Tampilan",
        "island" to "Dynamic Island", "performance" to "Performa", "general" to "Umum", "data" to "Data", "about" to "Info Cyn Music",
    )
    Page(Color(0xFF8C93F5)) {
        item { TopBar(titles[page] ?: "Pengaturan", back) }
        when (page) {
            "playback" -> {
                item {
                    Group {
                        Text("Kualitas stream", color = Ink)
                        Segmented(listOf("Hemat", "Seimbang", "Tertinggi"), Prefs.quality) { Prefs.quality = it }
                        Slide("Pudar antar lagu", Prefs.fade, 0f..8f, "%.1f dtk".format(Prefs.fade)) { Prefs.fade = it }
                        SwitchRow("Siapkan lagu berikutnya", Prefs.preload) { Prefs.preload = it }
                    }
                }
                item { Group { Text("Timer tidur", color = Ink); TimerControls(Ink) } }
            }
            "lyricset" -> item {
                Group {
                    Text("Contoh baris lirik", Modifier.fillMaxWidth(), color = Ink, style = lyricStyle())
                    Segmented(listOf("Baris", "Chat"), if (Prefs.lyricChat) 1 else 0) { Prefs.lyricChat = it == 1 }
                    Segmented(listOf("Kiri", "Tengah", "Kanan"), Prefs.lyricAlign) { Prefs.lyricAlign = it }
                    Slide("Ukuran teks", Prefs.lyricSize, 16f..34f, "${Prefs.lyricSize.toInt()}") { Prefs.lyricSize = it }
                    SwitchRow("Tampil di bawah judul", Prefs.lyricOnCover) { Prefs.lyricOnCover = it }
                }
            }
            "appearance" -> item {
                Group {
                    Text("Tema", color = Ink)
                    Segmented(listOf("Terang", "Gelap", "Otomatis"), Prefs.theme) { Prefs.theme = it }
                    SwitchRow("Kaca buram", Prefs.glass) { Prefs.glass = it }
                    Slide("Keburaman", Prefs.blur, 0f..1f, "${(Prefs.blur * 100).toInt()}%") { Prefs.blur = it }
                    Slide("Kepekatan kaca", Prefs.tint, .2f..85f / 100f, "${(Prefs.tint * 100).toInt()}%") { Prefs.tint = it }
                    Text("Tata letak pemutar", color = Ink)
                    Segmented(listOf("Tegak", "Klasik", "Kartu Kaca"), Prefs.layout) { Prefs.layout = it }
                    SwitchRow("Nama di bilah tab", Prefs.tabLabels) { Prefs.tabLabels = it }
                    SwitchRow("Lipat dock saat menggulir", Prefs.foldDock) { Prefs.foldDock = it }
                }
            }
            "island" -> item { IslandSettings() }
            "performance" -> item {
                val active = listOf(Prefs.glass, !Prefs.reduceMotion, Prefs.foldDock).count { it }
                Group {
                    Text("$active/3 efek aktif", color = Ink, style = MaterialTheme.typography.headlineMedium)
                    SwitchRow("Hemat animasi", Prefs.reduceMotion) { Prefs.reduceMotion = it }
                    SwitchRow("Kaca buram", Prefs.glass) { Prefs.glass = it }
                    SwitchRow("Lipat dock", Prefs.foldDock) { Prefs.foldDock = it }
                }
            }
            "general" -> item {
                Group {
                    OutlinedTextField(Prefs.name, { Prefs.name = it.take(24) }, Modifier.fillMaxWidth(), label = { Text("Nama panggilan") }, singleLine = true)
                }
            }
            "data" -> item {
                Group {
                    Text("Cache gambar & berkas sementara: ${cache / 1_048_576} MB", color = Ink)
                    SolidButton({
                        scope.launch {
                            cache = withContext(Dispatchers.IO) {
                                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                folderSize(context.cacheDir)
                            }
                        }
                    }) { Text("Bersihkan cache") }
                    Text("Riwayat putar, pencarian, dan statistik: ${Library.history.size} lagu", color = Ink)
                    LineButton({ Library.clearHistory() }) { Text("Hapus riwayat") }
                }
            }
            "about" -> item {
                Group {
                    Text("Cyn Music 3.0 (Tahap 3)", color = Ink, style = MaterialTheme.typography.titleMedium)
                    Text("Pustaka: Media3, Haze, Coil, OkHttp, NewPipeExtractor (GPL-3.0). Font Plus Jakarta Sans (OFL). Lirik: LrcLib, Lyrics.ovh.", color = Muted)
                }
            }
            else -> item {
                Group {
                    NavRow("Pemutaran", icon = Icons.Rounded.PlayCircle) { go("playback") }
                    NavRow("Lirik", icon = Icons.Rounded.Lyrics) { go("lyricset") }
                    NavRow("Tampilan", icon = Icons.Rounded.Palette) { go("appearance") }
                    NavRow("Dynamic Island", icon = Icons.Rounded.SmartButton) { go("island") }
                    NavRow("Performa", icon = Icons.Rounded.Speed) { go("performance") }
                    NavRow("Umum", icon = Icons.Rounded.Tune) { go("general") }
                    NavRow("Data", icon = Icons.Rounded.Storage) { go("data") }
                    NavRow("Info Cyn Music", icon = Icons.Rounded.Info) { go("about") }
                }
            }
        }
    }
}
