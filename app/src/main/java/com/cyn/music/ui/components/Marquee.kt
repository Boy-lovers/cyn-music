package com.cyn.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.cyn.music.data.Prefs
import kotlinx.coroutines.delay

/** Judul berjalan rata kiri: dua salinan berurutan sehingga putarannya tanpa lompatan. */
@Composable
fun SmoothMarquee(text: String, color: Color, style: TextStyle, modifier: Modifier = Modifier) {
    var box by remember { mutableIntStateOf(0) }
    var word by remember(text) { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    val gap = with(LocalDensity.current) { 40.dp.roundToPx() }
    val overflow = box > 0 && word > box
    LaunchedEffect(text, box, word) {
        scroll.scrollTo(0)
        if (overflow && !Prefs.reduceMotion) {
            while (true) {
                delay(1800)
                scroll.animateScrollTo(word + gap, tween((word + gap) * 9, easing = LinearEasing))
                scroll.scrollTo(0)
            }
        }
    }
    Box(
        modifier.fillMaxWidth().onSizeChanged { box = it.width }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (overflow) {
                    val left = if (scroll.value > 0) Color.Transparent else Color.Black
                    drawRect(
                        Brush.horizontalGradient(0f to left, .06f to Color.Black, .9f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        Row(Modifier.horizontalScroll(scroll, enabled = false)) {
            Text(text, Modifier.onSizeChanged { word = it.width }, color = color, style = style, maxLines = 1, softWrap = false)
            if (overflow) {
                Spacer(Modifier.width(40.dp))
                Text(text, color = color, style = style, maxLines = 1, softWrap = false)
            }
        }
    }
}
