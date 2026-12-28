package com.cynmusic.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = CynColors.Bg,
                    surface = CynColors.Card,
                    primary = Color.White,
                    onPrimary = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                CynMusicApp()
            }
        }
    }
}

@Composable
private fun CynMusicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val store = remember { PrefsStore(context) }

    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Beranda, 1=Pustaka, 2=Kamu, 3=Cari
    var activeOverlay by remember { mutableStateOf<String?>(null) } // "settings", "stats", "kilas", "list"
    var listOverlayTitle by remember { mutableStateOf("") }
    var listOverlayTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    val initial = remember { store.load() }
    var tracks by remember { mutableStateOf(DEFAULT_SONGS) }
    var likedIds by remember { mutableStateOf(initial.likedIds) }
    var playlists by remember { mutableStateOf(initial.playlists) }
    var recentSearches by remember { mutableStateOf(initial.recentSearches) }
    var streakDays by remember { mutableIntStateOf(initial.streakDays) }
    var todaySeconds by remember { mutableIntStateOf(initial.todaySeconds) }
    var historyTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    var currentTrack by remember { mutableStateOf<Track?>(null) }
    var queue by remember { mutableStateOf<List<Track>>(DEFAULT_SONGS) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var codecLabel by remember { mutableStateOf("Opus · 139 kbps") }
    var volume by remember { mutableFloatStateOf(0.85f) }
    var shuffleOn by remember { mutableStateOf(false) }
    var repeatOn by remember { mutableStateOf(false) }

    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricsLoading by remember { mutableStateOf(false) }

    var playerLayout by remember { mutableStateOf(PlayerLayout.TEGAK) }
    var playerBackdrop by remember { mutableStateOf(PlayerBackdrop.KABUT_SAMPUL) }
    var lyricStyle by remember { mutableStateOf(LyricStyle.BARIS) }
    var lyricAlign by remember { mutableStateOf(LyricAlign.TENGAH) }
    var eqPreset by remember { mutableStateOf("Jernih") }
    var sleepMinutes by remember { mutableStateOf<Int?>(null) }

    // Continuous drag-to-expand / dismiss player progress (0f = mini, 1f = full)
    val playerExpand = remember { Animatable(0f) }
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)

    val player = remember {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
    }

    fun persist() {
        store.save(
            PersistedState(
                likedIds = likedIds,
                playlists = playlists,
                recentSearches = recentSearches,
                streakDays = streakDays,
                todaySeconds = todaySeconds,
                lastStreakDate = initial.lastStreakDate
            )
        )
    }

    fun loadLyricsFor(track: Track) {
        lyrics = emptyList()
        lyricsLoading = true
        scope.launch {
            val found = runCatching { MusicEngine.fetchLyrics(track.title, track.artist, track.durationSec) }
                .getOrDefault(emptyList())
            lyrics = found
            lyricsLoading = false
        }
    }

    fun playTrack(track: Track, expand: Boolean = false) {
        currentTrack = track
        if (queue.none { it.id == track.id }) queue = listOf(track) + queue
        historyTracks = (listOf(track) + historyTracks.filterNot { it.id == track.id }).take(25)
        isBuffering = true
        loadLyricsFor(track)
        if (expand) scope.launch { playerExpand.animateTo(1f, spring(dampingRatio = 0.85f)) }

        scope.launch {
            val resolved = runCatching { MusicEngine.resolveAudioStream(track.id) }.getOrNull()
            if (resolved == null) {
                isBuffering = false
                Toast.makeText(context, "Gagal ambil stream audio", Toast.LENGTH_SHORT).show()
                return@launch
            }
            player.setMediaItem(MediaItem.fromUri(resolved.url))
            player.volume = volume
            player.prepare()
            player.playWhenReady = true
        }
    }

    fun playRelative(step: Int) {
        val list = queue.ifEmpty { tracks }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == currentTrack?.id }
        val nextIdx = if (shuffleOn && step > 0 && list.size > 1) {
            list.indices.filter { it != idx }.random()
        } else {
            ((idx + step) % list.size + list.size) % list.size
        }
        playTrack(list[nextIdx])
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    val fmt = player.audioFormat
                    if (fmt != null) {
                        val mime = fmt.sampleMimeType ?: ""
                        val codec = when {
                            mime.contains("opus", true) -> "Opus"
                            mime.contains("mp4a", true) || mime.contains("aac", true) -> "AAC"
                            else -> "Audio"
                        }
                        val kbps = (fmt.averageBitrate / 1000).takeIf { it > 0 } ?: 139
                        codecLabel = "$codec · $kbps kbps"
                    }
                }
                if (state == Player.STATE_ENDED) {
                    if (repeatOn) {
                        player.seekTo(0)
                        player.play()
                    } else {
                        playRelative(1)
                    }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                Toast.makeText(context, "Stream error: ${error.errorCodeName}", Toast.LENGTH_SHORT).show()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Progress & 2-minute daily streak ticker
    LaunchedEffect(isPlaying) {
        var tick = 0
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.coerceAtLeast(0L)
            if (isPlaying) {
                tick++
                if (tick >= 2) {
                    tick = 0
                    val prev = todaySeconds
                    todaySeconds += 1
                    if (prev < 120 && todaySeconds >= 120) {
                        streakDays += 1
                        Toast.makeText(context, "Streak naik jadi $streakDays hari!", Toast.LENGTH_SHORT).show()
                    }
                    if (todaySeconds % 10 == 0) persist()
                }
            }
            delay(500L)
        }
    }

    // Live YouTube search debounce
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        delay(450L)
        searching = true
        val res = runCatching { MusicEngine.searchYouTube(q) }.getOrDefault(emptyList())
        searchResults = res
        searching = false
    }

    val nextTrack = remember(currentTrack, queue) {
        val idx = queue.indexOfFirst { it.id == currentTrack?.id }
        if (idx >= 0 && idx + 1 < queue.size) queue[idx + 1] else queue.firstOrNull()
    }

    val dockBottomPadding = PaddingValues(bottom = if (currentTrack != null) 160.dp else 94.dp)

    Box(modifier = Modifier.fillMaxSize().background(CynColors.Bg)) {
        // Main tabbed screens wrapped in hazeSource for real Liquid Glass blur
        Box(modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)) {
            when (selectedTab) {
                0 -> BerandaScreen(
                    tracks = tracks,
                    likedIds = likedIds,
                    streakDays = streakDays,
                    todaySeconds = todaySeconds,
                    currentTrackId = currentTrack?.id,
                    onPlayTrack = { playTrack(it) },
                    onShuffleAll = { tracks.randomOrNull()?.let { playTrack(it) } },
                    onToggleLike = { id ->
                        likedIds = if (id in likedIds) likedIds - id else likedIds + id
                        persist()
                    },
                    onOpenStreakInfo = { activeOverlay = "settings" },
                    contentPadding = dockBottomPadding
                )
                1 -> PustakaScreen(
                    tracks = tracks,
                    likedIds = likedIds,
                    playlists = playlists,
                    cachedCount = historyTracks.size.coerceAtMost(12),
                    onPlayTrack = { playTrack(it) },
                    onPlayLiked = { (tracks.filter { it.id in likedIds }.ifEmpty { tracks }).firstOrNull()?.let { playTrack(it) } },
                    onShuffleAll = { tracks.randomOrNull()?.let { playTrack(it) } },
                    onCreatePlaylist = { name ->
                        playlists = playlists + UserPlaylist(name, currentTrack?.let { listOf(it.id) } ?: emptyList())
                        persist()
                    },
                    onOpenPlaylist = { title, list ->
                        listOverlayTitle = title
                        listOverlayTracks = list
                        activeOverlay = "list"
                    },
                    contentPadding = dockBottomPadding
                )
                2 -> KamuScreen(
                    tracks = tracks,
                    likedIds = likedIds,
                    historyTracks = historyTracks,
                    streakDays = streakDays,
                    todaySeconds = todaySeconds,
                    eqPreset = eqPreset,
                    onOpenHistory = {
                        listOverlayTitle = "Riwayat putar"
                        listOverlayTracks = historyTracks
                        activeOverlay = "list"
                    },
                    onOpenStats = { activeOverlay = "stats" },
                    onOpenSettings = { activeOverlay = "settings" },
                    onOpenKilasBalik = { activeOverlay = "kilas" },
                    onOpenEq = { activeOverlay = "settings" },
                    onPlayTrack = { playTrack(it) },
                    contentPadding = dockBottomPadding
                )
                else -> CariScreen(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    results = searchResults,
                    searching = searching,
                    recentSearches = recentSearches,
                    onSubmitSearch = { q -> searchQuery = q },
                    onClearRecent = { recentSearches = emptyList(); persist() },
                    onPlayTrack = { t ->
                        if (searchQuery.isNotBlank()) {
                            recentSearches = (listOf(searchQuery.trim()) + recentSearches.filterNot { it == searchQuery.trim() }).take(8)
                            persist()
                        }
                        playTrack(t, expand = false)
                    },
                    onQuickCategory = { q -> searchQuery = q },
                    contentPadding = dockBottomPadding
                )
            }
        }

        // Secondary overlays (full-screen, block background taps)
        when (activeOverlay) {
            "settings" -> SettingsScreen(
                streakDays = streakDays,
                todaySeconds = todaySeconds,
                eqPreset = eqPreset,
                lyricStyle = lyricStyle,
                lyricAlign = lyricAlign,
                playerLayout = playerLayout,
                playerBackdrop = playerBackdrop,
                onBack = { activeOverlay = null },
                onSetStreakTest = { d ->
                    streakDays = d
                    todaySeconds = if (d > 0) 120 else 0
                    persist()
                },
                onChangeEqPreset = { eqPreset = it },
                onChangeLyricStyle = { lyricStyle = it },
                onChangeLyricAlign = { lyricAlign = it },
                onChangePlayerLayout = { playerLayout = it },
                onChangePlayerBackdrop = { playerBackdrop = it }
            )
            "stats" -> StatistikScreen(
                totalMinutes = (todaySeconds / 60).coerceAtLeast(1) + historyTracks.size * 3,
                tracks = historyTracks.ifEmpty { tracks },
                streakDays = streakDays,
                onBack = { activeOverlay = null }
            )
            "kilas" -> KilasBalikOverlay(
                tracks = historyTracks.ifEmpty { tracks },
                totalMinutes = (todaySeconds / 60).coerceAtLeast(1) + historyTracks.size * 3,
                streakDays = streakDays,
                onClose = { activeOverlay = null }
            )
            "list" -> SimpleListOverlay(
                title = listOverlayTitle,
                tracks = listOverlayTracks,
                currentTrackId = currentTrack?.id,
                onPlayTrack = { playTrack(it) },
                onClose = { activeOverlay = null }
            )
        }

        // Floating Mini-Player + Liquid Glass Dock
        val miniAlpha = (1f - playerExpand.value * 2.2f).coerceIn(0f, 1f)
        if (miniAlpha > 0.02f && activeOverlay != "kilas") {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .graphicsLayer { alpha = miniAlpha }
            ) {
                currentTrack?.let { tr ->
                    val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
                    MiniPlayerCapsule(
                        track = tr,
                        isPlaying = isPlaying,
                        isLiked = tr.id in likedIds,
                        progress = progress,
                        hazeState = hazeState,
                        onTogglePlay = { if (player.isPlaying) player.pause() else player.play() },
                        onNext = { playRelative(1) },
                        onToggleLike = {
                            likedIds = if (tr.id in likedIds) likedIds - tr.id else likedIds + tr.id
                            persist()
                        },
                        onTap = { scope.launch { playerExpand.animateTo(1f, spring(dampingRatio = 0.86f)) } },
                        onDragStart = {},
                        onDragDelta = { dy ->
                            scope.launch {
                                val next = (playerExpand.value - dy / screenHeightPx).coerceIn(0f, 1f)
                                playerExpand.snapTo(next)
                            }
                        },
                        onDragEnd = { totalDrag ->
                            scope.launch {
                                val expand = totalDrag < -90f || playerExpand.value > 0.28f
                                playerExpand.animateTo(if (expand) 1f else 0f, spring(dampingRatio = 0.86f))
                            }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                }
                LiquidGlassDockRow(
                    selectedTab = if (selectedTab in 0..2) selectedTab else 0,
                    hazeState = hazeState,
                    onSelectTab = { activeOverlay = null; selectedTab = it },
                    onOpenSearch = { activeOverlay = null; selectedTab = 3 }
                )
            }
        }

        // Full-Screen Player smoothly following finger drag
        if (playerExpand.value > 0.005f && currentTrack != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (1f - playerExpand.value) * screenHeightPx
                    }
            ) {
                FullPlayerOverlay(
                    track = currentTrack,
                    nextTrack = nextTrack,
                    queue = queue,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    isLiked = currentTrack?.id in likedIds,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    codecLabel = codecLabel,
                    volume = volume,
                    shuffleOn = shuffleOn,
                    repeatOn = repeatOn,
                    lyrics = lyrics,
                    lyricsLoading = lyricsLoading,
                    layout = playerLayout,
                    backdrop = playerBackdrop,
                    lyricStyle = lyricStyle,
                    lyricAlign = lyricAlign,
                    showCoverLyrics = false,
                    sleepMinutes = sleepMinutes,
                    eqPreset = eqPreset,
                    onTogglePlay = { if (player.isPlaying) player.pause() else player.play() },
                    onPrev = { playRelative(-1) },
                    onNext = { playRelative(1) },
                    onSeekTo = { player.seekTo(it) },
                    onToggleLike = {
                        currentTrack?.id?.let { id ->
                            likedIds = if (id in likedIds) likedIds - id else likedIds + id
                            persist()
                        }
                    },
                    onToggleShuffle = { shuffleOn = !shuffleOn },
                    onToggleRepeat = { repeatOn = !repeatOn },
                    onVolumeChange = { v -> volume = v; player.volume = v },
                    onSelectTrack = { playTrack(it) },
                    onChangeLayout = { playerLayout = it },
                    onChangeBackdrop = { playerBackdrop = it },
                    onChangeLyricStyle = { lyricStyle = it },
                    onChangeSleepMinutes = { sleepMinutes = it },
                    onChangeEqPreset = { eqPreset = it },
                    onReloadLyrics = { currentTrack?.let { loadLyricsFor(it) } },
                    onDragDelta = { dy ->
                        scope.launch {
                            playerExpand.snapTo((playerExpand.value - dy / screenHeightPx).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = { totalDrag ->
                        scope.launch {
                            val close = totalDrag > 120f || playerExpand.value < 0.72f
                            playerExpand.animateTo(if (close) 0f else 1f, spring(dampingRatio = 0.86f))
                        }
                    },
                    onDismiss = {
                        scope.launch { playerExpand.animateTo(0f, spring(dampingRatio = 0.86f)) }
                    }
                )
            }
        }

        // Opening Splash animation using icon.png
        AnimatedVisibility(visible = showSplash, enter = fadeIn(), exit = fadeOut()) {
            CynSplashOverlay(onFinished = { showSplash = false })
        }
    }
}
