package com.cyn.music.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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

/** 25 layar mockup, berurutan sesuai nomornya. */
enum class Route(val label: String) {
    Home("Beranda utama"), Discover("Beranda temukan"), Search("Cari & Tanya AI"), Library("Pustaka"), Playlist("Detail playlist"),
    Player("Pemutar utama"), Ambient("Mode ambient & video"), Lyrics("Lirik interaktif"), Queue("Antrean"), Options("Opsi & bagikan"),
    Me("Profil Kamu"), Stats("Statistik"), History("Riwayat"), Recap("Kilas balik"), Poster("Poster kilas balik"),
    HiFi("Pemutaran & Hi-Fi"), EqBasic("Equalizer basic & ruang"), EqPro("Equalizer pro"), Timer("Timer tidur & rutinitas"), LyricSettings("Pengaturan lirik"),
    Appearance("Tampilan & performa"), Island("Dynamic Island Studio"), Cards("Kartu island & widget"), LockScreen("Gaya layar kunci"), HomeWidget("Widget beranda"),
}

private val dockRoutes = setOf(Route.Home, Route.Discover, Route.Search, Route.Library, Route.Playlist, Route.Me, Route.Stats, Route.History)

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
        LaunchedEffect(s.notice) {
            if (s.notice != null) {
                delay(2200)
                vm.notify(null)
            }
        }
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalBottomInset provides if (showDock) 150.dp else 24.dp) {
                val ms = if (s.reduceMotion) 0 else 360
                NavHost(
                    nav, Route.Home.name, Modifier.fillMaxSize().hazeSource(haze).navigationBarsPadding(),
                    enterTransition = { fadeIn(tween(ms)) + slideInVertically(tween(ms)) { it / 14 } },
                    exitTransition = { fadeOut(tween(ms / 2)) },
                    popEnterTransition = { fadeIn(tween(ms)) },
                    popExitTransition = { fadeOut(tween(ms)) + slideOutVertically(tween(ms)) { it / 14 } },
                ) {
                    Route.entries.forEach { r ->
                        composable(r.name) {
                            when (r) {
                                Route.Home -> HomeScreen(s, vm, go)
                                Route.Discover -> DiscoverScreen(vm, go, back)
                                Route.Search -> SearchScreen(vm, go)
                                Route.Library -> LibraryScreen(s, vm, go)
                                Route.Playlist -> PlaylistScreen(s, vm, go, back)
                                Route.Player -> PlayerScreen(s, vm, go, back)
                                Route.Ambient -> AmbientScreen(s, vm, back)
                                Route.Lyrics -> LyricsScreen(s, vm, go, back)
                                Route.Queue -> QueueScreen(s, vm, back)
                                Route.Options -> OptionsScreen(s, vm, go, back)
                                Route.Me -> MeScreen(s, vm, go)
                                Route.Stats -> StatsScreen(s, vm, back)
                                Route.History -> HistoryScreen(s, vm, back)
                                Route.Recap -> RecapScreen(go, back)
                                Route.Poster -> PosterScreen(vm, back)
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
                    MiniPlayer(s, vm, haze) { go(Route.Player) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).height(64.dp).liquidGlass(CircleShape, haze).padding(5.dp)) {
                            DockTab("Beranda", Icons.Rounded.Home, current == Route.Home || current == Route.Discover) { tab(Route.Home) }
                            DockTab("Pustaka", Icons.Rounded.LibraryMusic, current == Route.Library || current == Route.Playlist) { tab(Route.Library) }
                            DockTab("Kamu", Icons.Rounded.Person, current in setOf(Route.Me, Route.Stats, Route.History)) { tab(Route.Me) }
                        }
                        Box(Modifier.size(64.dp).pressable { tab(Route.Search) }.liquidGlass(CircleShape, haze), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, "Cari", tint = if (current == Route.Search) LocalCyn.current.accent else LocalCyn.current.text)
                        }
                    }
                }
            }
            AnimatedVisibility(s.notice != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) {
                Text(s.notice.orEmpty(), Modifier.liquidGlass(CircleShape, tint = LocalCyn.current.surface).padding(horizontal = 18.dp, vertical = 12.dp), color = LocalCyn.current.text)
            }
        }
    }
}

@Composable
private fun RowScope.DockTab(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val c = LocalCyn.current
    Column(
        Modifier.weight(1f).fillMaxHeight().pressable(onClick = onClick)
            .then(if (selected) Modifier.liquidGlass(CircleShape, tint = c.text.copy(.12f)) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (selected) c.text else c.muted)
        Text(label, color = if (selected) c.text else c.muted, style = MaterialTheme.typography.labelSmall)
    }
}
