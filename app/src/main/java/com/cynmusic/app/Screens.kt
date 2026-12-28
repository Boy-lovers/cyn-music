package com.cynmusic.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0x18FFFFFF)).border(0.7.dp, Color(0x2BFFFFFF), RoundedCornerShape(22.dp)).padding(16.dp), content = content)
}

@Composable
fun TrackRow(track: Track, active: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (active) Color(0x26FFFFFF) else Color(0x10FFFFFF)).border(0.5.dp, if (active) Color(0x55FFFFFF) else Color(0x18FFFFFF), RoundedCornerShape(14.dp)).clickable { onClick() }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        CroppedThumb(track.thumbUrl, track.title, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = Color(0x99FFFFFF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (active) Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(20.dp))
        else Text(formatTime(track.durationSec * 1000L), color = Color(0x77FFFFFF), fontSize = 11.sp)
    }
}

@Composable
fun BerandaScreen(state: PersistedState, currentTrack: Track, songs: List<Track>, onPlayTrack: (Track, List<Track>) -> Unit, onShuffle: () -> Unit, onQuickSearch: (String) -> Unit) {
    val tier = streakTierFor(state.streakDays)
    var tasteTab by remember { mutableStateOf("Campur") }
    var mood by remember { mutableStateOf("Semua") }
    LazyColumn(contentPadding = PaddingValues(bottom = 175.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            if (state.fairyLightsOn) FairyLightsBar()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Text("Senin, 28 Desember", color = Color(0x88FFFFFF), fontSize = 12.sp); Text("Beranda", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x22FFFFFF)).border(0.6.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp)).clickable { onShuffle() }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shuffle, null, tint = Color.White, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                    Text("Acak", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            GlassCard {
                Text("4 hari lagi", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Tahun Baru 2027", color = Color(0x99FFFFFF), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).clickable { if (songs.isNotEmpty()) onPlayTrack(songs.first(), songs) }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("▶  Putar lagu teratas 2026", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(tier.glow, Color(0x18FFFFFF)))).border(0.8.dp, tier.color.copy(alpha = 0.45f), RoundedCornerShape(22.dp)).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = tier.color, modifier = Modifier.size(46.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${state.streakDays}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.width(6.dp))
                            Text("hari beruntun · ${tier.label}", color = tier.color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Dengarkan 2 menit hari ini agar api tidak padam", color = Color(0xAAFFFFFF), fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { (state.listenedTodaySec / 120f).coerceIn(0f, 1f) }, color = tier.color, trackColor = Color(0x33FFFFFF), modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape))
                        Spacer(Modifier.height(4.dp))
                        Text("Hari ini ${formatTime(state.listenedTodaySec * 1000L)} dari 2:00 menit", color = Color(0x99FFFFFF), fontSize = 10.sp)
                    }
                }
            }
        }
        item {
            Text("Selera kamu", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Akrab", "Campur", "Baru").forEach { t -> ChipBtn(t, tasteTab == t) { tasteTab = t } } }
        }
        items(songs, key = { "b_${it.id}" }) { t -> TrackRow(t, t.id == currentTrack.id) { onPlayTrack(t, songs) } }
        item {
            Spacer(Modifier.height(6.dp)); Text("Kenalan baru", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
            val feat = songs.getOrNull(2) ?: songs.first()
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF4A2C1D), Color(0xFF1D1614)))).clickable { onPlayTrack(feat, songs) }.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CroppedThumb(feat.thumbUrl, feat.title, Modifier.size(64.dp)); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Dari ${songs.first().title}", color = Color(0xCCFFD166), fontSize = 11.sp)
                        Text(feat.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(feat.artist, color = Color(0xAAFFFFFF), fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp)); Text("Rekomendasi YouTube", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Semua", "Senang", "Bersantai", "Perjalanan", "Mengisi energi").forEach { m -> ChipBtn(m, mood == m) { mood = m; if (m != "Semua") onQuickSearch("lagu $m populer") } }
            }
        }
    }
}

