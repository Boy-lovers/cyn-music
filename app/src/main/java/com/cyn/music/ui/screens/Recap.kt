package com.cyn.music.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.cyn.music.data.Library
import com.cyn.music.data.Stats
import java.io.File
import com.cyn.music.ui.components.SolidButton
import com.cyn.music.ui.components.TapIcon

private fun poster(minutes: Int, titles: List<String>): Bitmap {
    val bitmap = Bitmap.createBitmap(1080, 1600, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF17123A.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0xFFFF3B5C.toInt()
    canvas.drawCircle(1000f, 180f, 260f, paint)
    paint.color = 0xFF2F48E0.toInt()
    canvas.drawRect(0f, 1380f, 620f, 1600f, paint)
    paint.color = 0xFFFFFFFF.toInt()
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textSize = 90f
    canvas.drawText("CYN MUSIC", 80f, 180f, paint)
    canvas.drawText("KILAS BALIK", 80f, 290f, paint)
    paint.textSize = 220f
    canvas.drawText("$minutes", 80f, 580f, paint)
    paint.textSize = 48f
    canvas.drawText("menit didengar", 80f, 660f, paint)
    titles.forEachIndexed { i, title ->
        val text = "${i + 1}.  $title"
        canvas.drawText(if (text.length > 36) text.take(35) + "…" else text, 80f, 820f + i * 100f, paint)
    }
    return bitmap
}

private fun sharePoster(context: Context, bitmap: Bitmap) {
    val file = File(context.cacheDir, "kilas-balik.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Bagikan poster"))
}

private fun savePoster(context: Context, bitmap: Bitmap): Boolean = runCatching {
    if (Build.VERSION.SDK_INT < 29) return@runCatching false
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "kilas-balik-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CynMusic")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
    context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    true
}.getOrDefault(false)

@Composable
fun RecapScreen(back: () -> Unit) {
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    val events = remember { Library.events }
    val minutes = events.sumOf { it.seconds } / 60
    val songs = Stats.topSongs(events).take(5)
    val hours = Stats.byHour(events)
    val peak = hours.indices.maxByOrNull { hours[it] } ?: 0
    val cards = listOf(
        "$minutes" to "menit kamu dengarkan",
        (Stats.topArtists(events).firstOrNull() ?: "-") to "artis andalanmu",
        (songs.firstOrNull()?.title ?: "-") to "lagu andalanmu",
        "%02d.00".format(peak) to "jam favoritmu",
    )
    val tones = listOf(Color(0xFFD7263D), Color(0xFFE8488B), Color(0xFF2F48E0), Color(0xFF0E5C3A), Color(0xFF17123A))
    Box(
        Modifier.fillMaxSize().background(tones[page])
            .pointerInput(Unit) { detectTapGestures { if (events.isNotEmpty() && page < cards.size) page += 1 } }
            .statusBarsPadding().padding(24.dp),
    ) {
        TapIcon(back, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
        if (events.isEmpty()) {
            Text("Belum ada data. Putar beberapa lagu dulu.", Modifier.align(Alignment.Center), color = Color.White)
        } else {
            AnimatedContent(page, Modifier.align(Alignment.Center), label = "cerita") { index ->
                if (index < cards.size) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(cards[index].first, color = Color.White, fontSize = 52.sp, lineHeight = 58.sp, maxLines = 4)
                        Text(cards[index].second, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text("Ketuk untuk lanjut", Modifier.padding(top = 24.dp), color = Color.White.copy(.6f))
                    }
                } else {
                    val bitmap = remember { poster(minutes, songs.map { it.title }) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(bitmap.asImageBitmap(), "Poster", Modifier.fillMaxWidth().aspectRatio(1080f / 1600f))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SolidButton({ sharePoster(context, bitmap) }) { Text("Bagikan") }
                            if (Build.VERSION.SDK_INT >= 29) {
                                SolidButton({
                                    val ok = savePoster(context, bitmap)
                                    Toast.makeText(context, if (ok) "Tersimpan di Galeri" else "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                                }) { Text("Simpan") }
                            }
                        }
                    }
                }
            }
        }
    }
}
