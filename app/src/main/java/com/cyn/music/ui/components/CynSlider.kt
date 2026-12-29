package com.cyn.music.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@Composable
fun CynSlider(value: Float, onChange: (Float) -> Unit, color: Color = Color.White, onFinished: () -> Unit) {
    val change by rememberUpdatedState(onChange)
    val finished by rememberUpdatedState(onFinished)
    var dragging by remember { mutableStateOf(false) }
    val track by animateDpAsState(if (dragging) 7.dp else 4.dp, label = "rel")
    Canvas(
        Modifier.fillMaxWidth().height(32.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false; finished() },
                    onDragCancel = { dragging = false; finished() },
                ) { event, _ -> event.consume(); change((event.position.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)); finished() }
            },
    ) {
        val h = track.toPx()
        val top = (size.height - h) / 2
        val filled = size.width * value.coerceIn(0f, 1f)
        drawRoundRect(color.copy(.22f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2))
        drawRoundRect(color, Offset(0f, top), Size(filled, h), CornerRadius(h / 2))
        val r = h * 1.3f
        drawCircle(color, r, Offset(filled.coerceIn(r, size.width - r), size.height / 2))
    }
}
