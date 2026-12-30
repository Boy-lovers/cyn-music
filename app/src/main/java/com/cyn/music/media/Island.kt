package com.cyn.music.media

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.cyn.music.data.Online
import com.cyn.music.data.Prefs
import com.cyn.music.model.LyricLine
import com.cyn.music.model.Song
import com.cyn.music.ui.components.Cover
import com.cyn.music.ui.components.CynSlider
import com.cyn.music.ui.components.TapIcon
import com.cyn.music.ui.components.bounce
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dipakai bersama aktivitas (tampil/sembunyi) dan overlay. */
object IslandState {
    var appVisible by mutableStateOf(false)
    var previewing by mutableStateOf(false)
    var expanded by mutableStateOf(false)
    var song by mutableStateOf<Song?>(null)
    var playing by mutableStateOf(false)
    var shuffle by mutableStateOf(false)
    var position by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var lines by mutableStateOf(emptyList<LyricLine>())
}

/** Pemilik siklus hidup minimal agar Compose bisa berjalan di jendela overlay. */
private class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    init {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}

class IslandController(private val context: Context, private val player: Player) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private val scope: CoroutineScope = MainScope()
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var params: WindowManager.LayoutParams? = null
    private var lyricsFor = ""
    private var lyricsJob: Job? = null

    /** Dipanggil ticker layanan di thread utama. */
    fun update() {
        val item = player.currentMediaItem
        val wanted = Prefs.island && item != null && Settings.canDrawOverlays(context) &&
            (!IslandState.appVisible || Prefs.islandInApp || IslandState.previewing)
        if (!wanted || item == null) {
            hide()
            return
        }
        IslandState.song = item.toSong()
        IslandState.playing = player.isPlaying
        IslandState.shuffle = player.shuffleModeEnabled
        IslandState.position = player.currentPosition
        IslandState.duration = if (player.duration == C.TIME_UNSET) 0L else player.duration
        loadLyrics(item.toSong())
        show()
        val current = params ?: return
        val y = (Prefs.islandY * context.resources.displayMetrics.density).toInt()
        if (current.y != y) {
            current.y = y
            runCatching { windows.updateViewLayout(view, current) }
        }
    }

    private fun loadLyrics(song: Song) {
        if (lyricsFor == song.id) return
        lyricsFor = song.id
        lyricsJob?.cancel()
        IslandState.lines = emptyList()
        lyricsJob = scope.launch {
            IslandState.lines = withContext(Dispatchers.IO) { runCatching { Online.lyrics(song.title, song.artist) }.getOrDefault(emptyList()) }
        }
    }

    private fun show() {
        if (view != null) return
        val life = OverlayOwner()
        val compose = ComposeView(context)
        compose.setViewTreeLifecycleOwner(life)
        compose.setViewTreeSavedStateRegistryOwner(life)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme()) { Island(player, ::openApp) }
        }
        compose.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) IslandState.expanded = false
            false
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        layout.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layout.y = (Prefs.islandY * context.resources.displayMetrics.density).toInt()
        if (Build.VERSION.SDK_INT >= 28) {
            layout.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val added = runCatching { windows.addView(compose, layout) }.isSuccess
        if (added) {
            view = compose
            owner = life
            params = layout
        } else {
            life.destroy()
        }
    }

    private fun openApp() {
        IslandState.expanded = false
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun hide() {
        val current = view ?: return
        runCatching { windows.removeView(current) }
        current.disposeComposition()
        owner?.destroy()
        view = null
        owner = null
        params = null
        IslandState.expanded = false
    }

    fun release() {
        hide()
        scope.cancel()
    }

    companion object {
        fun permissionIntent(context: Context) =
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
    }
}

private val rainbow = listOf(Color(0xFF38D6F5), Color(0xFF6E9BFF), Color(0xFFA77BF5), Color(0xFFF77FBE), Color(0xFFFF7A7A))

@Composable
private fun Wave(playing: Boolean, bars: Int, modifier: Modifier) {
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "gelombang")
        transition.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "fase").value
    } else {
        0f
    }
    Canvas(modifier) {
        val step = size.width / bars
        repeat(bars) { i ->
            val tall = size.height * (.18f + .8f * abs(sin(i * .7f + phase) * sin(i * .23f + .8f)))
            val x = step * i + step / 2
            drawLine(
                rainbow[i * rainbow.size / bars], Offset(x, (size.height - tall) / 2), Offset(x, (size.height + tall) / 2),
                step * .5f, StrokeCap.Round,
            )
        }
    }
}

