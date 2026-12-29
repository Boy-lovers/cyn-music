package com.cyn.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cyn.music.designsystem.*
import com.cyn.music.model.Song

val LocalBottomInset = staticCompositionLocalOf { 0.dp }

@Composable
fun muted() = LocalCyn.current.muted

fun time(sec: Int) = "%02d:%02d".format(sec / 60, sec % 60)

/** Kerangka tiap layar: latar, pendar ambient, judul, dan daftar yang bisa digulir. */
@Composable
fun Screen(
    title: String,
    glow: Color = Accent.amber,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val c = LocalCyn.current
    Box(
        Modifier.fillMaxSize().background(c.bg)
            .background(Brush.radialGradient(listOf(glow.copy(if (c.isDark) .16f else .12f), Color.Transparent), Offset(0f, 0f), 1400f)),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    RoundButton(Icons.Rounded.ChevronLeft, "Kembali", onClick = onBack)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = c.text, style = if (onBack == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge)
                    if (subtitle != null) Text(subtitle, color = c.muted, style = MaterialTheme.typography.bodySmall)
                }
                actions()
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp + LocalBottomInset.current),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

@Composable
fun RoundButton(icon: ImageVector, label: String, size: Dp = 44.dp, tint: Color = LocalCyn.current.text, onClick: () -> Unit) {
    Box(Modifier.size(size).pressable(onClick = onClick).liquidGlass(CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(size * .48f))
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().liquidGlass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun Heading(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = LocalCyn.current.text, style = MaterialTheme.typography.titleMedium)
        if (action != null) Text(action, Modifier.pressable(onClick = onAction).padding(8.dp), color = LocalCyn.current.accent, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Note(text: String) {
    Text(text, color = muted(), style = MaterialTheme.typography.labelSmall)
}

@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, selected: Boolean = false, onClick: () -> Unit) {
    val c = LocalCyn.current
    val fill by animateColorAsState(if (selected) c.accent.copy(.28f) else c.glass, label = "pill")
    Row(
        modifier.pressable(onClick = onClick).liquidGlass(CircleShape, tint = fill).padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = c.text)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = c.text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun Chips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { PillButton(it, selected = it == selected) { onSelect(it) } }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = LocalCyn.current
    Row(Modifier.fillMaxWidth().liquidGlass(CircleShape).padding(4.dp)) {
        options.forEachIndexed { i, label ->
            val fill by animateColorAsState(if (i == selected) c.text.copy(.16f) else Color.Transparent, label = "seg")
            Box(
                Modifier.weight(1f).pressable { onSelect(i) }.clip(CircleShape).background(fill).padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (i == selected) c.text else c.muted, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
        }
    }
}

@Composable
fun Item(title: String, subtitle: String? = null, icon: ImageVector? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    val c = LocalCyn.current
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).heightIn(min = 48.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.muted)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = c.muted, style = MaterialTheme.typography.bodySmall)
        }
        trailing()
    }
}

@Composable
fun SwitchItem(title: String, checked: Boolean, icon: ImageVector? = null, subtitle: String? = null, onToggle: () -> Unit) {
    Item(title, subtitle, icon) {
        Switch(checked, { onToggle() }, colors = SwitchDefaults.colors(checkedTrackColor = LocalCyn.current.accent))
    }
}

@Composable
fun SliderItem(title: String, value: Float, range: ClosedFloatingPointRange<Float>, label: String, onChange: (Float) -> Unit) {
    val c = LocalCyn.current
    Column {
        Row {
            Text(title, Modifier.weight(1f), color = c.text, style = MaterialTheme.typography.bodyMedium)
            Text(label, color = c.muted, style = MaterialTheme.typography.bodyMedium)
        }
        CynSlider(value, onChange, range = range)
    }
}

private val palettes = listOf(
    listOf(Color(0xFF3B3A78), Color(0xFFF0788A), Color(0xFFFFB35C)),
    listOf(Color(0xFF26443C), Color(0xFF7C9A7A), Color(0xFFD9C79A)),
    listOf(Color(0xFF2B2E36), Color(0xFF8C8F96), Color(0xFFD5D2CB)),
    listOf(Color(0xFF0C1630), Color(0xFF25517A), Color(0xFF7FB7C9)),
    listOf(Color(0xFFC9F2E6), Color(0xFFB9C4F5), Color(0xFFF9D5D3)),
    listOf(Color(0xFF3A120E), Color(0xFFB8551F), Color(0xFFF2B35A)),
)

/** Sampul album: gambar jaringan (Coil) bila ada, selain itu lukisan Canvas untuk demo. */
@Composable
fun Artwork(art: Int, modifier: Modifier = Modifier, corner: Dp = 14.dp, url: String? = null) {
    val shaped = modifier.clip(RoundedCornerShape(corner))
    if (url != null) {
        // hqdefault berbingkai 4:3; diperbesar agar bar hitam atas-bawah terpotong.
        val zoom = if ("i.ytimg.com" in url) 1.36f else 1f
        Box(shaped) {
            AsyncImage(url, "Sampul album", Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }, contentScale = ContentScale.Crop)
        }
        return
    }
    val p = palettes[art.mod(palettes.size)]
    Canvas(shaped) {
        clipRect {
            drawRect(Brush.linearGradient(p, Offset.Zero, Offset(size.width * .4f, size.height)))
            val w = size.width
            val h = size.height
            if (art.mod(palettes.size) == 4) {
                val center = Offset(w / 2, h / 2)
                drawCircle(Brush.sweepGradient(listOf(Color(0xFFA8F0E0), Color(0xFFD7B8FF), Color(0xFFFFC9DE), Color(0xFFA8F0E0)), center), w * .34f, center)
                drawCircle(Color.White.copy(.8f), w * .06f, Offset(w * .38f, h * .36f))
            } else {
                drawCircle(Color.White.copy(.75f), w * .13f, Offset(w * .62f, h * .42f))
                listOf(.42f, .55f, .34f, .62f, .48f, .38f, .58f).forEachIndexed { i, tall ->
                    drawRect(Color.Black.copy(.55f), Offset(w * i / 7f, h * (1f - tall * .75f)), Size(w / 8f, h))
                }
            }
        }
    }
}

@Composable
fun SongRow(song: Song, number: Int? = null, onMore: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = LocalCyn.current
    Row(Modifier.fillMaxWidth().pressable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        if (number != null) Text("$number", Modifier.width(24.dp), color = c.muted)
        Artwork(song.art, Modifier.size(52.dp), 12.dp, song.artworkUrl)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(song.title, color = c.text, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = c.muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (song.durationSec > 0) Text(time(song.durationSec), color = c.muted, style = MaterialTheme.typography.labelMedium)
            if (song.hiRes) Text("Hi-Res", color = c.accent, style = MaterialTheme.typography.labelSmall)
        }
        if (onMore != null) IconButton(onMore) { Icon(Icons.Rounded.MoreVert, "Opsi lagu", tint = c.muted) }
    }
}

@Composable
fun Bars(values: List<Float>, modifier: Modifier, color: Color = Accent.mint) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val grow by animateFloatAsState(if (shown) 1f else 0f, androidx.compose.animation.core.tween(700), label = "bars")
    Canvas(modifier) {
        val step = size.width / values.size
        values.forEachIndexed { i, v ->
            val height = size.height * v.coerceIn(0f, 1f) * grow
            drawRoundRect(
                Brush.verticalGradient(listOf(color, Accent.iris), size.height - height, size.height),
                Offset(i * step + step * .2f, size.height - height), Size(step * .6f, height),
                androidx.compose.ui.geometry.CornerRadius(step * .2f),
            )
        }
    }
}
