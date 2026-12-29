package com.cyn.music.ui

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.cyn.music.designsystem.*
import com.cyn.music.model.ThemeMode
import com.cyn.music.ui.components.*
import com.cyn.music.ui.screens.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Route {
    Home, Search, Library, Playlist, Me, Stats, History, Recap, Poster, Settings,
    HiFi, EqBasic, EqPro, Timer, LyricSettings, Appearance, Island, Cards, LockScreen, HomeWidget,
}

private val dockRoutes = setOf(Route.Home, Route.Search, Route.Library, Route.Playlist, Route.Me, Route.Stats, Route.History)
private val tabRoutes = listOf(Route.Home, Route.Library, Route.Me)

@Composable
fun CynApp(vm: CynViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val dark = when (s.theme) {
        ThemeMode.Gelap -> true
        ThemeMode.Terang -> false
        ThemeMode.Otomatis -> isSystemInDarkTheme()
    }
    CynTheme(dark, UiPrefs(s.glassOpacity, s.blur, s.radius, s.reduceMotion, s.fontScale)) {
        val nav = rememberNavController()
        val haze = remember { HazeState() }
        val expand = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val playerVisible by remember { derivedStateOf { expand.value > .001f } }
        var splash by rememberSaveable { mutableStateOf(true) }
        val entry by nav.currentBackStackEntryAsState()
        val current = Route.entries.firstOrNull { it.name == entry?.destination?.route } ?: Route.Home
        val go: (Route) -> Unit = { if (it != current) nav.navigate(it.name) { launchSingleTop = true } }
        val back: () -> Unit = { nav.popBackStack() }
        val tab: (Route) -> Unit = {
            nav.navigate(it.name) {
                popUpTo(Route.Home.name) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        val showDock = current in dockRoutes
        val view = LocalView.current
        SideEffect {
            (view.context as? Activity)?.window?.let {
                val controller = WindowCompat.getInsetsController(it, view)
                controller.isAppearanceLightStatusBars = !dark && !playerVisible && !splash
                controller.isAppearanceLightNavigationBars = !dark && !playerVisible && !splash
            }
        }
        LaunchedEffect(s.notice) {
            if (s.notice != null) {
                delay(3500)
                vm.notify(null)
            }
        }
        Box(Modifier.fillMaxSize().background(LocalCyn.current.bg)) {
            CompositionLocalProvider(LocalBottomInset provides if (showDock) 150.dp else 24.dp) {
                val ms = if (s.reduceMotion) 0 else 320
                NavHost(
                    nav, Route.Home.name, Modifier.fillMaxSize().hazeSource(haze),
                    enterTransition = { fadeIn(tween(ms)) + slideInVertically(tween(ms)) { it / 16 } },
                    exitTransition = { fadeOut(tween(ms / 2)) },
                    popEnterTransition = { fadeIn(tween(ms)) },
                    popExitTransition = { fadeOut(tween(ms)) + slideOutVertically(tween(ms)) { it / 16 } },
                ) {
                    Route.entries.forEach { r ->
                        composable(r.name) {
                            when (r) {
                                Route.Home -> HomeScreen(s, vm, go)
                                Route.Search -> SearchScreen(s, vm)
                                Route.Library -> LibraryScreen(s, vm, go)
                                Route.Playlist -> PlaylistScreen(s, vm, back)
                                Route.Me -> MeScreen(s, vm, go)
                                Route.Stats -> StatsScreen(s, vm, back)
                                Route.History -> HistoryScreen(s, vm, back)
                                Route.Recap -> RecapScreen(s, go, back)
                                Route.Poster -> PosterScreen(s, vm, back)
                                Route.Settings -> SettingsScreen(s, vm, go, back)
                                Route.HiFi -> HiFiScreen(s, vm, go, back)
                                Route.EqBasic -> EqBasicScreen(s, vm, go, back)
                                Route.EqPro -> EqProScreen(s, vm, back)
                                Route.Timer -> TimerScreen(s, vm, back)
                                Route.LyricSettings -> LyricSettingsScreen(s, vm, back)
                                Route.Appearance -> AppearanceScreen(s, vm, go, back)
                                Route.Island -> IslandScreen(s, vm, go, back)
                                Route.Cards -> CardsScreen(s, vm, back)
                                Route.LockScreen -> LockStyleScreen(s, vm, go, back)
                                Route.HomeWidget -> HomeWidgetScreen(s, vm, back)
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                showDock, Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            ) {
                Column(Modifier.navigationBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (s.hasSong) MiniPlayer(s, vm, haze, expand)
                    val selected = when (current) {
                        Route.Home -> 0
                        Route.Library, Route.Playlist -> 1
                        Route.Me, Route.Stats, Route.History -> 2
                        else -> -1
                    }
                    Dock(selected, current == Route.Search, haze, { tab(tabRoutes[it]) }) { tab(Route.Search) }
                }
            }
            if (playerVisible && s.hasSong) {
                FullPlayer(s, vm, expand) { scope.launch { expand.animateTo(0f, spring(dampingRatio = .85f, stiffness = 320f)) } }
            }
            AnimatedVisibility(s.notice != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) {
                Text(s.notice.orEmpty(), Modifier.liquidGlass(CircleShape, tint = LocalCyn.current.surface).padding(horizontal = 18.dp, vertical = 12.dp), color = LocalCyn.current.text)
            }
            if (splash) CynSplashOverlay { splash = false }
        }
    }
}
