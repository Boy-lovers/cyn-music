package com.cynmusic.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun streakColor(days: Int): Color = when {
    days >= 50 -> CynColors.FlameBlue
    days >= 10 -> CynColors.FlamePurple
    else -> CynColors.FlameOrange
}

private fun streakLabel(days: Int): String = when {
    days >= 50 -> "Api Biru"
    days >= 10 -> "Api Ungu"
    else -> "Lilin"
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CynColors.Card)
            .border(0.8.dp, CynColors.Hairline, shape)
    ) {
        content()
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CroppedThumb(
            url = track.thumbUrl,
            contentDescription = track.title,
            cornerRadius = 8.dp,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) Color(0xFF38BDF8) else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = CynColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        if (trailing != null) {
            trailing()
        } else {
            Text(
                text = formatTime(track.durationSec * 1000L),
                color = CynColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CollageThumb(tracks: List<Track>, size: Dp, cornerRadius: Dp = 10.dp) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF20252C))
    ) {
        Row(modifier = Modifier.weight(1f)) {
            CroppedThumb(tracks.getOrNull(0)?.thumbUrl ?: "", null, modifier = Modifier.weight(1f).fillMaxHeight(), cornerRadius = 0.dp)
            CroppedThumb(tracks.getOrNull(1)?.thumbUrl ?: tracks.getOrNull(0)?.thumbUrl ?: "", null, modifier = Modifier.weight(1f).fillMaxHeight(), cornerRadius = 0.dp)
        }
        Row(modifier = Modifier.weight(1f)) {
            CroppedThumb(tracks.getOrNull(2)?.thumbUrl ?: tracks.getOrNull(0)?.thumbUrl ?: "", null, modifier = Modifier.weight(1f).fillMaxHeight(), cornerRadius = 0.dp)
            CroppedThumb(tracks.getOrNull(3)?.thumbUrl ?: tracks.getOrNull(1)?.thumbUrl ?: "", null, modifier = Modifier.weight(1f).fillMaxHeight(), cornerRadius = 0.dp)
        }
    }
}

