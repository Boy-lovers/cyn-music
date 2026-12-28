@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.cyn.music.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import com.cyn.music.R

data class CynColors(
    val bg: Color, val surface: Color, val text: Color, val muted: Color,
    val line: Color, val glass: Color, val accent: Color, val isDark: Boolean,
)

val DarkColors = CynColors(
    Color(0xFF07080A), Color(0xFF17191E), Color(0xFFF5F6F8), Color(0xFF9398A3),
    Color(0x1FFFFFFF), Color(0x8A1C1F26), Color(0xFFFFA63D), true,
)
val LightColors = CynColors(
    Color(0xFFF3F4F7), Color(0xFFFFFFFF), Color(0xFF111318), Color(0xFF5F6571),
    Color(0x1F000000), Color(0xA6FFFFFF), Color(0xFFB45F00), false,
)

/** Aksen per kelompok layar, mengikuti mockup. */
object Accent {
    val amber = Color(0xFFFFA63D)
    val aqua = Color(0xFF8FE3E0)
    val mint = Color(0xFF45E6A8)
    val sky = Color(0xFF5CC8F5)
    val iris = Color(0xFF8C93F5)
    val coral = Color(0xFFFF3B5C)
    val cobalt = Color(0xFF2F48E0)
    val pink = Color(0xFFFF4FA8)
}

data class UiPrefs(
    val glassOpacity: Float = .72f,
    val blur: Float = .55f,
    val radius: Float = 24f,
    val reduceMotion: Boolean = false,
    val fontScale: Float = 1f,
)

val LocalCyn = staticCompositionLocalOf { DarkColors }
val LocalPrefs = staticCompositionLocalOf { UiPrefs() }

private val Jakarta = FontFamily(
    listOf(400, 500, 600, 700, 800).map {
        Font(R.font.plus_jakarta, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

@Composable
fun CynTheme(dark: Boolean, prefs: UiPrefs, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(primary = c.accent, background = c.bg, surface = c.surface, onSurface = c.text, onBackground = c.text)
    } else {
        lightColorScheme(primary = c.accent, background = c.bg, surface = c.surface, onSurface = c.text, onBackground = c.text)
    }
    val base = Typography()
    fun TextStyle.j() = copy(fontFamily = Jakarta, fontSize = fontSize * prefs.fontScale)
    val type = Typography(
        headlineLarge = base.headlineLarge.j().copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = base.headlineMedium.j().copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.j().copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.j().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.j(), bodyMedium = base.bodyMedium.j(), bodySmall = base.bodySmall.j(),
        labelLarge = base.labelLarge.j(), labelMedium = base.labelMedium.j(), labelSmall = base.labelSmall.j(),
    )
    CompositionLocalProvider(LocalCyn provides c, LocalPrefs provides prefs) {
        MaterialTheme(colorScheme = scheme, typography = type, content = content)
    }
}