@Composable
fun PustakaScreen(state: PersistedState, allTracks: List<Track>, currentTrack: Track, onPlayTrack: (Track, List<Track>) -> Unit, onCreatePlaylist: (String) -> Unit) {
    var filter by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val liked = allTracks.filter { it.id in state.likedIds }.filter { filter.isBlank() || it.title.contains(filter, true) }
    LazyColumn(contentPadding = PaddingValues(bottom = 175.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pustaka", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { showCreate = true }, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0x22FFFFFF))) { Icon(Icons.Rounded.Add, "Buat playlist", tint = Color.White) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = filter, onValueChange = { filter = it }, placeholder = { Text("Judul, artis, atau playlist", color = Color(0x88FFFFFF)) }, singleLine = true, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xAAFFFFFF)) }, shape = RoundedCornerShape(22.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0x55FFFFFF), unfocusedBorderColor = Color(0x28FFFFFF), focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0x18FFFFFF), unfocusedContainerColor = Color(0x12FFFFFF)), modifier = Modifier.fillMaxWidth())
        }
        item {
            Text("Disematkan", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(Modifier.weight(1f).clickable { if (liked.isNotEmpty()) onPlayTrack(liked.first(), liked) }) {
                    Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFFF4D6D)); Spacer(Modifier.height(6.dp))
                    Text("Favorit kamu", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${state.likedIds.size} lagu", color = Color(0x99FFFFFF), fontSize = 11.sp)
                }
                GlassCard(Modifier.weight(1f).clickable { showCreate = true }) {
                    Icon(Icons.Rounded.Add, null, tint = Color(0xCCFFFFFF)); Spacer(Modifier.height(6.dp))
                    Text("Sematkan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Buat playlist", color = Color(0x99FFFFFF), fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.WifiOff, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Tanpa internet", color = Color.White, fontSize = 14.sp) }
                    Text("0", color = Color(0x88FFFFFF), fontSize = 12.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Cached, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Lagu di cache", color = Color.White, fontSize = 14.sp) }
                    Text("${state.historyIds.distinct().size}", color = Color(0x88FFFFFF), fontSize = 12.sp)
                }
            }
        }
        if (state.playlists.isNotEmpty()) {
            item { Text("Yang kamu simpan", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            items(state.playlists) { pl -> GlassCard { Text(pl.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text("Playlist · ${pl.trackIds.size} lagu", color = Color(0x99FFFFFF), fontSize = 12.sp) } }
        }
        if (liked.isNotEmpty()) {
            item { Text("Lagu disukai", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            items(liked, key = { "fav_${it.id}" }) { t -> TrackRow(t, t.id == currentTrack.id) { onPlayTrack(t, liked) } }
        }
    }
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false }, containerColor = Color(0xFF171A22), title = { Text("Mulai playlist", color = Color.White) },
            text = { OutlinedTextField(newName, { newName = it }, placeholder = { Text("Beri nama", color = Color(0x88FFFFFF)) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)) },
            confirmButton = { TextButton(onClick = { if (newName.isNotBlank()) { onCreatePlaylist(newName.trim()); newName = "" }; showCreate = false }) { Text("Oke", color = Color(0xFF4CC9F0)) } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal", color = Color(0xAAFFFFFF)) } }
        )
    }
}

@Composable
fun KamuScreen(state: PersistedState, allTracks: List<Track>, onOpenSettings: () -> Unit, onOpenHistory: () -> Unit, onOpenStats: () -> Unit, onOpenStory: () -> Unit, onToast: (String) -> Unit) {
    val tier = streakTierFor(state.streakDays)
    val recent = state.historyIds.distinct().mapNotNull { id -> allTracks.find { it.id == id } }.take(6)
    LazyColumn(contentPadding = PaddingValues(bottom = 175.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Kamu", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0x22FFFFFF))) { Icon(Icons.Rounded.Settings, "Pengaturan", tint = Color.White) }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF4CAF50)), contentAlignment = Alignment.Center) { Text(state.userName.firstOrNull()?.uppercase() ?: "C", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(12.dp))
                Column { Text(state.userName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text(state.userHandle, color = Color(0x99FFFFFF), fontSize = 12.sp) }
            }
        }
        item {
            GlassCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Hari ini", color = Color(0x99FFFFFF), fontSize = 12.sp)
                        Text("${state.listenedTodaySec / 60} mnt ${state.listenedTodaySec % 60} dtk", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("${state.streakDays} hari beruntun", color = tier.color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                        val p = (state.listenedTodaySec / 1800f).coerceIn(0f, 1f)
                        Canvas(Modifier.fillMaxSize()) {
                            drawArc(Color(0x28FFFFFF), -90f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(Color.White, -90f, 360f * p, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                if (recent.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp)); Text("Diputar hari ini", color = Color(0x99FFFFFF), fontSize = 11.sp); Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { recent.forEach { CroppedThumb(it.thumbUrl, it.title, Modifier.size(44.dp)) } }
                }
            }
        }
        item {
            Text("Aktivitas", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(Modifier.weight(1f).clickable { onOpenStats() }) { Text("Pekan ini", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text("${state.historyIds.size} putar", color = Color(0x99FFFFFF), fontSize = 12.sp) }
                GlassCard(Modifier.weight(1f).clickable { onToast("Tebak Lagu segera hadir!") }) { Text("Tebak Lagu", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text("Main kuis", color = Color(0x99FFFFFF), fontSize = 12.sp) }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFF4D2D), Color(0xFF8B2CF5)))).clickable { onOpenStory() }.padding(18.dp)) {
                Column {
                    Text("KILAS BALIK · 2026", color = Color(0xDDFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Lihat cerita musikmu", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp)); Text("▶  Putar ceritanya", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            GlassCard {
                Row(Modifier.fillMaxWidth().clickable { onOpenHistory() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.History, null, tint = Color.White); Spacer(Modifier.width(12.dp)); Text("Riwayat", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x88FFFFFF)) }
                Row(Modifier.fillMaxWidth().clickable { onOpenStats() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.BarChart, null, tint = Color.White); Spacer(Modifier.width(12.dp)); Text("Statistik", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x88FFFFFF)) }
                Row(Modifier.fillMaxWidth().clickable { onOpenStory() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White); Spacer(Modifier.width(12.dp)); Text("Kilas balik", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x88FFFFFF)) }
            }
        }
    }
}

@Composable
fun CariScreen(query: String, results: List<Track>, searching: Boolean, history: List<String>, currentTrack: Track, onQueryChange: (String) -> Unit, onSearch: (String) -> Unit, onClearHistory: () -> Unit, onPlayTrack: (Track, List<Track>) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 175.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Cari", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query, onValueChange = onQueryChange, placeholder = { Text("Lagu, artis, podcast, atau tautan", color = Color(0x88FFFFFF)) }, singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xCCFFFFFF)) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, null, tint = Color(0xAAFFFFFF)) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0x66FFFFFF), unfocusedBorderColor = Color(0x2EFFFFFF), focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0x1CFFFFFF), unfocusedContainerColor = Color(0x14FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (searching) { item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) } } }
        else if (results.isNotEmpty()) { items(results, key = { "sr_${it.id}" }) { t -> TrackRow(t, t.id == currentTrack.id) { onPlayTrack(t, results) } } }
        else {
            item {
                Text("Jelajahi", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExploreTile("Suasana & gaya", Color(0xFF1F7A6E), Icons.Rounded.Explore, Modifier.weight(1f)) { onSearch("musik santai indonesia") }
                    ExploreTile("Tangga lagu", Color(0xFFB52B27), Icons.Rounded.TrendingUp, Modifier.weight(1f)) { onSearch("top hits indonesia 2026") }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExploreTile("Rilis baru", Color(0xFF5D3FD3), Icons.Rounded.NewReleases, Modifier.weight(1f)) { onSearch("lagu baru viral 2026") }
                    ExploreTile("Pernah didengar", Color(0xFF1F57C3), Icons.Rounded.Restore, Modifier.weight(1f)) { onSearch("pop barat populer") }
                }
            }
            item { GlassCard { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.HelpOutline, null, tint = Color(0xFFFF7B54), modifier = Modifier.size(28.dp)); Spacer(Modifier.width(12.dp)); Column { Text("Tanya Cyn Music", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold); Text("Cari fitur, benahi masalah, atau atur musik.", color = Color(0x99FFFFFF), fontSize = 12.sp) } } } }
            if (history.isNotEmpty()) {
                item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Pencarian kamu", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold); Text("Hapus semua", color = Color(0xFFFF7B54), fontSize = 12.sp, modifier = Modifier.clickable { onClearHistory() }) } }
                items(history) { q -> Text(q, color = Color(0xCCFFFFFF), fontSize = 14.sp, modifier = Modifier.fillMaxWidth().clickable { onQueryChange(q); onSearch(q) }.padding(vertical = 6.dp)) }
            }
        }
    }
}

@Composable
private fun ExploreTile(label: String, color: Color, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(92.dp).clip(RoundedCornerShape(18.dp)).background(color).clickable { onClick() }.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Icon(icon, null, tint = Color(0xAAFFFFFF), modifier = Modifier.align(Alignment.End).size(24.dp))
    }
}