/** Kaca gelap translusen. Android tidak memberi overlay akses ke piksel aplikasi di belakangnya. */
private fun Modifier.islandGlass(shape: Shape): Modifier {
    val looks = listOf(
        listOf(Color(0xF00B1020), Color(0xEB181B33)),
        listOf(Color(0xEB3A2E14), Color(0xEB2A2233)),
        listOf(Color(0xEB10302C), Color(0xEB182A38)),
        listOf(Color(0xE62E3852), Color(0xE63A3F5C)),
        listOf(Color(0xEB2C1430), Color(0xEB4A2028)),
    )
    return this
        .background(Brush.linearGradient(looks[Prefs.islandStyle.coerceIn(0, 4)]), shape)
        .background(Brush.linearGradient(listOf(Color(0x333ABEF0), Color(0x22906CF0), Color(0x30FF9A6C))), shape)
        .background(Brush.verticalGradient(0f to Color.White.copy(.16f), .35f to Color.Transparent, 1f to Color.White.copy(.05f)), shape)
        .border(
            1.3.dp,
            Brush.linearGradient(listOf(Color.White.copy(.75f), Color(0x3338D6F5), Color.White.copy(.08f), Color(0x66A77BF5), Color(0x99FFB199))),
            shape,
        )
}

private fun activeLine(): Int = IslandState.lines.indexOfLast { it.ms >= 0 && it.ms <= IslandState.position }

@Composable
private fun Island(player: Player, openApp: () -> Unit) {
    val song = IslandState.song ?: return
    val open = IslandState.expanded
    val grow by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = .72f, stiffness = 380f), label = "mekar")
    Box(Modifier.padding(6.dp), contentAlignment = Alignment.TopCenter) {
        if (open || grow > .04f) {
            Card(
                song, player, openApp,
                Modifier.graphicsLayer {
                    scaleX = .68f + .32f * grow
                    scaleY = .2f + .8f * grow
                    alpha = (grow * 2.2f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(.5f, 0f)
                },
            )
        } else {
            val line = IslandState.lines.getOrNull(activeLine())?.text ?: song.title
            Row(
                Modifier.width(Prefs.islandWidth.dp).height(42.dp).bounce().islandGlass(CircleShape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.fillMaxSize().clickableNoRipple { IslandState.expanded = true }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cover(song, Modifier.size(28.dp), 8.dp)
                    Text(
                        line, Modifier.weight(1f).padding(horizontal = 8.dp), color = Color.White, fontSize = 12.sp,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Wave(IslandState.playing, 7, Modifier.width(30.dp).height(20.dp))
                }
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
private fun Card(song: Song, player: Player, openApp: () -> Unit, modifier: Modifier) {
    var drag by remember(song.id) { mutableStateOf<Float?>(null) }
    var showLyrics by remember { mutableStateOf(true) }
    val duration = IslandState.duration
    val progress = drag ?: if (duration > 0) IslandState.position.toFloat() / duration else 0f
    Column(modifier.width(330.dp).islandGlass(RoundedCornerShape(34.dp)).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cover(song, Modifier.size(52.dp).clickableNoRipple(openApp), 13.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Color.White.copy(.6f), fontSize = 13.sp, maxLines = 1)
            }
            Wave(IslandState.playing, 18, Modifier.width(62.dp).height(34.dp))
            TapIcon({ IslandState.expanded = false }) { Icon(Icons.Rounded.KeyboardArrowUp, "Ciutkan", tint = Color.White) }
        }
        if (showLyrics) {
            val lines = IslandState.lines
            val active = activeLine()
            val start = (active - 1).coerceAtLeast(0)
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (lines.isEmpty()) Text("Lirik belum tersedia", color = Color.White.copy(.5f))
                lines.drop(start).take(3).forEachIndexed { i, line ->
                    val current = start + i == active
                    Text(
                        line.text, Modifier.padding(vertical = 3.dp), color = Color.White.copy(if (current) 1f else .42f),
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal, fontSize = 15.sp,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        CynSlider(progress, { drag = it }) {
            drag?.let { player.seekTo((it * duration).toLong()) }
            drag = null
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(time((progress * duration).toLong()), color = Color.White.copy(.55f), fontSize = 11.sp)
            Text("-" + time((duration * (1 - progress)).toLong()), color = Color.White.copy(.55f), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TapIcon({ player.shuffleModeEnabled = !player.shuffleModeEnabled }) {
                Icon(Icons.Rounded.Shuffle, "Acak", tint = Color.White.copy(if (IslandState.shuffle) 1f else .45f))
            }
            TapIcon({ player.seekToPrevious() }) { Icon(Icons.Rounded.FastRewind, "Sebelumnya", Modifier.size(32.dp), tint = Color.White) }
            TapIcon(
                { if (player.playWhenReady) player.pause() else player.play() },
                Modifier.background(Color.White.copy(.16f), CircleShape).border(1.dp, Color.White.copy(.35f), CircleShape),
            ) {
                Icon(if (IslandState.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", Modifier.size(30.dp), tint = Color.White)
            }
            TapIcon({ player.seekToNext() }) { Icon(Icons.Rounded.FastForward, "Berikutnya", Modifier.size(32.dp), tint = Color.White) }
            TapIcon({ showLyrics = !showLyrics }) {
                Icon(Icons.Rounded.Lyrics, "Lirik", tint = Color.White.copy(if (showLyrics) 1f else .45f))
            }
        }
    }
}

private fun time(ms: Long): String = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
