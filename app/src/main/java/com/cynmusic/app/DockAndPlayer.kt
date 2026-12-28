package com.cynmusic.app

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

data class DockTab(val label: String, val icon: ImageVector)

@Composable
fun FairyLightsBar(modifier: Modifier = Modifier) {
    val bulbColors = remember { listOf(Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4CC9F0), Color(0xFFFF6B6B), Color(0xFFFF9F1C), Color(0xFFA855F7)) }
    Canvas(modifier = modifier.fillMaxWidth().height(26.dp)) {
        val path = Path().apply {
            moveTo(0f, size.height * 0.28f)
            val seg = size.width / 3f
            for (i in 0..2) quadraticTo(i * seg + seg * 0.5f, size.height * 0.78f, (i + 1) * seg, size.height * 0.28f)
        }
        drawPath(path, color = Color(0x55FFFFFF), style = Stroke(width = 2f))
        for (i in 1 until 16) {
            val t = i.toFloat() / 16f
            val x = size.width * t
            val y = size.height * 0.28f + abs(sin((t * 3f) * Math.PI).toFloat()) * size.height * 0.28f
            val c = bulbColors[i % bulbColors.size]
            drawCircle(c.copy(alpha = 0.28f), 14f, Offset(x, y + 6f))
            drawCircle(c, 5.5f, Offset(x, y + 6f))
        }
    }
}

@Composable
fun CroppedThumb(url: String, desc: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(10.dp))) {
        AsyncImage(url, desc, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.36f; scaleY = 1.36f })
    }
}

private fun glassStyle(alpha: Float = 0.42f): HazeStyle = HazeStyle(
    backgroundColor = Color(0xFF0A0C12),
    tint = HazeTint(Color(0xFF141822).copy(alpha = alpha)),
    blurRadius = 24.dp,
    noiseFactor = 0.05f
)

@Composable
fun MiniPlayerCapsule(
    hazeState: HazeState, track: Track, isPlaying: Boolean, isBuffering: Boolean, isLiked: Boolean,
    onOpen: () -> Unit, onDragDelta: (Float) -> Unit, onDragEnd: () -> Unit,
    onTogglePlay: () -> Unit, onNext: () -> Unit, onToggleLike: () -> Unit
) {
    val shape = RoundedCornerShape(31.dp)
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp).clip(shape)
            .hazeEffect(state = hazeState, style = glassStyle(0.46f))
            .border(0.9.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x22FFFFFF))), shape)
            .pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { onDragEnd() }, onDragCancel = { onDragEnd() }, onVerticalDrag = { _, d -> onDragDelta(d) }) }
            .clickable { onOpen() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape)) {
            AsyncImage(track.thumbUrl, track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.36f; scaleY = 1.36f })
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
            Text(track.artist, color = Color(0xB3FFFFFF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onToggleLike, modifier = Modifier.size(42.dp)) {
            Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = if (isLiked) Color(0xFFFF4D6D) else Color(0xDDFFFFFF))
        }
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(42.dp)) {
            if (isBuffering) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        IconButton(onClick = onNext, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White)
        }
    }
}

@Composable
fun LiquidGlassDockRow(
    hazeState: HazeState, tabs: List<DockTab>, selectedTab: Int, searchActive: Boolean,
    onSelectTab: (Int) -> Unit, onSearchClick: () -> Unit
) {
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val tabWidthPx = if (trackWidthPx > 0f) trackWidthPx / tabs.size else 0f
    val maxOffset = (tabWidthPx * (tabs.size - 1)).coerceAtLeast(0f)
    val animatedOffset by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetPx else selectedTab * tabWidthPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "lensOffset"
    )
    val pillBorderBrush = if (isDragging) Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF3B82F6), Color(0xFFFFFFFF), Color(0xFFA855F7), Color(0xFFFF8C24)))
    else Brush.verticalGradient(listOf(Color(0x78FFFFFF), Color(0x28FFFFFF)))
    val dockShape = RoundedCornerShape(32.dp)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.weight(1f).height(64.dp).clip(dockShape)
                .hazeEffect(state = hazeState, style = glassStyle(0.42f))
                .border(0.9.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x22FFFFFF))), dockShape)
                .padding(5.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(tabs.size, tabWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { start -> isDragging = true; dragOffsetPx = (start.x - tabWidthPx / 2f).coerceIn(0f, maxOffset) },
                        onDragEnd = {
                            val target = if (tabWidthPx > 0f) (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex) else selectedTab
                            isDragging = false; onSelectTab(target)
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { _, d -> dragOffsetPx = (dragOffsetPx + d).coerceIn(0f, maxOffset) }
                    )
                }
        ) {
            if (tabWidthPx > 0f && !searchActive) {
                Box(
                    Modifier.offset { IntOffset(animatedOffset.roundToInt(), 0) }
                        .fillMaxHeight().fillMaxWidth(1f / tabs.size).clip(RoundedCornerShape(27.dp))
                        .background(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x16FFFFFF))))
                        .border(if (isDragging) 1.8.dp else 0.9.dp, pillBorderBrush, RoundedCornerShape(27.dp))
                )
            }
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val active = !searchActive && index == selectedTab
                    val tint by animateColorAsState(if (active) Color.White else Color(0x99FFFFFF), label = "tabTint")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { onSelectTab(index) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(tab.label, color = tint, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }
        Box(
            Modifier.size(64.dp).clip(CircleShape)
                .hazeEffect(state = hazeState, style = glassStyle(if (searchActive) 0.56f else 0.42f))
                .border(0.9.dp, if (searchActive) Color(0xAAFFFFFF) else Color(0x55FFFFFF), CircleShape)
                .clickable { onSearchClick() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Search, "Cari", tint = Color.White, modifier = Modifier.size(26.dp)) }
    }
}