@Composable
fun SettingsScreen(state: PersistedState, onUpdate: (PersistedState) -> Unit, onBack: () -> Unit, onToast: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFF07080C)).pointerInput(Unit) { detectTapGestures {} }.statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
            Text("Pengaturan", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { GlassCard { Text("Akun Cyn Music", color = Color(0x99FFFFFF), fontSize = 11.sp); Text(state.userName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold); Text(state.userHandle, color = Color(0x99FFFFFF), fontSize = 12.sp) } }
            item {
                GlassCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column { Text("Hiasan tahun baru", color = Color.White, fontSize = 15.sp); Text("Lampu di bagian atas Beranda", color = Color(0x88FFFFFF), fontSize = 11.sp) }
                        Switch(checked = state.fairyLightsOn, onCheckedChange = { onUpdate(state.copy(fairyLightsOn = it)) })
                    }
                    Spacer(Modifier.height(10.dp)); Text("Gaya lirik", color = Color.White, fontSize = 14.sp); Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { ChipBtn("Baris", state.lyricStyle == "baris") { onUpdate(state.copy(lyricStyle = "baris")) }; ChipBtn("Chat", state.lyricStyle == "chat") { onUpdate(state.copy(lyricStyle = "chat")) } }
                }
            }
            item {
                GlassCard {
                    Text("Data & Uji Streak", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(4.dp))
                    Text("Saat ini: ${state.streakDays} hari (${streakTierFor(state.streakDays).label})", color = streakTierFor(state.streakDays).color, fontSize = 12.sp); Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipBtn("Set 10", state.streakDays == 10) { onUpdate(state.copy(streakDays = 10)); onToast("Streak diset 10 (Ungu)") }
                        ChipBtn("Set 50", state.streakDays == 50) { onUpdate(state.copy(streakDays = 50)); onToast("Streak diset 50 (Biru)") }
                        ChipBtn("Reset 0", state.streakDays == 0) { onUpdate(state.copy(streakDays = 0, listenedTodaySec = 0, streakIncrementedToday = false)); onToast("Streak direset") }
                    }
                }
            }
            item { GlassCard { Text("Performa", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold); Text("9/9 efek aktif · Haze GPU Backdrop Blur", color = Color(0x99FFFFFF), fontSize = 12.sp) } }
        }
    }
}

