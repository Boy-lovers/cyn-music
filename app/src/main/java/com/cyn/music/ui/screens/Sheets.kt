@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.cyn.music.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import com.cyn.music.data.Prefs
import com.cyn.music.model.Song
import com.cyn.music.ui.components.CynSlider
import com.cyn.music.ui.components.FlatButton
import com.cyn.music.ui.components.LineButton
import com.cyn.music.ui.components.SolidButton
import com.cyn.music.ui.components.SwitchRow
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
private fun Knob(title: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, ink: Color, onChange: (Float) -> Unit) {
    Column {
        Row {
            Text(title, Modifier.weight(1f), color = ink)
            Text(shown, color = ink.copy(.6f))
        }
        val span = range.endInclusive - range.start
        CynSlider((value - range.start) / span, { onChange(range.start + it * span) }, ink) {}
    }
}

@Composable
fun SoundSheet(close: () -> Unit) {
    val labels = listOf("60 Hz", "230 Hz", "910 Hz", "3,6 kHz", "14 kHz")
    val gains = Prefs.eq.split(",").map { it.toFloatOrNull() ?: 0f }
    val presets = listOf("Datar" to "0,0,0,0,0", "Bass" to "7,4,0,0,1", "Jernih" to "-1,0,1,4,5", "Vokal" to "-2,1,4,3,0")
    ModalBottomSheet(close, containerColor = Color(0xFF15171D)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Suara", color = Color.White, style = MaterialTheme.typography.titleMedium)
            Knob("Kecepatan", Prefs.speed, .5f..2f, "%.2fx".format(Prefs.speed), Color.White) { Prefs.speed = (it * 20).roundToInt() / 20f }
            Knob("Nada", Prefs.semitone.toFloat(), -6f..6f, "%+d".format(Prefs.semitone), Color.White) { Prefs.semitone = it.roundToInt() }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { preset ->
                    LineButton({ Prefs.eq = preset.second }, Modifier.weight(1f)) { Text(preset.first, maxLines = 1) }
                }
            }
            labels.forEachIndexed { i, label ->
                val gain = gains.getOrNull(i) ?: 0f
                Knob(label, gain, -12f..12f, "%+d dB".format(gain.roundToInt()), Color.White) { value ->
                    Prefs.eq = labels.indices.joinToString(",") { j ->
                        (if (j == i) value.roundToInt() else (gains.getOrNull(j) ?: 0f).roundToInt()).toString()
                    }
                }
            }
            FlatButton({
                Prefs.speed = 1f
                Prefs.semitone = 0
                Prefs.eq = "0,0,0,0,0"
            }) { Text("Atur ulang") }
        }
    }
}

/** Dial lingkaran: putar untuk memilih 5 sampai 60 menit. */
@Composable
fun TimerControls(ink: Color) {
    var minutes by remember { mutableIntStateOf(30) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Canvas2(minutes, ink) { minutes = it }
            Text("$minutes menit", color = ink, style = MaterialTheme.typography.headlineMedium)
        }
        SolidButton({
            Prefs.sleepUntil = System.currentTimeMillis() + minutes * 60_000L
            Prefs.stopAfterSong = false
        }) { Text("Mulai timer") }
        SwitchRow("Berhenti setelah lagu ini", Prefs.stopAfterSong, ink) {
            Prefs.stopAfterSong = it
            Prefs.sleepUntil = 0L
        }
        if (Prefs.sleepUntil > System.currentTimeMillis()) {
            val left = (Prefs.sleepUntil - System.currentTimeMillis()) / 60_000 + 1
            FlatButton({ Prefs.sleepUntil = 0L }) { Text("Aktif, sekitar $left menit lagi. Batalkan") }
        }
    }
}

