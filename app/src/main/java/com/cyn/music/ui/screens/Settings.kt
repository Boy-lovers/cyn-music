package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Library
import com.cyn.music.data.Prefs
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.pressable
import com.cyn.music.ui.CynViewModel
import com.cyn.music.ui.components.*
import java.io.File
import kotlinx.coroutines.Dispatchers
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

private fun folderSize(folder: File): Long = folder.walkTopDown().filter { it.isFile }.map { it.length() }.sum()

@Composable
fun SettingsScreen(page: String, vm: CynViewModel, go: (String) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cache by remember { mutableLongStateOf(0L) }
    LaunchedEffect(page) { if (page == "data") cache = withContext(Dispatchers.IO) { folderSize(context.cacheDir) } }
    val titles = mapOf(
        "settings" to "Pengaturan", "playback" to "Pemutaran", "lyricset" to "Lirik", "appearance" to "Tampilan",
        "island" to "Dynamic Island & Widget", "performance" to "Performa", "general" to "Umum", "data" to "Data", "about" to "Info Cyn Music",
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
                    SwitchRow("Lampu peri di Beranda", Prefs.lamps) { Prefs.lamps = it }
                    Text("Tata letak pemutar", color = Ink)
                    Segmented(listOf("Tegak", "Klasik", "Kartu Kaca"), Prefs.layout) { Prefs.layout = it }
                    SwitchRow("Nama di bilah tab", Prefs.tabLabels) { Prefs.tabLabels = it }
                    SwitchRow("Lipat dock saat menggulir", Prefs.foldDock) { Prefs.foldDock = it }
                }
            }
            "island" -> item {
                val looks = listOf(Color(0xFF0B0D14), Color(0xFF7A5A12), Color(0xFF1E4A44), Color(0xFF46536F), Color(0xFF6E3048))
                val widths = listOf(1f, .55f, 1f)
                Group {
                    Text("Ini pratinjau saja. Widget sistem dibuat di tahap berikutnya.", color = Muted)
                    Row(
                        Modifier.fillMaxWidth(widths[Prefs.widgetSize]).align(Alignment.CenterHorizontally)
                            .background(Brush.horizontalGradient(listOf(looks[Prefs.islandStyle], Color(0xFF151821))), RoundedCornerShape(28.dp))
                            .padding(if (Prefs.widgetSize == 2) 24.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = Color.White)
                        Text(vm.current?.title ?: "Belum ada lagu", Modifier.padding(start = 10.dp), color = Color.White, maxLines = 1)
                    }
                    Segmented(listOf("4x2", "2x2", "Besar"), Prefs.widgetSize) { Prefs.widgetSize = it }
                    Segmented(listOf("Malam", "Siang", "Embun", "Kristal", "Senja"), Prefs.islandStyle) { Prefs.islandStyle = it }
                }
            }
            "performance" -> item {
                val active = listOf(Prefs.glass, !Prefs.reduceMotion, Prefs.lamps, Prefs.foldDock).count { it }
                Group {
                    Text("$active/4 efek aktif", color = Ink, style = MaterialTheme.typography.headlineMedium)
                    SwitchRow("Hemat animasi", Prefs.reduceMotion) { Prefs.reduceMotion = it }
                    SwitchRow("Kaca buram", Prefs.glass) { Prefs.glass = it }
                    SwitchRow("Lampu peri", Prefs.lamps) { Prefs.lamps = it }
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
                    Button({
                        scope.launch {
                            cache = withContext(Dispatchers.IO) {
                                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                folderSize(context.cacheDir)
                            }
                        }
                    }) { Text("Bersihkan cache") }
                    Text("Riwayat putar, pencarian, dan statistik: ${Library.history.size} lagu", color = Ink)
                    OutlinedButton({ Library.clearHistory() }) { Text("Hapus riwayat") }
                }
            }
            "about" -> item {
                Group {
                    Text("Cyn Music 2.0 (Tahap 2)", color = Ink, style = MaterialTheme.typography.titleMedium)
                    Text("Pustaka: Media3, Haze, Coil, OkHttp, NewPipeExtractor (GPL-3.0). Font Plus Jakarta Sans (OFL). Lirik: LrcLib, Lyrics.ovh.", color = Muted)
                }
            }
            else -> item {
                Group {
                    NavRow("Pemutaran", icon = Icons.Rounded.PlayCircle) { go("playback") }
                    NavRow("Lirik", icon = Icons.Rounded.Lyrics) { go("lyricset") }
                    NavRow("Tampilan", icon = Icons.Rounded.Palette) { go("appearance") }
                    NavRow("Dynamic Island & Widget", icon = Icons.Rounded.Widgets) { go("island") }
                    NavRow("Performa", icon = Icons.Rounded.Speed) { go("performance") }
                    NavRow("Umum", icon = Icons.Rounded.Tune) { go("general") }
                    NavRow("Data", icon = Icons.Rounded.Storage) { go("data") }
                    NavRow("Info Cyn Music", icon = Icons.Rounded.Info) { go("about") }
                }
            }
        }
    }
}
