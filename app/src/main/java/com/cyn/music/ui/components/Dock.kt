package com.cyn.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.Amber
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.glass
import com.cyn.music.designsystem.pressable
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Tab 0..2 pada pil kaca dengan lensa geser; tab 3 adalah tombol Cari terpisah. */
@Composable
fun Dock(selected: Int, haze: HazeState, onSelect: (Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val position = remember { Animatable(0f) }
    val select by rememberUpdatedState(onSelect)
    val snap = spring<Float>(dampingRatio = .78f, stiffness = 380f)
    LaunchedEffect(selected) { if (selected < 3) position.animateTo(selected.toFloat(), snap) }
    val prism = Brush.sweepGradient(listOf(Color(0xAA00E5FF), Color(0xAAFF4FD8), Color(0xAAFFE66B), Color(0x99FFFFFF), Color(0xAA00E5FF)))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.weight(1f).height(64.dp).glass(haze, CircleShape).padding(5.dp)) {
            val tab = maxWidth / 3
            val px = with(LocalDensity.current) { tab.toPx() }
            if (selected < 3) {
                Box(
                    Modifier.offset { IntOffset((position.value * px).roundToInt(), 0) }.width(tab).fillMaxHeight()
                        .clip(CircleShape).background(Color.White.copy(.1f)).border(1.5.dp, prism, CircleShape),
                )
            }
            Row(
                Modifier.fillMaxSize().pointerInput(px) {
                    var value = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { value = (it.x / px - .5f).coerceIn(0f, 2f) },
                        onDragEnd = {
                            val target = value.roundToInt()
                            scope.launch { position.animateTo(target.toFloat(), snap) }
                            select(target)
                        },
                    ) { change, delta ->
                        change.consume()
                        value = (value + delta / px).coerceIn(0f, 2f)
                        scope.launch { position.snapTo(value) }
                    }
                },
            ) {
                listOf("Beranda" to Icons.Rounded.Home, "Pustaka" to Icons.Rounded.LibraryMusic, "Kamu" to Icons.Rounded.Person)
                    .forEachIndexed { i, (label, icon) ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight().pressable { select(i) },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(icon, label, tint = if (i == selected) Color.White else Muted)
                            Text(label, color = if (i == selected) Color.White else Muted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
            }
        }
        Box(Modifier.size(64.dp).pressable { select(3) }.glass(haze, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Search, "Cari", tint = if (selected == 3) Amber else Color.White)
        }
    }
}
