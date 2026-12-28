package com.cynmusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color(0xFF07080C))) { CynMusicRoot() }
        }
    }
}

@Composable
private fun CynMusicRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { PrefsStore(context) }
    val hazeState = remember { HazeState() }
    val screenHeightPx = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)

    val exoPlayer = remember {
        val dsFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context).setMediaSourceFactory(DefaultMediaSourceFactory(dsFactory)).build()
    }

    var state by remember { mutableStateOf(store.load()) }
    fun updateState(next: PersistedState) { state = next; store.save(next) }

    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchActive by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var statsOpen by remember { mutableStateOf(false) }
    var storyOpen by remember { mutableStateOf(false) }

    val expandAnim = remember { Animatable(0f) }
    fun snapPlayer(open: Boolean) {
        scope.launch { expandAnim.animateTo(if (open) 1f else 0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) }
    }

    var queue by remember { mutableStateOf(DEFAULT_SONGS) }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var currentTrack by remember { mutableStateOf(DEFAULT_SONGS.first()) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(DEFAULT_SONGS.first().durationSec * 1000L) }
    var qualityLabel by remember { mutableStateOf("Opus · 131 kbps") }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val allTracks = remember(searchResults) { (DEFAULT_SONGS + searchResults).distinctBy { it.id } }

    fun showToast(msg: String) { toast = msg; scope.launch { delay(2600L); if (toast == msg) toast = null } }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(s: Int) { isBuffering = s == Player.STATE_BUFFERING; if (s == Player.STATE_READY && exoPlayer.duration > 0L) durationMs = exoPlayer.duration }
            override fun onPlayerError(error: PlaybackException) { isBuffering = false; showToast("Stream error: ${error.errorCodeName}") }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener); exoPlayer.release() }
    }

    LaunchedEffect(isPlaying) {
        var tick = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (isPlaying && ++tick >= 3) {
                tick = 0
                val nextSec = state.listenedTodaySec + 1
                val crossed = !state.streakIncrementedToday && nextSec >= 120
                updateState(state.copy(listenedTodaySec = nextSec, streakDays = if (crossed) state.streakDays + 1 else state.streakDays, streakIncrementedToday = state.streakIncrementedToday || crossed))
                if (crossed) showToast("Streak +1 hari!")
            }
            delay(333L)
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        if (newQueue != null) queue = newQueue
        currentTrack = track; isBuffering = true; positionMs = 0L; durationMs = track.durationSec * 1000L; lyrics = emptyList(); lyricsLoading = true
        updateState(state.copy(historyIds = (listOf(track.id) + state.historyIds).take(100)))
        scope.launch {
            runCatching { MusicEngine.resolveAudioStream(track.id) }
                .onSuccess { res -> qualityLabel = res.qualityLabel; exoPlayer.setMediaItem(MediaItem.fromUri(res.url)); exoPlayer.prepare(); exoPlayer.playWhenReady = true }
                .onFailure { isBuffering = false; showToast("Gagal putar: ${it.message ?: "error"}") }
        }
        scope.launch { lyrics = runCatching { MusicEngine.fetchLyrics(track.title, track.artist) }.getOrDefault(emptyList()); lyricsLoading = false }
    }

    fun playAdjacent(delta: Int) {
        val i = queue.indexOfFirst { it.id == currentTrack.id }
        playTrack(queue[if (i == -1) 0 else (i + delta + queue.size) % queue.size])
    }

    fun runSearch(q: String) {
        val t = q.trim(); if (t.isEmpty()) return
        searching = true; searchActive = true
        updateState(state.copy(searchHistory = (listOf(t) + state.searchHistory.filterNot { it.equals(t, true) }).take(15)))
        scope.launch { searchResults = runCatching { MusicEngine.searchYouTube(t) }.getOrDefault(emptyList()); searching = false }
    }

    val tabs = remember { listOf(DockTab("Beranda", Icons.Rounded.Home), DockTab("Pustaka", Icons.Rounded.LibraryMusic), DockTab("Kamu", Icons.Rounded.Person)) }
    val expandProgress = expandAnim.value

    Box(Modifier.fillMaxSize().background(Color(0xFF050608))) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { val s = 1f - 0.045f * expandProgress; scaleX = s; scaleY = s; alpha = 1f - 0.35f * expandProgress }
                .hazeSource(state = hazeState)
                .background(Brush.verticalGradient(listOf(Color(0xFF0B111C), Color(0xFF07080C), Color(0xFF050608))))
        ) {
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
                if (searchActive) CariScreen(searchQuery, searchResults, searching, state.searchHistory, currentTrack, { searchQuery = it }, { runSearch(it) }, { updateState(state.copy(searchHistory = emptyList())) }, { t, list -> playTrack(t, list) })
                else when (selectedTab) {
                    0 -> BerandaScreen(state, currentTrack, DEFAULT_SONGS, { t, list -> playTrack(t, list) }, { playTrack(DEFAULT_SONGS.random(), DEFAULT_SONGS.shuffled()) }, { searchQuery = it; runSearch(it) })
                    1 -> PustakaScreen(state, allTracks, currentTrack, { t, list -> playTrack(t, list) }, { name -> updateState(state.copy(playlists = state.playlists + UserPlaylist(name, emptyList()))); showToast("Playlist \"$name\" dibuat") })
                    else -> KamuScreen(state, allTracks, { settingsOpen = true }, { historyOpen = true }, { statsOpen = true }, { storyOpen = true }, { showToast(it) })
                }
            }
        }

        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp).graphicsLayer { alpha = (1f - expandProgress * 2.2f).coerceIn(0f, 1f) }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniPlayerCapsule(
                hazeState = hazeState, track = currentTrack, isPlaying = isPlaying, isBuffering = isBuffering, isLiked = currentTrack.id in state.likedIds,
                onOpen = { snapPlayer(true) },
                onDragDelta = { d -> scope.launch { expandAnim.snapTo((expandAnim.value - d / screenHeightPx).coerceIn(0f, 1f)) } },
                onDragEnd = { snapPlayer(expandAnim.value > 0.16f) },
                onTogglePlay = { if (exoPlayer.mediaItemCount == 0) playTrack(currentTrack) else if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                onNext = { playAdjacent(1) },
                onToggleLike = { updateState(state.copy(likedIds = if (currentTrack.id in state.likedIds) state.likedIds - currentTrack.id else state.likedIds + currentTrack.id)) }
            )
            LiquidGlassDockRow(hazeState, tabs, selectedTab, searchActive, { searchActive = false; selectedTab = it }, { searchActive = true })
        }

        if (expandProgress > 0.001f) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - expandProgress) * screenHeightPx }) {
                FullPlayerOverlay(
                    track = currentTrack, queue = queue, isPlaying = isPlaying, isBuffering = isBuffering, isLiked = currentTrack.id in state.likedIds,
                    positionMs = positionMs, durationMs = durationMs, qualityLabel = qualityLabel, lyrics = lyrics, lyricsLoading = lyricsLoading,
                    lyricStyle = state.lyricStyle, playerLayout = state.playerLayout, playerBackdrop = state.playerBackdrop, eqPreset = state.eqPreset,
                    onChangeLyricStyle = { updateState(state.copy(lyricStyle = it)) }, onChangeLayout = { updateState(state.copy(playerLayout = it)) },
                    onChangeBackdrop = { updateState(state.copy(playerBackdrop = it)) }, onChangeEq = { updateState(state.copy(eqPreset = it)) },
                    onSelectQueueTrack = { playTrack(it) }, onClose = { snapPlayer(false) },
                    onDragDismissDelta = { d -> if (d > 0f || expandAnim.value < 1f) scope.launch { expandAnim.snapTo((expandAnim.value - d / screenHeightPx).coerceIn(0f, 1f)) } },
                    onDragDismissEnd = { snapPlayer(expandAnim.value > 0.78f) },
                    onTogglePlay = { if (exoPlayer.mediaItemCount == 0) playTrack(currentTrack) else if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                    onPrev = { playAdjacent(-1) }, onNext = { playAdjacent(1) },
                    onToggleLike = { updateState(state.copy(likedIds = if (currentTrack.id in state.likedIds) state.likedIds - currentTrack.id else state.likedIds + currentTrack.id)) },
                    onSeek = { exoPlayer.seekTo(it) }, onToast = { showToast(it) }
                )
            }
        }

        if (settingsOpen) SettingsScreen(state, { updateState(it) }, { settingsOpen = false }, { showToast(it) })
        if (historyOpen) SimpleListOverlay("Riwayat", state.historyIds.mapNotNull { id -> allTracks.find { it.id == id } }, currentTrack, { historyOpen = false }) { playTrack(it); historyOpen = false }
        if (statsOpen) SimpleListOverlay("Statistik (${state.historyIds.size} putar)", allTracks.filter { it.id in state.historyIds }, currentTrack, { statsOpen = false }) { playTrack(it); statsOpen = false }
        if (storyOpen) KilasBalikStoryOverlay(state) { storyOpen = false }
        if (showSplash) CynSplashOverlay { showSplash = false }

        if (toast != null) {
            Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xEE1F232C)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(toast!!, color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