@Composable
fun FullPlayerOverlay(
    track: Track, queue: List<Track>, isPlaying: Boolean, isBuffering: Boolean, isLiked: Boolean,
    positionMs: Long, durationMs: Long, qualityLabel: String, lyrics: List<LyricLine>, lyricsLoading: Boolean,
    lyricStyle: String, playerLayout: String, playerBackdrop: String, eqPreset: String,
    onChangeLyricStyle: (String) -> Unit, onChangeLayout: (String) -> Unit, onChangeBackdrop: (String) -> Unit,
    onChangeEq: (String) -> Unit, onSelectQueueTrack: (Track) -> Unit,
    onClose: () -> Unit, onDragDismissDelta: (Float) -> Unit, onDragDismissEnd: () -> Unit,
    onTogglePlay: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    onToggleLike: () -> Unit, onSeek: (Long) -> Unit, onToast: (String) -> Unit
) {
    var mode by remember { mutableStateOf("audio") }
    var activeSheet by remember { mutableStateOf<String?>(null) }
    val safeDuration = durationMs.coerceAtLeast(1L)
    val activeIdx = remember(positionMs, lyrics) { if (lyrics.isEmpty()) -1 else lyrics.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0) }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx, mode) { if (mode == "lyrics" && activeIdx >= 0) listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
    val nextTrack = remember(queue, track) { if (queue.isEmpty()) null else queue[(queue.indexOfFirst { it.id == track.id } + 1) % queue.size] }

    Box(Modifier.fillMaxSize().background(Color(0xFF07080C)).pointerInput(Unit) { detectTapGestures {} }) {
        if (playerBackdrop == "kabut") {
            AsyncImage(
                track.thumbUrl, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.48f; scaleY = 1.48f; alpha = 0.56f }
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(64.dp) else Modifier)
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x7807080C), Color(0xB407080C), Color(0xF507080C)))))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.fillMaxWidth().pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { onDragDismissEnd() }, onDragCancel = { onDragDismissEnd() }, onVerticalDrag = { _, d -> onDragDismissDelta(d) }) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color(0x44FFFFFF)))
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.KeyboardArrowDown, "Tutup", tint = Color.White, modifier = Modifier.size(30.dp)) }
                    Column(Modifier.weight(1f)) {
                        Text("Lagu sekarang", color = Color(0x99FFFFFF), fontSize = 11.sp)
                        Text(track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { activeSheet = "view" }) { Icon(Icons.Rounded.Devices, "Tampilan", tint = Color.White) }
                    IconButton(onClick = { activeSheet = "menu" }) { Icon(Icons.Rounded.MoreHoriz, "Menu", tint = Color.White) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (mode == "audio") {
                    val corner = when (playerLayout) { "klasik" -> 12.dp; "kartu" -> 32.dp; else -> 26.dp }
                    Box(
                        Modifier.fillMaxWidth(if (playerLayout == "klasik") 0.92f else 1f).aspectRatio(1f).clip(RoundedCornerShape(corner))
                            .border(0.8.dp, Color(0x38FFFFFF), RoundedCornerShape(corner))
                            .pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { onDragDismissEnd() }, onDragCancel = { onDragDismissEnd() }, onVerticalDrag = { _, d -> onDragDismissDelta(d) }) }
                    ) {
                        AsyncImage(track.thumbUrl, track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.36f; scaleY = 1.36f })
                    }
                } else {
                    when {
                        lyricsLoading -> CircularProgressIndicator(color = Color.White)
                        lyrics.isEmpty() -> Text("Lagu ini belum punya lirik", color = Color(0xAAFFFFFF), fontSize = 15.sp)
                        else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(lyrics) { idx, line ->
                                val active = idx == activeIdx
                                if (lyricStyle == "chat") {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (idx % 2 == 0) Arrangement.Start else Arrangement.End) {
                                        Box(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp)).background(if (active) Color(0x3CFFFFFF) else Color(0x18FFFFFF)).clickable { onSeek(line.timeMs) }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            Text(line.text, color = if (active) Color.White else Color(0x88FFFFFF), fontSize = if (active) 16.sp else 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                                        }
                                    }
                                } else {
                                    Text(line.text, color = if (active) Color.White else Color(0x66FFFFFF), fontSize = if (active) 22.sp else 18.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, lineHeight = if (active) 30.sp else 26.sp, modifier = Modifier.fillMaxWidth().clickable { onSeek(line.timeMs) })
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x28FFFFFF)).border(0.7.dp, Color(0x38FFFFFF), RoundedCornerShape(20.dp)).padding(3.dp)) {
                PlayerModePill("Audio", mode == "audio") { mode = "audio" }
                PlayerModePill("Lirik", mode == "lyrics") { mode = "lyrics" }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Color(0xAAFFFFFF), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0x22FFFFFF))) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Suka", tint = if (isLiked) Color(0xFFFF4D6D) else Color.White)
                }
            }
            Slider(value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f), onValueChange = { onSeek((it * safeDuration).toLong()) }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x44FFFFFF)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = Color(0xAAFFFFFF), fontSize = 11.sp)
                Text(qualityLabel, color = Color(0xAAFFFFFF), fontSize = 11.sp)
                Text("-${formatTime((safeDuration - positionMs).coerceAtLeast(0L))}", color = Color(0xAAFFFFFF), fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeSheet = "timer" }) { Icon(Icons.Rounded.Timer, "Timer", tint = Color(0xCCFFFFFF)) }
                IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, "Prev", tint = Color.White, modifier = Modifier.size(34.dp)) }
                Box(Modifier.size(68.dp).clip(CircleShape).background(Color.White).clickable { onTogglePlay() }, contentAlignment = Alignment.Center) {
                    if (isBuffering) CircularProgressIndicator(color = Color.Black, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                    else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(34.dp)) }
                IconButton(onClick = { activeSheet = "sound" }) { Icon(Icons.Rounded.Tune, "Suara", tint = Color(0xCCFFFFFF)) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x22FFFFFF)).border(0.6.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp)).clickable { activeSheet = "queue" }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (nextTrack != null) {
                    CroppedThumb(nextTrack.thumbUrl, nextTrack.title, Modifier.size(36.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Setelah ini", color = Color(0x88FFFFFF), fontSize = 10.sp)
                        Text(nextTrack.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(Icons.Rounded.QueueMusic, "Antrean", tint = Color(0xCCFFFFFF), modifier = Modifier.size(22.dp))
            }
        }
        if (activeSheet != null) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { activeSheet = null }, contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color(0xF2151820)).border(0.7.dp, Color(0x2EFFFFFF), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).navigationBarsPadding().pointerInput(Unit) { detectTapGestures {} }.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(42.dp).height(4.dp).clip(CircleShape).background(Color(0x44FFFFFF)).align(Alignment.CenterHorizontally))
                    when (activeSheet) {
                        "queue" -> {
                            Text("Antrean (${queue.size} lagu)", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            LazyColumn(Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(queue) { _, t ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (t.id == track.id) Color(0x28FFFFFF) else Color(0x10FFFFFF)).clickable { onSelectQueueTrack(t); activeSheet = null }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        CroppedThumb(t.thumbUrl, t.title, Modifier.size(40.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(t.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(t.artist, color = Color(0x99FFFFFF), fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        "view" -> {
                            Text("Tampilan pemutar", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("tegak" to "Tegak", "klasik" to "Klasik", "kartu" to "Kartu Kaca").forEach { (k, l) -> ChipBtn(l, playerLayout == k) { onChangeLayout(k) } } }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ChipBtn("Kabut sampul", playerBackdrop == "kabut") { onChangeBackdrop("kabut") }; ChipBtn("Warna polos", playerBackdrop == "polos") { onChangeBackdrop("polos") } }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ChipBtn("Baris", lyricStyle == "baris") { onChangeLyricStyle("baris") }; ChipBtn("Chat", lyricStyle == "chat") { onChangeLyricStyle("chat") } }
                        }
                        "sound" -> {
                            Text("Suara & Equalizer", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            listOf("Asli", "Bass tebal", "Jernih", "Lirih", "Konser", "Keliling", "Lo-fi", "Cepat").chunked(4).forEach { r ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEach { p -> ChipBtn(p, eqPreset == p) { onChangeEq(p); onToast("EQ: $p") } } }
                            }
                        }
                        "timer" -> {
                            Text("Timer tidur", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("15 mnt", "30 mnt", "60 mnt", "Mati").forEach { t -> ChipBtn(t, false) { onToast("Timer: $t"); activeSheet = null } } }
                        }
                        "menu" -> {
                            Text(track.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} · $qualityLabel", color = Color(0xAAFFFFFF), fontSize = 13.sp)
                            ChipBtn("Tutup menu", true) { activeSheet = null }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerModePill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (active) Color.White else Color.Transparent).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(label, color = if (active) Color.Black else Color(0xCCFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ChipBtn(label: String, active: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(if (active) Color.White else Color(0x20FFFFFF)).border(0.6.dp, if (active) Color.White else Color(0x30FFFFFF), RoundedCornerShape(16.dp)).clickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
