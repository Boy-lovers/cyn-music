package com.cyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.*
import com.cyn.music.model.ThemeMode
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

/** 21 */
@Composable
fun AppearanceScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    var fps by remember { mutableIntStateOf(0) }
    var memory by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var start = 0L
        var frames = 0
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                frames++
                if (now - start >= 1_000_000_000L) {
                    fps = (frames * 1_000_000_000L / (now - start)).toInt()
                    memory = Runtime.getRuntime().run { (totalMemory() - freeMemory()) / 1_048_576 }
                    start = now
                    frames = 0
                }
            }
        }
    }
    Screen("Tampilan & performa", Accent.iris, "Kustomisasi visual", onBack = back) {
        item { Segmented(listOf("Terang", "Gelap", "Otomatis"), s.theme.ordinal) { vm.set { copy(theme = ThemeMode.entries[it]) } } }
        item {
            GlassCard(Modifier.entrance(1)) {
                Heading("Efek kaca")
                Segmented(listOf("Kaca bening", "Kaca buram"), if (s.blur < .5f) 0 else 1) { vm.set { copy(blur = if (it == 0) .2f else .8f) } }
                SliderItem("Intensitas buram", s.blur, 0f..1f, "${(s.blur * 100).toInt()}%") { vm.set { copy(blur = it) } }
                SliderItem("Opasitas kaca", s.glassOpacity, .3f..1f, "${(s.glassOpacity * 100).toInt()}%") { vm.set { copy(glassOpacity = it) } }
                SliderItem("Ukuran huruf", s.fontScale, .85f..1.25f, "${(s.fontScale * 100).toInt()}%") { vm.set { copy(fontScale = it) } }
                SwitchItem("Kurangi animasi", s.reduceMotion) { vm.set { copy(reduceMotion = !reduceMotion) } }
            }
        }
        item {
            GlassCard {
                Heading("Terukur saat ini")
                Text("$fps FPS · $memory MB memori aplikasi", color = Accent.mint, style = MaterialTheme.typography.titleLarge)
                Text("Pemantau ini sendiri memaksa layar menggambar terus.", color = muted(), style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Hemat", Modifier.weight(1f)) { vm.set { copy(blur = 0f, glassOpacity = 1f, reduceMotion = true) } }
                    PillButton("Seimbang", Modifier.weight(1f)) { vm.set { copy(blur = .55f, glassOpacity = .72f, reduceMotion = false) } }
                    PillButton("Maksimal", Modifier.weight(1f)) { vm.set { copy(blur = 1f, glassOpacity = .55f, reduceMotion = false) } }
                }
            }
        }
        item {
            GlassCard {
                Item("Dynamic Island Studio", icon = Icons.Rounded.SmartButton, onClick = { go(Route.Island) })
                Item("Kartu island & widget", icon = Icons.Rounded.Widgets, onClick = { go(Route.Cards) })
                Item("Gaya layar kunci", icon = Icons.Rounded.Lock, onClick = { go(Route.LockScreen) })
                Item("Widget beranda", icon = Icons.Rounded.Home, onClick = { go(Route.HomeWidget) })
            }
        }
    }
}

val islandStyles = listOf(
    "Malam" to listOf(Color(0xFF05060A), Color(0xFF151A35)),
    "Siang" to listOf(Color(0xFF7A5A12), Color(0xFF2E3550)),
    "Embun" to listOf(Color(0xFF173A35), Color(0xFF365C57)),
    "Kristal" to listOf(Color(0xFF39445C), Color(0xFF6B7A99)),
    "Senja" to listOf(Color(0xFF4A2348), Color(0xFF9A4A22)),
)

@Composable
fun Capsule(s: CynState, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(s.radius.dp)
    Row(
        modifier.fillMaxWidth().shadow((s.glow * 24).dp, shape, ambientColor = Accent.iris, spotColor = Accent.iris)
            .clip(shape).background(Brush.horizontalGradient(islandStyles[s.islandStyle].second))
            .border(1.dp, Accent.iris.copy(s.glow), shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(s.song.art, Modifier.size(46.dp), 12.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(s.song.artist, color = Color.White.copy(.65f), style = MaterialTheme.typography.labelSmall)
            Text(s.song.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
        Waveform(s.playing, Modifier.width(36.dp).height(24.dp), Accent.iris, 6)
    }
}

/** 22 */
@Composable
fun IslandScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    Screen("Dynamic Island Studio", Accent.iris, "Pratinjau kapsul di dalam aplikasi", onBack = back) {
        item { Capsule(s, Modifier.pressable(onClick = vm::toggle)) }
        item { Heading("Gaya visual") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                islandStyles.forEachIndexed { i, (name, colors) ->
                    Column(Modifier.weight(1f).pressable { vm.set { copy(islandStyle = i) } }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(colors))
                                .border(2.dp, if (s.islandStyle == i) Accent.iris else LocalCyn.current.line, RoundedCornerShape(14.dp)),
                        )
                        Text(name, color = LocalCyn.current.text, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            GlassCard {
                SliderItem("Kecerahan pendar", s.glow, 0f..1f, "${(s.glow * 100).toInt()}%") { vm.set { copy(glow = it) } }
                SliderItem("Radius sudut", s.radius, 8f..36f, "${s.radius.toInt()} dp") { vm.set { copy(radius = it) } }
            }
        }
        item { PillButton("Atur kartu & widget", Modifier.fillMaxWidth(), Icons.Rounded.Widgets) { go(Route.Cards) } }
    }
}
