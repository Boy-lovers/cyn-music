package com.cyn.music.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.cyn.music.designsystem.LocalCyn

@Composable
fun CynSlider(
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onFinished: () -> Unit = {},
) {
    val change by rememberUpdatedState(onChange)
    val finished by rememberUpdatedState(onFinished)
    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val active = pressed || dragging
    val track by animateDpAsState(if (active) 7.dp else 4.dp, label = "track")
    val thumb by animateDpAsState(if (active) 16.dp else 10.dp, label = "thumb")
    val ink = if (LocalCyn.current.isDark) Color.White else Color(0xFF111318)
    Canvas(
        modifier.fillMaxWidth().height(32.dp)
            .pointerInput(range) {
                fun at(x: Float) = range.start + (x / size.width).coerceIn(0f, 1f) * (range.endInclusive - range.start)
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; change(at(it.x)) },
                    onDragEnd = { dragging = false; finished() },
                    onDragCancel = { dragging = false; finished() },
                ) { event, _ -> event.consume(); change(at(event.position.x)) }
            }
            .pointerInput(range) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = {
                        change(range.start + (it.x / size.width).coerceIn(0f, 1f) * (range.endInclusive - range.start))
                        finished()
                    },
                )
            },
    ) {
        val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
        val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
        val h = track.toPx()
        val top = (size.height - h) / 2
        drawRoundRect(ink.copy(.22f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2))
        if (fraction > 0f) drawRoundRect(ink, Offset(0f, top), Size((size.width * fraction).coerceAtLeast(h), h), CornerRadius(h / 2))
        val r = thumb.toPx() / 2
        drawCircle(ink, r, Offset((size.width * fraction).coerceIn(r, size.width - r), size.height / 2))
    }
}