@Composable
private fun Canvas2(minutes: Int, ink: Color, onChange: (Int) -> Unit) {
    val change by rememberUpdatedState(onChange)
    fun pick(p: Offset, width: Int, height: Int): Int {
        val angle = Math.toDegrees(atan2(p.y - height / 2f, p.x - width / 2f).toDouble())
        return (((angle + 450) % 360) / 6).roundToInt().coerceIn(5, 60)
    }
    androidx.compose.foundation.Canvas(
        Modifier.size(200.dp)
            .pointerInput(Unit) { detectTapGestures { change(pick(it, size.width, size.height)) } }
            .pointerInput(Unit) {
                detectDragGestures { event, _ ->
                    event.consume()
                    change(pick(event.position, size.width, size.height))
                }
            },
    ) {
        val inset = 14.dp.toPx()
        val area = Size(size.width - inset * 2, size.height - inset * 2)
        val stroke = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
        drawArc(ink.copy(.12f), 0f, 360f, false, Offset(inset, inset), area, style = stroke)
        drawArc(Color(0xFF5CC8F5), -90f, minutes * 6f, false, Offset(inset, inset), area, style = stroke)
        val rad = Math.toRadians(minutes * 6.0 - 90)
        drawCircle(
            Color.White, 11.dp.toPx(),
            Offset(center.x + cos(rad).toFloat() * area.width / 2, center.y + sin(rad).toFloat() * area.height / 2),
        )
    }
}

private fun songCard(song: Song, cover: Bitmap?): Bitmap {
    val bitmap = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF10142A.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    paint.color = 0xFF2A4C8F.toInt()
    canvas.drawCircle(100f, 120f, 380f, paint)
    paint.color = 0xFF7A3F7E.toInt()
    canvas.drawCircle(1040f, 1320f, 420f, paint)
    paint.color = 0x33FFFFFF
    canvas.drawRoundRect(RectF(70f, 90f, 1010f, 1350f), 70f, 70f, paint)
    paint.color = 0xFFFFFFFF.toInt()
    if (cover != null) {
        // Potong persegi di tengah agar bar hitam thumbnail hilang.
        val side = (minOf(cover.width, cover.height) / if ("i.ytimg.com" in song.art) 1.36f else 1f).toInt()
        val left = (cover.width - side) / 2
        val top = (cover.height - side) / 2
        canvas.drawBitmap(cover, android.graphics.Rect(left, top, left + side, top + side), RectF(140f, 160f, 940f, 960f), paint)
    }
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textSize = 62f
    fun cut(text: String, max: Int) = if (text.length > max) text.take(max - 1) + "…" else text
    canvas.drawText(cut(song.title, 25), 140f, 1080f, paint)
    paint.typeface = Typeface.DEFAULT
    paint.textSize = 46f
    paint.color = 0xCCFFFFFF.toInt()
    canvas.drawText(cut(song.artist, 34), 140f, 1160f, paint)
    paint.textSize = 36f
    canvas.drawText("Didengarkan di Cyn Music", 140f, 1270f, paint)
    return bitmap
}

private fun shareCard(context: Context, bitmap: Bitmap, song: Song) {
    val file = File(context.cacheDir, "kartu-lagu.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (!song.isLocal) send.putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${song.id}")
    context.startActivity(Intent.createChooser(send, "Bagikan kartu lagu"))
}

@Composable
fun ShareSheet(song: Song, close: () -> Unit) {
    val context = LocalContext.current
    val card by produceState<Bitmap?>(null, song.id) {
        val request = ImageRequest.Builder(context).data(song.art).allowHardware(false).size(900).build()
        val cover = (context.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
        value = songCard(song, cover)
    }
    ModalBottomSheet(close, containerColor = Color(0xFF15171D)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val ready = card
            if (ready == null) {
                CircularProgressIndicator()
            } else {
                Image(ready.asImageBitmap(), "Kartu lagu", Modifier.width(220.dp).aspectRatio(1080f / 1440f))
                SolidButton({ shareCard(context, ready, song) }) { Text("Bagikan") }
            }
        }
    }
}