@Composable
fun BerandaScreen(
    tracks: List<Track>,
    likedIds: Set<String>,
    streakDays: Int,
    todaySeconds: Int,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onShuffleAll: () -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenStreakInfo: () -> Unit,
    contentPadding: PaddingValues
) {
    var tasteTab by remember { mutableIntStateOf(1) } // 0=Akrab, 1=Campur, 2=Baru
    var showCountdown by remember { mutableStateOf(true) }
    var recFilter by remember { mutableStateOf("Semua") }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(Date())
    }
    val flameCol = streakColor(streakDays)
    val streakActive = todaySeconds >= 120 || streakDays > 0
    val filteredTracks = when (tasteTab) {
        0 -> tracks.take(5)
        2 -> tracks.reversed().take(5)
        else -> tracks.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CynColors.Bg),
        contentPadding = contentPadding
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A1710), CynColors.Bg)
                        )
                    )
            ) {
                Column {
                    FairyLightsBar(modifier = Modifier.statusBarsPadding())
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = todayLabel,
                            color = CynColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Beranda",
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp
                            )
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                                    .clickable(onClick = onShuffleAll)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CynIcons.ShuffleIcon(Color.White, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Acak", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (showCountdown) {
            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    cornerRadius = 22.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1D2228), Color(0xFF13161A))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = CynColors.TextSecondary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clickable { showCountdown = false }
                        )
                        Column {
                            Text("4 hari lagi", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text("Tahun Baru 2027", color = CynColors.TextSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                                    .clickable { tracks.firstOrNull()?.let(onPlayTrack) }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Putar lagu teratas 2026", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Daily Streak Card (exact Auvalys proportions)
        item {
            GlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenStreakInfo),
                cornerRadius = 22.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CynIcons.FlameIcon(
                            color = flameCol,
                            active = streakActive,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$streakDays",
                            color = Color.White,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "hari beruntun · ${streakLabel(streakDays)}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (todaySeconds >= 120) "Api hari ini sudah aman!" else "Dengarkan 2 menit hari ini agar api tidak padam",
                            color = CynColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((todaySeconds / 120f).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(flameCol)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Hari ini ${formatTime(todaySeconds.coerceAtMost(120) * 1000L)} dari 2:00 menit",
                            color = CynColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Selera kamu
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("Selera kamu", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Dari lagu yang kamu putar", color = CynColors.TextSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(CynColors.CardElevated)
                            .padding(3.dp)
                    ) {
                        listOf("Akrab", "Campur", "Baru").forEachIndexed { idx, label ->
                            val sel = idx == tasteTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (sel) Color(0xFF3E444D) else Color.Transparent)
                                    .clickable { tasteTab = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (sel) Color.White else CynColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onShuffleAll),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CollageThumb(tracks, size = 50.dp, cornerRadius = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (tasteTab) {
                                0 -> "Lagu paling sering diputar"
                                2 -> "Lagu yang belum kamu putar"
                                else -> "Akrab dan baru, bergantian"
                            },
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("${tracks.size} lagu", color = CynColors.TextSecondary, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { filteredTracks.firstOrNull()?.let(onPlayTrack) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                filteredTracks.forEach { t ->
                    TrackRow(
                track = t,
                        isCurrent = t.id == currentTrackId,
                        onClick = { onPlayTrack(t) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lihat semua ${tracks.size} lagu", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = CynColors.TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Kenalan baru carousel
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("Kenalan baru", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Ganti setiap hari", color = CynColors.TextSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(tracks.reversed()) { t ->
                        Column(
                            modifier = Modifier.width(138.dp).clickable { onPlayTrack(t) }
                        ) {
                            CroppedThumb(t.thumbUrl, t.title, modifier = Modifier.size(138.dp), cornerRadius = 14.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(t.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.artist, color = CynColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Rekomendasi YouTube pills
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Rekomendasi pilihan", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Semua", "Senang", "Bersantai", "Perjalanan", "Mengisi energi")) { mood ->
                        val sel = mood == recFilter
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (sel) Color.White else CynColors.CardElevated)
                                .clickable { recFilter = mood }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(mood, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                tracks.forEach { t ->
                    TrackRow(track = t, isCurrent = t.id == currentTrackId, onClick = { onPlayTrack(t) })
                }
            }
        }
    }
}

@Composable
fun PustakaScreen(
    tracks: List<Track>,
    likedIds: Set<String>,
    playlists: List<UserPlaylist>,
    cachedCount: Int,
    onPlayTrack: (Track) -> Unit,
    onPlayLiked: () -> Unit,
    onShuffleAll: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylist: (String, List<Track>) -> Unit,
    contentPadding: PaddingValues
) {
    var filter by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val likedTracks = tracks.filter { it.id in likedIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CynColors.Bg),
        contentPadding = contentPadding
    ) {
        item {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pustaka", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CynColors.CardElevated)
                            .border(0.8.dp, CynColors.Hairline, CircleShape)
                            .clickable { showCreate = !showCreate },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, "Tambah playlist", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Pill search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CynColors.CardElevated)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CynIcons.SearchNavIcon(CynColors.TextSecondary, Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (filter.isEmpty()) Text("Judul, artis, atau playlist", color = CynColors.TextMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color.White),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (showCreate) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CynColors.Card)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (newName.isEmpty()) Text("Nama playlist baru", color = CynColors.TextMuted, fontSize = 13.sp)
                            BasicTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                cursorBrush = SolidColor(Color.White),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .clickable {
                                    if (newName.isNotBlank()) {
                                        onCreatePlaylist(newName.trim())
                                        newName = ""
                                        showCreate = false
                                    }
                                }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Buat", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        // Disematkan 2-column grid (Favorit kamu + dashed Sematkan)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Disematkan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f).clickable { onOpenPlaylist("Favorit kamu", likedTracks) }) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                            CroppedThumb(
                                url = (likedTracks.firstOrNull() ?: tracks.firstOrNull())?.thumbUrl ?: "",
                                contentDescription = "Favorit kamu",
                                cornerRadius = 18.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Favorit kamu", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Playlist · ${likedTracks.size} lagu", color = CynColors.TextSecondary, fontSize = 12.sp)
                    }

                    Column(modifier = Modifier.weight(1f).clickable { showCreate = true }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.02f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.25f),
                                    cornerRadius = CornerRadius(18.dp.toPx()),
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                    )
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Add, null, tint = CynColors.TextSecondary, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.height(4.dp))
                                Text("Sematkan", color = CynColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Tambah sematan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Tekan lama playlist", color = CynColors.TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // Lagu kamu card + Putar / Acak buttons
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist("Lagu kamu", tracks) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CollageThumb(tracks, size = 56.dp, cornerRadius = 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Lagu kamu", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("${tracks.size} lagu", color = CynColors.TextSecondary, fontSize = 13.sp)
                            }
                            Icon(Icons.Rounded.KeyboardArrowRight, null, tint = CynColors.TextSecondary)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(21.dp))
                                    .background(Color.White)
                                    .clickable(onClick = onPlayLiked),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Putar", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(21.dp))
                                    .background(CynColors.PillDark)
                                    .clickable(onClick = onShuffleAll),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CynIcons.ShuffleIcon(Color.White, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Acak", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassCard(cornerRadius = 18.dp) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist("Tanpa internet", emptyList()) }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CynIcons.DownloadIcon(Color.White, Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tanpa internet", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Unduhan dan file di ponsel", color = CynColors.TextSecondary, fontSize = 12.sp)
                            }
                            Text("0", color = CynColors.TextSecondary, fontSize = 13.sp)
                            Icon(Icons.Rounded.KeyboardArrowRight, null, tint = CynColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(0.7.dp).background(CynColors.Hairline))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist("Lagu di cache", tracks.take(cachedCount)) }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CynIcons.HistoryIcon(Color.White, Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Lagu di cache", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("$cachedCount", color = CynColors.TextSecondary, fontSize = 13.sp)
                            Icon(Icons.Rounded.KeyboardArrowRight, null, tint = CynColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("Yang kamu simpan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
            }
        }

        items(playlists.filter { filter.isBlank() || it.name.contains(filter, ignoreCase = true) }) { pl ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onOpenPlaylist(pl.name, tracks.filter { it.id in pl.trackIds })
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollageThumb(tracks.filter { it.id in pl.trackIds }.ifEmpty { tracks }, size = 48.dp, cornerRadius = 10.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(pl.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Playlist · ${pl.trackIds.size} lagu", color = CynColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CariScreen(
   query: String,
    onQueryChange: (String) -> Unit,
    results: List<Track>,
    searching: Boolean,
    recentSearches: List<String>,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onQuickCategory: (String) -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CynColors.Bg),
        contentPadding = contentPadding
    ) {
        item {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(10.dp))
                Text("Cari", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(CynColors.CardElevated)
                        .border(0.8.dp, CynColors.Hairline, RoundedCornerShape(23.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CynIcons.SearchNavIcon(CynColors.TextSecondary, Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Lagu, artis, podcast, atau tautan", color = CynColors.TextMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(Color.White),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hapus",
                            tint = CynColors.TextSecondary,
                            modifier = Modifier.size(18.dp).clickable { onQueryChange("") }
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        if (query.isBlank()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Jelajahi", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    val tiles = listOf(
                        listOf("Suasana dan gaya musik" to Color(0xFF0E747D), "Tangga lagu" to Color(0xFFA62626)),
                        listOf("Rilis baru" to Color(0xFF1961A8), "Yang sudah kamu dengar" to Color(0xFF1E754C))
                    )
                    tiles.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { (label, col) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(col, col.copy(alpha = 0.72f))))
                                        .clickable { onQuickCategory(label) }
                                        .padding(14.dp)
                                ) {
                                    Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    // Tanya Cyn card
                    GlassCard(cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQuickCategory("lagu pop viral indonesia") }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF3E2220)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("?", color = Color(0xFFFF7A66), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tanya Cyn", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Cari lagu, artis, atau atur musik dengan cepat.", color = CynColors.TextSecondary, fontSize = 12.sp)
                            }
                            Icon(Icons.Rounded.KeyboardArrowRight, null, tint = CynColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    if (recentSearches.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pencarian kamu", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Hapus semua",
                                color = CynColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable(onClick = onClearRecent)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        recentSearches.forEach { q ->
                            Column {
                                Text(
                                    text = q,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSubmitSearch(q) }
                                        .padding(vertical = 12.dp)
                                )
                                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(CynColors.Hairline))
                            }
                        }
                    }
                }
            }
        } else {
            if (searching) {
                item {
                    Text(
                        "Mencari di YouTube...",
                        color = CynColors.TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
            items(results) { t ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRow(track = t, isCurrent = false, onClick = { onPlayTrack(t) })
                }
            }
        }
    }
}

@Composable
fun KamuScreen(
    tracks: List<Track>,
    likedIds: Set<String>,
    historyTracks: List<Track>,
    streakDays: Int,
    todaySeconds: Int,
    eqPreset: String,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenKilasBalik: () -> Unit,
    onOpenEq: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    contentPadding: PaddingValues
) {
    val totalMins = (todaySeconds / 60).coerceAtLeast(1) + historyTracks.size * 3
    val h = totalMins / 60
    val m = totalMins % 60
    val heroText = if (h > 0) "$h j $m mnt" else "$m mnt"

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(CynColors.Bg),
        contentPadding = contentPadding
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A2218), CynColors.Bg)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kamu", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onOpenHistory),
                            contentAlignment = Alignment.Center
                        ) { CynIcons.HistoryIcon(Color.White, Modifier.size(19.dp)) }
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onOpenSettings),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Settings, "Pengaturan", tint = Color.White, modifier = Modifier.size(19.dp)) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(heroText, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (todaySeconds >= 120) "Target 2 mnt tercapai" else "Dengarkan 2 mnt hari ini",
                    color = CynColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CynIcons.FlameIcon(streakColor(streakDays), streakDays > 0 || todaySeconds >= 120, Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("$streakDays hari beruntun", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(16.dp))
                Text("Diputar hari ini", color = CynColors.TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((historyTracks.ifEmpty { tracks }).take(8)) { t ->
                        CroppedThumb(
                            url = t.thumbUrl,
                            contentDescription = t.title,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(54.dp).clickable { onPlayTrack(t) }
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        // Aktivitas 2x2 Bento Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("Aktivitas", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Pekan ini", color = CynColors.TextSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    // Pekan ini chart card
                    GlassCard(modifier = Modifier.weight(1f).clickable(onClick = onOpenStats), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(14.dp).height(118.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text("Pekan ini", color = CynColors.TextSecondary, fontSize = 12.sp)
                            Text(heroText, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val bars = listOf(0.3f, 0.5f, 0.4f, 0.95f, 0.6f, 0.45f, 0.35f)
                                val labels = listOf("S", "S", "R", "K", "J", "S", "M")
                                bars.forEachIndexed { idx, f ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .width(6.dp)
                                                .height((34 * f).dp)
                                                .clip(CircleShape)
                                                .background(if (idx == 3) Color.White else Color.White.copy(alpha = 0.25f))
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(labels[idx], color = CynColors.TextMuted, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Tebak Lagu card
                    GlassCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(14.dp).height(118.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text("Tebak Lagu", color = CynColors.TextSecondary, fontSize = 12.sp)
                            Column {
                                Text("Sesi 1/3", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text("${tracks.size} lagu siap", color = CynColors.TextMuted, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .clickable { tracks.randomOrNull()?.let(onPlayTrack) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("▶ Main", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    // Dengar Bersama (honest local-only info)
                    GlassCard(modifier = Modifier.weight(1f), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(14.dp).height(108.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text("Dengar Bersama", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Butuh server live (belum aktif di APK lokal).", color = CynColors.TextSecondary, fontSize = 11.sp, lineHeight = 14.sp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CynColors.PillDark)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("Lokal", color = CynColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    // Equalizer card
                    GlassCard(modifier = Modifier.weight(1f).clickable(onClick = onOpenEq), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(14.dp).height(108.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CynIcons.EqualizerIcon(Color.White, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Equalizer", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Gaya $eqPreset", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Ketuk untuk ubah", color = CynColors.TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        // Sorotan -> Kilas Balik Red Card
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("Sorotan", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Okt–Des 2026", color = CynColors.TextSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(CynColors.RedCard)
                        .clickable(onClick = onOpenKilasBalik)
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("KILAS BALIK · CYN MUSIC", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("🔥 $streakDays", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("$totalMins", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.ExtraBold)
                        Text("MENIT DIDENGAR", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.Black)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("▶ Putar ceritanya", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatistikScreen(
    totalMinutes: Int,
    tracks: List<Track>,
    streakDays: Int,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(1) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CynColors.Bg)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(CynColors.CardElevated).clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                    Text("🔥 $streakDays", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text("Statistik", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CynColors.CardElevated)
                        .padding(3.dp)
                ) {
                    listOf("Hari", "Pekan", "Bulan", "Tahun").forEachIndexed { idx, l ->
                        val sel = idx == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(17.dp))
                                .background(if (sel) Color(0xFF3E444D) else Color.Transparent)
                                .clickable { tab = idx },
                            contentAlignment = Alignment.Center
                        ) { Text(l, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp), cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("$totalMinutes", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                        Text("menit didengar", color = CynColors.TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            listOf(0.25f, 0.45f, 0.35f, 1f, 0.6f, 0.3f, 0.4f).forEachIndexed { idx, f ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height((95 * f).dp)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(if (idx == 3) Color.White else Color.White.copy(alpha = 0.22f))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(listOf("S", "S", "R", "K", "J", "S", "M")[idx], color = CynColors.TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("Paling sering diputar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(8.dp))
            }
            items(tracks) { t ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRow(track = t, isCurrent = false, onClick = {})
                }
            }
        }
    }
}

@Composable
fun KilasBalikOverlay(
    tracks: List<Track>,
    totalMinutes: Int,
    streakDays: Int,
    onClose: () -> Unit
) {
    var slide by remember { mutableIntStateOf(0) }
    val bg = when (slide) {
        0 -> CynColors.RedCard
        1 -> CynColors.PinkStory
        else -> CynColors.BlueStory
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .pointerInput(Unit) {
                detectTapGestures { slide = (slide + 1) % 3 }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Kilas balik Okt–Des 2026", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f)).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
            AnimatedContent(targetState = slide, label = "story") { s ->
                when (s) {
                    0 -> Column {
                        Text("TOTAL WAKTU", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("$totalMinutes", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold)
                        Text("menit menemani hari-harimu", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                    1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        val top = tracks.firstOrNull()
                        if (top != null) {
                            CroppedThumb(top.thumbUrl, top.title, modifier = Modifier.size(210.dp), cornerRadius = 22.dp)
                            Spacer(Modifier.height(18.dp))
                            Text(top.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            Text(top.artist, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
                        }
                    }
                    else -> Column {
                        Text("Sampai jumpa\nkuartal depan", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 42.sp)
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White)
                                .padding(18.dp)
                        ) {
                            Column {
                                Text("CYN MUSIC", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("$totalMinutes MENIT DIDENGAR", color = CynColors.RedCard, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Streak: $streakDays hari · ${tracks.size} lagu", color = Color(0xFF4B5563), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            Text(
                text = "Ketuk layar untuk lanjut (${slide + 1}/3)",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
fun SettingsScreen(
    streakDays: Int,
    todaySeconds: Int,
    eqPreset: String,
    lyricStyle: LyricStyle,
    lyricAlign: LyricAlign,
    playerLayout: PlayerLayout,
    playerBackdrop: PlayerBackdrop,
    onBack: () -> Unit,
    onSetStreakTest: (Int) -> Unit,
    onChangeEqPreset: (String) -> Unit,
    onChangeLyricStyle: (LyricStyle) -> Unit,
    onChangeLyricAlign: (LyricAlign) -> Unit,
    onChangePlayerLayout: (PlayerLayout) -> Unit,
    onChangePlayerBackdrop: (PlayerBackdrop) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CynColors.Bg)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(CynColors.CardElevated).clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Text("Pengaturan", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Akun Cyn Music", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Mode lokal · tanpa login cloud", color = CynColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Tampilan pemutar", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlayerLayout.entries.forEach { l ->
                                val sel = l == playerLayout
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color.White else CynColors.PillDark)
                                        .clickable { onChangePlayerLayout(l) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(l.label, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlayerBackdrop.entries.forEach { b ->
                                val sel = b == playerBackdrop
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color.White else CynColors.PillDark)
                                        .clickable { onChangePlayerBackdrop(b) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(b.label, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Lirik", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricStyle.entries.forEach { s ->
                                val sel = s == lyricStyle
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color.White else CynColors.PillDark)
                                        .clickable { onChangeLyricStyle(s) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(s.label, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricAlign.entries.forEach { a ->
                                val sel = a == lyricAlign
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color.White else CynColors.PillDark)
                                        .clickable { onChangeLyricAlign(a) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(a.label, color = if (sel) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Data & Uji Streak", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Streak saat ini: $streakDays hari (${streakLabel(streakDays)}) · Hari ini: ${formatTime(todaySeconds * 1000L)}",
                            color = CynColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Reset 0", 10 to "Set 10", 50 to "Set 50").forEach { (d, label) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CynColors.PillDark)
                                        .clickable { onSetStreakTest(d) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Equalizer ($eqPreset)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Asli", "Bass tebal", "Jernih").forEach { p ->
                                val sel = p == eqPreset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) Color.White else CynColors.PillDark)
                                        .clickable { onChangeEqPreset(p) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(p, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SimpleListOverlay(
    title: String,
    tracks: List<Track>,
    currentTrackId: String?,
    onPlayTrack: (Track) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CynColors.Bg)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(CynColors.CardElevated).clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                Spacer(Modifier.width(12.dp))
                Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (tracks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada lagu di sini", color = CynColors.TextSecondary, fontSize = 14.sp)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    items(tracks) { t ->
                        TrackRow(track = t, isCurrent = t.id == currentTrackId, onClick = { onPlayTrack(t) })
                    }
                }
            }
        }
    }
}
