@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.cyn.music.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val Oled = Color(0xFF07090C)
val Amber = Color(0xFFFFA63D)
val Cyan = Color(0xFF5CC8F5)
val Muted = Color(0xFF9398A3)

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
    MaterialTheme(colorScheme = darkColorScheme(primary = Amber, background = Oled, onBackground = Color.White, onSurface = Color.White), typography = type, content = content)
}

/** Kaca buram nyata. Elemennya harus saudara, bukan anak, dari hazeSource. */
fun Modifier.glass(state: HazeState, shape: Shape): Modifier = clip(shape)
    .hazeEffect(state, HazeStyle(backgroundColor = Oled, tints = listOf(HazeTint(Color(0x8C1C1F26))), blurRadius = 25.dp, noiseFactor = .06f))
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(.28f), Color.White.copy(.06f))), shape)

fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .95f else 1f, spring(), label = "tekan")
    graphicsLayer { scaleX = scale; scaleY = scale }.clickable(source, null, onClick = onClick)
}
