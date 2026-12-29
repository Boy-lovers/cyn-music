package com.cyn.music.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyn.music.designsystem.*
import com.cyn.music.model.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*

private fun alignOf(a: LyricAlign) = when (a) {
    LyricAlign.Kiri -> TextAlign.Start
    LyricAlign.Tengah -> TextAlign.Center
    LyricAlign.Kanan -> TextAlign.End
}

@Composable
fun LyricsPane(s: CynState, vm: CynViewModel, modifier: Modifier) {
    LaunchedEffect(s.song.id) { vm.loadLyrics() }
    val progress by vm.progress.collectAsStateWithLifecycle()
    val now = progress.positionMs / 1000 + s.lyricOffset
    val active by rememberUpdatedState(s.lyrics.indexOfLast { it.timeSec >= 0 && it.timeSec <= now })
    val list = rememberLazyListState()
    var settings by remember { mutableStateOf(false) }
    LaunchedEffect(active, s.lyrics) { if (active >= 0 && !settings) list.animateScrollToItem((active - 2).coerceAtLeast(0)) }
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("−1 dtk") { vm.set { copy(lyricOffset = lyricOffset - 1) } }
            PillButton("Sinkron ${s.lyricOffset}", Modifier.weight(1f)) { vm.set { copy(lyricOffset = 0) } }
            PillButton("+1 dtk") { vm.set { copy(lyricOffset = lyricOffset + 1) } }
            PillButton("Aa", selected = settings) { settings = !settings }
        }
        when {
            settings -> Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { LyricOptions(s, vm) }
            s.lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
            s.lyrics.isEmpty() -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(s.lyricsError ?: "Lagu ini belum punya lirik", color = muted())
                Spacer(Modifier.height(10.dp))
                PillButton("Cari lagi") { vm.loadLyrics(force = true) }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                itemsIndexed(s.lyrics) { i, line ->
                    val chat = s.lyricStyle == LyricStyle.Chat
                    val right = chat && i % 2 == 1
                    val selected = i == active || line.timeSec < 0
                    val color by animateColorAsState(if (selected) Color.White else Color.White.copy(.45f), label = "lyric")
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (right) Alignment.CenterEnd else Alignment.CenterStart) {
                        val bubble = if (chat) Modifier.fillMaxWidth(.8f).liquidGlass(tint = Color.White.copy(if (i == active) .2f else .07f)).padding(12.dp)
                        else Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        Text(
                            line.text,
                            (if (line.timeSec >= 0) Modifier.pressable { vm.seek(((line.timeSec - s.lyricOffset) * 1000L).coerceAtLeast(0)) } else Modifier).then(bubble),
                            color = color, textAlign = if (chat) (if (right) TextAlign.End else TextAlign.Start) else alignOf(s.lyricAlign),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = s.lyricSize.sp, lineHeight = (s.lyricSize * 1.35f).sp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LyricOptions(s: CynState, vm: CynViewModel) {
    Segmented(listOf("Baris", "Chat"), s.lyricStyle.ordinal) { vm.set { copy(lyricStyle = LyricStyle.entries[it]) } }
    Segmented(listOf("Rata kiri", "Tengah", "Rata kanan"), s.lyricAlign.ordinal) { vm.set { copy(lyricAlign = LyricAlign.entries[it]) } }
    SliderItem("Ukuran teks", s.lyricSize, 14f..32f, "${s.lyricSize.toInt()} sp") { vm.set { copy(lyricSize = it) } }
}

/** 20 */
@Composable
fun LyricSettingsScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    Screen("Pengaturan lirik", Accent.iris, "Cyn Music", onBack = back) {
        item {
            GlassCard(Modifier.entrance(0)) {
                Text(
                    s.lyrics.firstOrNull { it.text != "♪" }?.text ?: "Contoh tampilan\nbaris lirik", Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    color = Accent.sky, textAlign = alignOf(s.lyricAlign),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = s.lyricSize.sp, lineHeight = (s.lyricSize * 1.4f).sp),
                )
            }
        }
        item { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { LyricOptions(s, vm) } }
    }
}
