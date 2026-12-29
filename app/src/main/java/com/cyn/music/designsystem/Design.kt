@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.cyn.music.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cyn.music.R
import com.cyn.music.data.Prefs
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val Oled = Color(0xFF07090C)
val Amber = Color(0xFFFFA63D)
val Cyan = Color(0xFF5CC8F5)
val Muted = Color(0xFF8B909B)

object Look {
    var light by mutableStateOf(false)
}

val Bg: Color get() = if (Look.light) Color(0xFFF2F3F6) else Oled
val Ink: Color get() = if (Look.light) Color(0xFF111318) else Color.White
val Panel: Color get() = if (Look.light) Color.White else Color(0xFF15171D)

private val jakarta = FontFamily(
    listOf(400, 600, 800).map {
        Font(R.font.plus_jakarta, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

@Composable
fun CynTheme(content: @Composable () -> Unit) {
    val base = Typography()
    val type = Typography(
        headlineMedium = base.headlineMedium.copy(fontFamily = jakarta, fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontFamily = jakarta, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = jakarta),
        bodySmall = base.bodySmall.copy(fontFamily = jakarta),
        labelSmall = base.labelSmall.copy(fontFamily = jakarta),
    )
    val dark = when (Prefs.theme) {
        0 -> false
        1 -> true
        else -> isSystemInDarkTheme()
    }
    SideEffect { Look.light = !dark }
    val scheme = if (dark) {
        darkColorScheme(primary = Amber, background = Oled, surface = Color(0xFF15171D))
    } else {
        lightColorScheme(primary = Color(0xFFB45F00), background = Color(0xFFF2F3F6), surface = Color.White)
    }
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}

/** Kaca buram nyata. Elemennya harus saudara, bukan anak, dari hazeSource. */
fun Modifier.glass(state: HazeState, shape: Shape): Modifier {
    val base = if (Look.light) Color.White else Color(0xFF12141A)
    val edge = Brush.linearGradient(listOf(Color.White.copy(.42f), Color.White.copy(.04f), Color.White.copy(.02f), Color.White.copy(.22f)))
    val body = if (Prefs.glass) {
        clip(shape).hazeEffect(
            state,
            HazeStyle(backgroundColor = Bg, tints = listOf(HazeTint(base.copy(Prefs.tint))), blurRadius = (10 + 25 * Prefs.blur).dp, noiseFactor = .05f),
        )
    } else {
        clip(shape).background(base.copy(.97f))
    }
    return body.background(Brush.verticalGradient(listOf(Color.White.copy(.08f), Color.Transparent))).border(1.dp, edge, shape)
}

fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .95f else 1f, spring(), label = "tekan")
    graphicsLayer { scaleX = scale; scaleY = scale }.clickable(source, null, onClick = onClick)
}
