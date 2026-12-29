package com.cyn.music.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.cyn.music.R
import com.cyn.music.designsystem.consumeTaps
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CynSplashOverlay(done: () -> Unit) {
    val logo = remember { Animatable(.72f) }
    val title = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val finish by rememberUpdatedState(done)
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = .72f, stiffness = 180f)) }
        delay(250)
        launch { title.animateTo(1f, tween(450)) }
        delay(800)
        exit.animateTo(1f, tween(350))
        finish()
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                scaleX = 1f + exit.value * .12f
                scaleY = 1f + exit.value * .12f
            }
            .background(Color(0xFF07090C))
            .consumeTaps(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(.16f), Color.Transparent))))
                Image(
                    painterResource(R.drawable.cyn_logo), "Cyn Music",
                    Modifier.size(132.dp).graphicsLayer { scaleX = logo.value; scaleY = logo.value },
                )
            }
            Text(
                "Cyn Music", color = Color.White, style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 24.dp.toPx() },
            )
        }
    }
}
