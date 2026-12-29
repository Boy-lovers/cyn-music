package com.cyn.music.designsystem

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Permukaan Liquid Glass. Berikan [haze] hanya untuk elemen yang mengambang DI ATAS
 * konten ber-hazeSource (dock, mini player). Kartu biasa cukup tint + pantulan tepi.
 */
fun Modifier.liquidGlass(shape: Shape? = null, haze: HazeState? = null, tint: Color? = null): Modifier = composed {
    val c = LocalCyn.current
    val p = LocalPrefs.current
    val s = shape ?: RoundedCornerShape(p.radius.dp)
    val fill = tint ?: c.glass.copy(alpha = c.glass.alpha * p.glassOpacity / .72f)
    val shine = if (c.isDark) Color.White else Color.Black
    var m = clip(s)
    m = if (haze != null) {
        m.hazeEffect(haze, HazeStyle(backgroundColor = c.bg, tints = listOf(HazeTint(fill)), blurRadius = (11 + 26 * p.blur).dp, noiseFactor = .06f))
    } else {
        m.background(fill)
    }
    m.background(Brush.verticalGradient(listOf(shine.copy(.07f), Color.Transparent)))
        .border(1.dp, Brush.linearGradient(listOf(shine.copy(.28f), shine.copy(.04f), shine.copy(.14f))), s)
}

/** Klik dengan efek tekan halus dan haptik. */
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduce = LocalPrefs.current.reduceMotion
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(if (pressed && !reduce) .96f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "press")
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Masuk bertahap; dipakai pada blok utama tiap layar. */
fun Modifier.entrance(index: Int = 0): Modifier = composed {
    val reduce = LocalPrefs.current.reduceMotion
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(380, delayMillis = minOf(index, 6) * 55, easing = FastOutSlowInEasing)) }
    graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 28.dp.toPx() }
}

/** Menahan ketukan agar tidak tembus ke layar di bawah overlay. */
fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }
