package com.cyn.music.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.cyn.music.data.Prefs
import com.cyn.music.designsystem.Bg
import com.cyn.music.designsystem.Ink
import com.cyn.music.designsystem.Look
import com.cyn.music.ui.screens.HistoryScreen
import com.cyn.music.ui.screens.LocalScreen
import com.cyn.music.ui.screens.PlaylistScreen
import com.cyn.music.ui.screens.RecapScreen
import com.cyn.music.ui.screens.SettingsScreen
import com.cyn.music.ui.screens.StatsScreen
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import com.cyn.music.ui.components.SmoothMarquee
import com.cyn.music.ui.components.TapIcon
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
        // Tumpukan halaman di atas tab, dipisah "/".
        var stack by rememberSaveable { mutableStateOf("") }
        val sub = stack.substringAfterLast('/')
        val go: (String) -> Unit = { stack = "$stack/$it" }
        val back: () -> Unit = { stack = stack.substringBeforeLast('/', "") }
        var folded by remember { mutableStateOf(false) }
        val scrolling = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < -8f && Prefs.foldDock) folded = true else if (available.y > 8f) folded = false
                    return Offset.Zero
                }
            }
        }
        val view = LocalView.current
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
        SideEffect {
            (view.context as? Activity)?.window?.let {
                val bars = WindowCompat.getInsetsController(it, view)
                val dark = Look.light && !open && !splash
                bars.isAppearanceLightStatusBars = dark
                bars.isAppearanceLightNavigationBars = dark
            }
        }
        BackHandler(enabled = stack.isNotEmpty()) { back() }

        Box(Modifier.fillMaxSize().background(Bg)) {
            Box(Modifier.fillMaxSize().nestedScroll(scrolling).hazeSource(haze).background(Bg)) {
                val key = if (stack.isEmpty()) "tab$tab" else sub
                val ms = if (Prefs.reduceMotion) 0 else 260
                AnimatedContent(
                    key,
                    transitionSpec = {
                        (fadeIn(tween(ms)) + slideInHorizontally(tween(ms)) { it / 10 } + scaleIn(tween(ms), initialScale = .97f))
                            .togetherWith(fadeOut(tween(ms / 2)) + scaleOut(tween(ms / 2), targetScale = .98f))
                    },
                    label = "halaman",
                ) { page ->
                    Box(Modifier.fillMaxSize()) {
                        when {
                            page == "tab0" -> HomeScreen(vm, go)
                            page == "tab1" -> LibraryScreen(vm, go)
                            page == "tab2" -> MeScreen(go)
                            page == "tab3" -> SearchScreen(vm)
                            page == "stats" -> StatsScreen(vm, back)
                            page == "history" -> HistoryScreen(vm, back)
                            page == "recap" -> RecapScreen(back)
                            page == "local" -> LocalScreen(vm, back)
                            page.startsWith("list:") -> PlaylistScreen(page.removePrefix("list:"), vm, back)
                            else -> SettingsScreen(page, go, back)
                        }
                    }
                }
            }
            val pick: (Int) -> Unit = {
                tab = it
                stack = ""
                folded = false
            }
            if (sub != "recap") {
                Column(
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    vm.error?.let { Text(it, color = Color(0xFFFF8A80), maxLines = 2) }
                    val playingSong = vm.current
                    val mini: @Composable (Modifier) -> Unit = { modifier ->
                        if (playingSong != null) {
                            Column(
                                modifier.graphicsLayer { alpha = (1f - expand.value * 2.5f).coerceIn(0f, 1f) }
                                    .then(drag)
                                    .pressable { scope.launch { expand.animateTo(1f, spec) } }
                                    .glass(haze, CircleShape),
                            ) {
                                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Cover(playingSong, Modifier.size(44.dp), 22.dp)
                                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                        SmoothMarquee(playingSong.title, Ink, MaterialTheme.typography.titleMedium)
                                        Text(playingSong.artist, color = Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                    TapIcon({ vm.toggle() }) {
                                        Icon(if (vm.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar atau jeda", tint = Ink)
                                    }
                                    TapIcon({ vm.next() }) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Ink) }
                                }
                                MiniProgress(vm)
                            }
                        }
                    }
                    AnimatedContent(folded && playingSong != null, label = "dock") { small ->
                        if (small) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(56.dp).pressable { folded = false }.glass(haze, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Home, "Buka dock", tint = Ink)
                                }
                                mini(Modifier.weight(1f))
                                Box(Modifier.size(56.dp).pressable { pick(3) }.glass(haze, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Search, "Cari", tint = Ink)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                mini(Modifier.fillMaxWidth())
                                Dock(tab, haze, pick)
                            }
                        }
                    }
                }
            }
            // Pemutar tetap tersusun di luar layar agar tarikan pertama tidak patah.
            val song = vm.current
            if (song != null) {
                if (open) BackHandler(onBack = close)
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val e = expand.value
                        translationY = (1f - e).coerceAtLeast(0f) * size.height
                        alpha = (e * 3f).coerceIn(0f, 1f)
                        shape = RoundedCornerShape((1f - e).coerceIn(0f, 1f) * 40.dp.toPx())
                        clip = true
                    },
                ) {
                    val art = Modifier.graphicsLayer {
                        val k = .82f + .18f * expand.value.coerceIn(0f, 1f)
                        scaleX = k
                        scaleY = k
                    }
                    FullPlayer(song, vm, drag, art, close)
                }
            }
            if (splash) Splash { splash = false }
        }
    }
}

@Composable
private fun MiniProgress(vm: CynViewModel) {
    val fraction = if (vm.duration > 0) (vm.position.toFloat() / vm.duration).coerceIn(0f, 1f) else 0f
    Box(Modifier.padding(horizontal = 28.dp).fillMaxWidth(fraction).height(2.dp).background(Ink))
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
