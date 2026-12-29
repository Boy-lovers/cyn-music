package com.cyn.music.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.cyn.music.data.Stats
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.cyn.music.designsystem.*
import com.cyn.music.ui.*
import com.cyn.music.ui.components.*
import kotlinx.coroutines.launch
import java.io.File

/** 14 */
@Composable
fun RecapScreen(s: CynState, go: (Route) -> Unit, back: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val events = s.library.events
    val hours = Stats.byHour(events)
    val peak = hours.indices.maxByOrNull { hours[it] } ?: 0
    val pages = listOf(
        "${events.sumOf { it.seconds } / 60}" to "menit didengar",
        (Stats.topArtists(events).firstOrNull() ?: "—") to "artis yang paling sering menemanimu",
        (Stats.topSongs(events).firstOrNull()?.title ?: "—") to "lagu teratasmu",
        "%02d.00".format(peak) to "jam paling sering mendengar",
    )
    val tone = listOf(Color(0xFFD7263D), Color(0xFFE8488B), Color(0xFF2F48E0), Color(0xFF1B2A8A))
    val advance = { if (page < pages.lastIndex) page++ else go(Route.Poster) }
    if (events.isEmpty()) {
        Screen("Kilas balik", Accent.coral, onBack = back) {
            item { Note("Belum ada data. Putar beberapa lagu dulu.") }
        }
        return
    }
    LaunchedEffect(page) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(5000, easing = LinearEasing))
        advance()
    }
    Box(Modifier.fillMaxSize().background(tone[page]).pointerInput(page) { detectTapGestures { advance() } }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Accent.coral, w * .34f, Offset(w, h * (.22f + page * .03f)))
            drawRect(Accent.cobalt, Offset(0f, h * .06f), Size(w * .48f, h * .14f))
            drawArc(Accent.pink, 180f, 180f, true, Offset(-w * .2f, h * .72f), Size(w * .6f, w * .6f))
            drawCircle(Accent.cobalt, w * .42f, Offset(w * (.15f + page * .2f), h * .98f))
            drawArc(Accent.coral, 90f, 180f, true, Offset(w * .28f, h * .72f), Size(w * .36f, w * .36f))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    LinearProgressIndicator(
                        progress = { if (i < page) 1f else if (i == page) progress.value else 0f },
                        modifier = Modifier.weight(1f).height(3.dp), color = Color.White, trackColor = Color.White.copy(.25f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Kilas balik", color = Color.White)
                IconButton(back) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
            }
            Spacer(Modifier.weight(1f))
            AnimatedContent(pages[page], transitionSpec = { (fadeIn() + scaleIn(initialScale = .85f)) togetherWith fadeOut() }, label = "story") { (big, small) ->
                Column {
                    Text(big, color = Color.White, style = MaterialTheme.typography.headlineLarge.copy(fontSize = if (big.length > 8) 38.sp else 76.sp, lineHeight = if (big.length > 8) 46.sp else 82.sp), maxLines = 3)
                    Text(small, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                }
            }
            Spacer(Modifier.weight(1.4f))
        }
    }
}

private fun sharePoster(context: Context, bitmap: Bitmap) {
    val file = File(context.cacheDir, "kilas-balik.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Bagikan gambar"))
}

/** 15 */
@Composable
fun PosterScreen(s: CynState, vm: CynViewModel, back: () -> Unit) {
    val top = Stats.topSongs(s.library.events).take(5)
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    Screen("Poster kilas balik", Accent.coral, onBack = back) {
        item {
            Column(
                Modifier.fillMaxWidth().entrance(0)
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
                    .background(Color(0xFF1C1730)).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("CYN MUSIC\nKILAS BALIK", color = Color.White, style = MaterialTheme.typography.headlineLarge)
                Text("${s.library.events.sumOf { it.seconds } / 60} menit didengar", color = Color.White.copy(.7f))
                HorizontalDivider(color = Color.White.copy(.2f))
                top.forEachIndexed { i, song ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", Modifier.width(28.dp), color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Artwork(song.art, Modifier.size(40.dp), 8.dp)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(song.title, color = Color.White)
                            Text(song.artist, color = Color.White.copy(.6f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Canvas(Modifier.fillMaxWidth(.6f).height(32.dp)) {
                    var x = 0f
                    var i = 0
                    while (x < size.width) {
                        val w = (1 + (i * 7) % 4) * 1.5.dp.toPx()
                        drawRect(Color.White, Offset(x, 0f), Size(w, size.height))
                        x += w + 2.dp.toPx()
                        i++
                    }
                }
            }
        }
        item {
            PillButton("Bagikan gambar", Modifier.fillMaxWidth(), Icons.Rounded.IosShare) {
                scope.launch {
                    runCatching { sharePoster(context, layer.toImageBitmap().asAndroidBitmap()) }
                        .onFailure { vm.notify("Gambar gagal dibuat") }
                }
            }
        }
    }
}
