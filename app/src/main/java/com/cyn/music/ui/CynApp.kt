@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.cyn.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cyn.music.R
import com.cyn.music.designsystem.CynTheme
import com.cyn.music.designsystem.Muted
import com.cyn.music.designsystem.Oled
import com.cyn.music.designsystem.glass
import com.cyn.music.designsystem.pressable
import com.cyn.music.ui.components.Cover
import com.cyn.music.ui.components.Dock
import com.cyn.music.ui.screens.FullPlayer
import com.cyn.music.ui.screens.HomeScreen
import com.cyn.music.ui.screens.LibraryScreen
import com.cyn.music.ui.screens.MeScreen
import com.cyn.music.ui.screens.SearchScreen
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CynApp(vm: CynViewModel = viewModel()) {
    CynTheme {
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var splash by rememberSaveable { mutableStateOf(true) }
        val haze = remember { HazeState() }
        val expand = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val open by remember { derivedStateOf { expand.value > .001f } }
        val spec = spring<Float>(dampingRatio = .85f, stiffness = 320f)
        val height = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
        // Tarikan 1:1 antara mini player (0) dan pemutar penuh (1).
        val drag = Modifier.pointerInput(height) {
            var value = 0f
            var start = 0f
            fun settle() {
                val target = if (start < .5f) (if (value > .15f) 1f else 0f) else (if (value > .82f) 1f else 0f)
                scope.launch { expand.animateTo(target, spec) }
            }
            detectVerticalDragGestures(
                onDragStart = { start = expand.value; value = start },
                onDragEnd = { settle() },
                onDragCancel = { settle() },
            ) { change, delta ->
                change.consume()
                value = (value - delta / height).coerceIn(0f, 1f)
                scope.launch { expand.snapTo(value) }
            }
        }
        val close: () -> Unit = { scope.launch { expand.animateTo(0f, spec) } }

        Box(Modifier.fillMaxSize().background(Oled)) {
            Box(Modifier.fillMaxSize().hazeSource(haze).background(Oled)) {
                Crossfade(tab, label = "tab") { page ->
                    when (page) {
                        0 -> HomeScreen(vm) { tab = 3 }
                        1 -> LibraryScreen(vm)
                        2 -> MeScreen()
                        else -> SearchScreen(vm)
                    }
                }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                vm.error?.let { Text(it, color = Color(0xFFFF8A80), maxLines = 2) }
                vm.current?.let { song ->
                    Column(
                        Modifier.fillMaxWidth().then(drag)
                            .pressable { scope.launch { expand.animateTo(1f, spec) } }
                            .glass(haze, CircleShape),
                    ) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Cover(song, Modifier.size(44.dp), 22.dp)
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(song.title, Modifier.basicMarquee(), color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(song.artist, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            IconButton({ vm.toggle() }) {
                                Icon(if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", tint = Color.White)
                            }
                            IconButton({ vm.next() }) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White) }
                        }
                        MiniProgress(vm)
                    }
                }
                Dock(tab, haze) { tab = it }
            }
            val song = vm.current
            if (open && song != null) {
                BackHandler(onBack = close)
                Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - expand.value).coerceAtLeast(0f) * size.height }) {
                    FullPlayer(song, vm, drag, close)
                }
            }
            if (splash) Splash { splash = false }
        }
    }
}

@Composable
private fun MiniProgress(vm: CynViewModel) {
    val fraction = if (vm.duration > 0) (vm.position.toFloat() / vm.duration).coerceIn(0f, 1f) else 0f
    Box(Modifier.padding(horizontal = 28.dp).fillMaxWidth(fraction).height(2.dp).background(Color.White))
}

@Composable
private fun Splash(done: () -> Unit) {
    val scale = remember { Animatable(.72f) }
    val title = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = .72f, stiffness = 180f)) }
        delay(250)
        launch { title.animateTo(1f, tween(450)) }
        delay(800)
        exit.animateTo(1f, tween(350))
        done()
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                scaleX = 1f + exit.value * .12f
                scaleY = 1f + exit.value * .12f
            }
            .background(Oled)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.cyn_logo), null,
                Modifier.size(132.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            )
            Text(
                "Cyn Music",
                Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 60f },
                color = Color.White, style = MaterialTheme.typography.headlineMedium,
            )
        }
    }
}
