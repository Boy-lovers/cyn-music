package com.cyn.music.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyn.music.data.DemoLyricsRepository
import com.cyn.music.data.LyricsRepository
import com.cyn.music.designsystem.*
import com.cyn.music.model.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

/** 08 */
@Composable
fun LyricsScreen(s: CynState, vm: CynViewModel, go: (Route) -> Unit, back: () -> Unit) {
    val repo: LyricsRepository = remember { DemoLyricsRepository() }
    val lines by produceState(emptyList<LyricLine>(), s.song.id) { value = repo.lyrics(s.song.id) }
    val now = s.position + s.lyricOffset
    val active = lines.indexOfLast { it.timeSec <= now }
    Screen("Lirik", Accent.aqua, "${s.song.title} · lirik contoh", onBack = back, actions = {
        RoundButton(Icons.Rounded.Tune, "Pengaturan lirik") { go(Route.LyricSettings) }
    }) {
        item { Segmented(listOf("Baris", "Chat duet"), s.lyricStyle.ordinal) { vm.set { copy(lyricStyle = LyricStyle.entries[it]) } } }
        item { SeekBar(s, vm) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayPause(s.playing, 48, vm::toggle)
                PillButton("−1 dtk", Modifier.weight(1f)) { vm.set { copy(lyricOffset = lyricOffset - 1) } }
                PillButton("Sinkron ${s.lyricOffset}", Modifier.weight(1f)) { vm.set { copy(lyricOffset = 0) } }
                PillButton("+1 dtk", Modifier.weight(1f)) { vm.set { copy(lyricOffset = lyricOffset + 1) } }
            }
        }
        lines.forEachIndexed { i, line ->
            item(key = line.timeSec) {
                val chat = s.lyricStyle == LyricStyle.Chat
                val selected = i == active
                val color by animateColorAsState(if (selected) LocalCyn.current.text else muted(), label = "lyric")
                val align = if (chat) {
                    if (line.singer == 0) TextAlign.Start else TextAlign.End
                } else when (s.lyricAlign) {
                    LyricAlign.Kiri -> TextAlign.Start
                    LyricAlign.Tengah -> TextAlign.Center
                    LyricAlign.Kanan -> TextAlign.End
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = if (chat && line.singer == 1) Alignment.CenterEnd else Alignment.CenterStart) {
                    Column(
                        Modifier.fillMaxWidth(if (chat) .78f else 1f).pressable { vm.seek(line.timeSec - s.lyricOffset) }
                            .liquidGlass(tint = if (selected) Accent.aqua.copy(.24f) else if (chat) null else Color.Transparent)
                            .padding(14.dp),
                    ) {
                        Text(line.text, Modifier.fillMaxWidth(), color = color, textAlign = align, fontSize = s.lyricSize.sp, lineHeight = (s.lyricSize * 1.35f).sp, style = MaterialTheme.typography.titleMedium.copy(fontSize = s.lyricSize.sp))
                        line.note?.let { Text(it, Modifier.fillMaxWidth(), color = muted(), textAlign = align, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
        item { DemoNote("Lirik contoh. Terjemahan menunggu penyedia berlisensi.") }
    }
}
