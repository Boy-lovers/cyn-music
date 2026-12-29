package com.cyn.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Prefs
import com.cyn.music.designsystem.Amber
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.glass
import com.cyn.music.designsystem.pressable
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val items = listOf("Beranda" to Icons.Rounded.Home, "Pustaka" to Icons.Rounded.LibraryMusic, "Kamu" to Icons.Rounded.Person)

/** Tab 0..2 pada pil kaca dengan lensa yang menempel di jari; 3 = tombol Cari. */
@Composable
fun Dock(selected: Int, haze: HazeState, onSelect: (Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val position = remember { Animatable(0f) }
    var pull by remember { mutableFloatStateOf(0f) }
    val stretch by animateFloatAsState(pull, spring(dampingRatio = .55f, stiffness = 500f), label = "tarik")
    val select by rememberUpdatedState(onSelect)
    val haptic = LocalHapticFeedback.current
    val snap = spring<Float>(dampingRatio = .72f, stiffness = 380f)
    LaunchedEffect(selected) { if (selected < 3) position.animateTo(selected.toFloat(), snap) }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.weight(1f).height(64.dp).glass(haze, CircleShape).padding(5.dp)) {
            val tab = maxWidth / 3
            val px = with(LocalDensity.current) { tab.toPx() }
            if (selected < 3) {
                Box(
                    Modifier.width(tab).fillMaxHeight()
                        .graphicsLayer {
                            val speed = if (Prefs.reduceMotion) 0f else (stretch + abs(position.velocity) * .035f).coerceAtMost(.24f)
                            translationX = position.value * px
                            scaleX = 1f + speed
                            scaleY = 1f - speed * .45f
                        }
                        .clip(CircleShape)
                        .background(Ink.copy(.1f))
                        .drawWithContent {
                            drawContent()
                            // Rim prismatik bergeser mengikuti posisi lensa.
                            val shift = position.value / 2f * size.width
                            val prism = Brush.linearGradient(
                                listOf(Color(0x9900E5FF), Color(0x66FFFFFF), Color(0x88FF4FD8), Color(0x66FFE66B), Color(0x9900E5FF)),
                                start = Offset(-shift, 0f),
                                end = Offset(size.width * 2f - shift, size.height),
                            )
                            val line = 1.4.dp.toPx()
                            drawRoundRect(
                                prism, Offset(line / 2, line / 2), size.copy(width = size.width - line, height = size.height - line),
                                CornerRadius(size.height / 2), style = Stroke(line),
                            )
                            drawRoundRect(
                                Brush.verticalGradient(listOf(Color.White.copy(.22f), Color.Transparent), endY = size.height * .55f),
                                cornerRadius = CornerRadius(size.height / 2),
                            )
                        },
                )
            }
            Row(
                Modifier.fillMaxSize().pointerInput(px) {
                    var value = 0f
                    var last = 0
                    fun release() {
                        pull = 0f
                        val target = value.roundToInt()
                        scope.launch { position.animateTo(target.toFloat(), snap) }
                        select(target)
                    }
                    detectHorizontalDragGestures(
                        onDragStart = {
                            value = (it.x / px - .5f).coerceIn(0f, 2f)
                            last = value.roundToInt()
                            scope.launch { position.snapTo(value) }
                        },
                        onDragEnd = { release() },
                        onDragCancel = { release() },
                    ) { change, delta ->
                        change.consume()
                        value = (value + delta / px).coerceIn(0f, 2f)
                        pull = (abs(delta) / px * 2.5f).coerceAtMost(.2f)
                        if (value.roundToInt() != last) {
                            last = value.roundToInt()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        scope.launch { position.snapTo(value) }
                    }
                },
            ) {
                items.forEachIndexed { i, item ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable { select(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(item.second, item.first, tint = if (i == selected) Ink else Muted)
                        if (Prefs.tabLabels) {
                            Text(item.first, color = if (i == selected) Ink else Muted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        Box(Modifier.size(64.dp).pressable { select(3) }.glass(haze, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Search, "Cari", tint = if (selected == 3) Amber else Ink)
        }
    }
}