@Composable
fun SimpleListOverlay(title: String, tracks: List<Track>, currentTrack: Track, onBack: () -> Unit, onPlay: (Track) -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFF07080C)).pointerInput(Unit) { detectTapGestures {} }.statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
            Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (tracks.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Belum ada data", color = Color(0x88FFFFFF)) }
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(tracks) { t -> TrackRow(t, t.id == currentTrack.id) { onPlay(t) } }
        }
    }
}

@Composable
fun KilasBalikStoryOverlay(state: PersistedState, onClose: () -> Unit) {
    var slide by remember { mutableIntStateOf(0) }
    val bgs = listOf(Color(0xFF1D4ED8), Color(0xFFEA580C), Color(0xFFDB2777))
    val titles = listOf("Kilas balik 2026", "${state.streakDays} hari beruntun", "Cyn Music")
    val subs = listOf("Halo ${state.userName}, ini rangkuman musikmu.", "Tier aktif: ${streakTierFor(state.streakDays).label}", "Sampai jumpa di kuartal depan!")
    Box(Modifier.fillMaxSize().background(bgs[slide]).clickable { if (slide < 2) slide++ else onClose() }.statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(3) { i -> Box(Modifier.width(70.dp).height(4.dp).clip(CircleShape).background(if (i <= slide) Color.White else Color(0x55FFFFFF))) } }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
            }
            Column { Text(titles[slide], color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(10.dp)); Text(subs[slide], color = Color(0xEEFFFFFF), fontSize = 18.sp) }
            Text("Ketuk layar untuk lanjut", color = Color(0xCCFFFFFF), fontSize = 13.sp)
        }
    }
}
