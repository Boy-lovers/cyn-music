package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

@Composable
private fun WidgetCard(s: CynState, vm: CynViewModel, style: Int) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(s.song.art, Modifier.size(56.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                if (s.on("Artis")) Text(s.song.artist, color = muted(), style = MaterialTheme.typography.labelMedium)
                Text(s.song.title, color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium)
            }
            if (s.on("Tombol suka")) IconButton({ vm.favorite(s.song) }) {
                Icon(if (s.song.id in s.favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = LocalCyn.current.text)
            }
        }
        if (style >= 1) {
            Waveform(s.playing, Modifier.fillMaxWidth().height(32.dp))
            Controls(s, vm)
        }
        if (style == 2 && s.on("Lirik")) Text(s.lyrics.firstOrNull()?.text ?: "Buka lirik di pemutar untuk memuat", color = Accent.iris)
        if (style == 1 && s.on("Slider volume")) SliderItem("Volume", s.volume, 0f..1f, "${(s.volume * 100).toInt()}%") { vm.set { copy(volume = it) } }
    }
}

/** 23 */
@Composable
fun CardsScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Kartu island & widget", Accent.iris, "Tata letak pratinjau", onBack = back) {
        item { Segmented(listOf("Kompak", "Penuh", "Lirik aktif"), s.widgetStyle) { vm.set { copy(widgetStyle = it) } } }
        item { WidgetCard(s, vm, s.widgetStyle) }
        item {
            GlassCard {
                Heading("Tampilan elemen")
                listOf("Artis", "Lirik", "Tombol suka", "Slider volume").forEach { SwitchItem(it, s.on(it)) { vm.flip(it) } }
                SliderItem("Radius sudut", s.radius, 8f..36f, "${s.radius.toInt()} dp") { vm.set { copy(radius = it) } }
            }
        }
        item { Note("Widget Android (AppWidget) belum dibuat. Ini pratinjau desain.") }
    }
}

private val lockNames = listOf("Klasik", "Poster", "Minima", "Sinema", "Piringan", "Raksasa")

@Composable
private fun LockPreview(s: CynState, style: Int) {
    Box(
        Modifier.fillMaxWidth().height(430.dp).clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF152A38), Color(0xFF3A244A), Color(0xFF09090D)))),
    ) {
        if (style == 1 || style == 3) Artwork(if (style == 1) s.song.art else 3, Modifier.fillMaxSize(), 0.dp)
        Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val clockSize = if (style == 5) 96.sp else 52.sp
            Text(java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH.mm")), color = Color.White, style = MaterialTheme.typography.headlineLarge.copy(fontSize = clockSize, lineHeight = clockSize))
            Spacer(Modifier.weight(1f))
            when (style) {
                4 -> Box(Modifier.size(170.dp).clip(CircleShape).background(Color.Black), contentAlignment = Alignment.Center) {
                    Artwork(s.song.art, Modifier.size(70.dp), 35.dp)
                }
                0 -> Artwork(s.song.art, Modifier.size(150.dp), 20.dp)
                else -> Unit
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(.55f)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.song.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(s.song.artist, color = Color.White.copy(.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.padding(top = 8.dp)) {
                    listOf(Icons.Rounded.SkipPrevious, if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Icons.Rounded.SkipNext).forEach {
                        Icon(it, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

/** 24 */
@Composable
fun LockStyleScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    Screen("Gaya layar kunci", Accent.amber, "Pratinjau tema pemutar", onBack = back) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lockNames.forEachIndexed { i, name -> PillButton(name, selected = s.lockStyle == i) { vm.set { copy(lockStyle = i) } } }
            }
        }
        item { LockPreview(s, s.lockStyle) }
        item {
            PillButton(if (s.appliedLockStyle == s.lockStyle) "Tema dipakai" else "Terapkan tema", Modifier.fillMaxWidth(), Icons.Rounded.Check) {
                vm.set { copy(appliedLockStyle = lockStyle, notice = "Tema pratinjau diterapkan") }
            }
        }
        item { PillButton("Lihat widget beranda", Modifier.fillMaxWidth()) { go(Route.HomeWidget) } }
        item { Note("Android tidak mengizinkan aplikasi mengganti layar kunci sistem; kontrol media mengikuti MediaSession.") }
    }
}

/** 25 */
@Composable
fun HomeWidgetScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Widget beranda", Accent.sky, "Simulasi layar utama perangkat", onBack = back) {
        item { Capsule(s) }
        item { WidgetCard(s, vm, 1) }
        listOf(
            listOf("Musik" to Icons.Rounded.MusicNote, "Setelan" to Icons.Rounded.Settings, "Galeri" to Icons.Rounded.Image, "Pesan" to Icons.Rounded.ChatBubble),
            listOf("Telepon" to Icons.Rounded.Call, "Kontak" to Icons.Rounded.Person, "Peramban" to Icons.Rounded.Language, "Kamera" to Icons.Rounded.PhotoCamera),
        ).forEach { row ->
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { (name, icon) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(60.dp).liquidGlass(RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                                Icon(icon, null, Modifier.size(30.dp), tint = LocalCyn.current.text)
                            }
                            Text(name, color = LocalCyn.current.text, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item { Note("Simulasi di dalam aplikasi, bukan widget yang terpasang.") }
    }
}
