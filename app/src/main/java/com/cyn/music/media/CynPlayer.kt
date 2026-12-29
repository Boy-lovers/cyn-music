package com.cyn.music.media

import android.content.ComponentName
import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.Util
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.cyn.music.data.LiveMusicEngine
import com.cyn.music.data.Resolved
import com.cyn.music.data.Store
import com.cyn.music.data.USER_AGENT
import com.cyn.music.model.RepeatMode
import com.cyn.music.model.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import kotlin.math.ln

data class PlayState(
    val queue: List<Song> = emptyList(),
    val index: Int = 0,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Mati,
    val format: String = "",
    val video: Boolean = false,
    val videoAspect: Float = 16f / 9f,
    val sleepLeft: Int = 0,
    val sleepTotal: Int = 0,
    val stopAfterSong: Boolean = false,
    val error: String? = null,
)

data class Progress(val positionMs: Long = 0, val durationMs: Long = 0, val bufferedMs: Long = 0)

data class Sound(
    val volume: Float = 1f,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val quality: Int = 3,
    val fade: Float = 0f,
    val skipSilence: Boolean = false,
    val eq: List<Float> = List(10) { 0f },
    val bass: Boolean = false,
    val loudness: Boolean = false,
    val widen: Boolean = false,
)

/** Satu-satunya pemilik ExoPlayer; hidup selama proses agar lagu lanjut di latar belakang. */
class CynPlayer private constructor(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store = Store.get(context)
    private val cache = SimpleCache(File(context.cacheDir, "media"), LeastRecentlyUsedCacheEvictor(512L * 1024 * 1024), StandaloneDatabaseProvider(context))
    private val http = DefaultHttpDataSource.Factory().setUserAgent(USER_AGENT).setAllowCrossProtocolRedirects(true)
    private val local = DefaultDataSource.Factory(context, http)
    private val cached = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(local)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private val _state = MutableStateFlow(PlayState())
    val state = _state.asStateFlow()
    private val _progress = MutableStateFlow(Progress())
    val progress = _progress.asStateFlow()

    private var sound = Sound()
    private var loadJob: Job? = null
    private var nextJob: Job? = null
    private var queuedNext: Int? = null
    private var startedAt = 0L
    private var heardMs = 0L
    private var retried = false
    private var controller: Any? = null

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var enhancer: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null

    private val resolved = HashMap<String, Pair<Long, Resolved>>()

    init {
        val session = Util.generateAudioSessionIdV21(context)
        player.audioSessionId = session
        runCatching { equalizer = Equalizer(0, session) }
        runCatching { bassBoost = BassBoost(0, session) }
        runCatching { enhancer = LoudnessEnhancer(session) }
        runCatching { virtualizer = Virtualizer(0, session) }
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) store.save()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                _state.update { it.copy(playing = playWhenReady) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.update { it.copy(loading = playbackState == Player.STATE_BUFFERING) }
                if (playbackState == Player.STATE_READY) retried = false
                if (playbackState == Player.STATE_ENDED) ended()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val target = queuedNext ?: return
                if (player.currentMediaItemIndex == 0 || mediaItem == null) return
                queuedNext = null
                player.removeMediaItem(0)
                began(target)
                prefetch()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) _state.update { it.copy(videoAspect = videoSize.width.toFloat() / videoSize.height) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val song = current() ?: return
                // URL YouTube bisa kedaluwarsa: ambil ulang satu kali sebelum melapor.
                if (!retried && song.mediaUri == null) {
                    retried = true
                    resolved.remove(song.id)
                    load(_state.value.index, true, player.currentPosition)
                } else {
                    _state.update { it.copy(playing = false, loading = false, error = "Gagal memutar: ${error.errorCodeName}") }
                }
            }
        })
        scope.launch { loop() }
    }

    fun current(): Song? = _state.value.queue.getOrNull(_state.value.index)
    fun clearError() = _state.update { it.copy(error = null) }

    private suspend fun loop() {
        var last = System.currentTimeMillis()
        var sleepMs = 0L
        var unsaved = 0
        while (true) {
            delay(250)
            val now = System.currentTimeMillis()
            val step = (now - last).coerceAtMost(1000)
            last = now
            val s = _state.value
            val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: ((current()?.durationSec ?: 0) * 1000L)
            val position = player.currentPosition
            _progress.value = Progress(position, duration.coerceAtLeast(0), player.bufferedPosition)
            val song = current()
            if (player.isPlaying && song != null) {
                heardMs += step
                if (heardMs >= 1000) {
                    heardMs -= 1000
                    store.listened(song, startedAt)
                    if (++unsaved >= 10) {
                        store.save()
                        unsaved = 0
                    }
                }
                val window = sound.fade * 1000f
                var gain = if (window > 0 && duration > 0) (minOf(position, duration - position) / window).coerceIn(0f, 1f) else 1f
                if (s.sleepLeft in 1..10) gain *= s.sleepLeft / 10f
                player.volume = sound.volume * gain
                describe()
            }
            if (s.sleepLeft > 0) {
                sleepMs += step
                if (sleepMs >= 1000) {
                    sleepMs -= 1000
                    val left = s.sleepLeft - 1
                    _state.update { it.copy(sleepLeft = left) }
                    if (left == 0) player.pause()
                }
            }
        }
    }

    private fun describe() {
        val f = player.audioFormat ?: return
        val mime = f.sampleMimeType.orEmpty()
        val codec = when {
            "opus" in mime -> "Opus"
            "mp4a" in mime -> "AAC"
            "mpeg" in mime -> "MP3"
            "flac" in mime -> "FLAC"
            else -> mime.substringAfter('/').uppercase()
        }
        val fallback = current()?.let { resolved[it.id]?.second?.kbps } ?: 0
        val kbps = if (f.bitrate > 0) f.bitrate / 1000 else fallback
        val text = if (kbps > 0) "$codec · $kbps kbps" else codec
        if (text != _state.value.format) _state.update { it.copy(format = text) }
    }

    private fun fullyCached(id: String): Boolean {
        val length = ContentMetadata.getContentLength(cache.getContentMetadata(id))
        return length > 0 && cache.isCached(id, 0, length)
    }

    fun cachedSongs(): List<Song> = store.library.value.events.map { it.song }.distinctBy { it.id }
        .filter { it.mediaUri == null && fullyCached(cacheKey(it.id)) }

    private fun cacheKey(id: String) = if (sound.quality >= 2) id else "$id-q${sound.quality}"

    fun cacheBytes() = cache.cacheSpace
    fun clearCache() {
        val playingId = current()?.id.orEmpty()
        cache.keys.toList().filterNot { playingId.isNotEmpty() && it.startsWith(playingId) }.forEach { cache.removeResource(it) }
    }

    private suspend fun source(song: Song, video: Boolean): MediaSource {
        val meta = MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist)
            .setArtworkUri(song.artworkUrl?.let(Uri::parse)).build()
        val item = MediaItem.Builder().setMediaId(song.id).setMediaMetadata(meta)
        if (song.mediaUri != null) {
            return ProgressiveMediaSource.Factory(local).createMediaSource(item.setUri(song.mediaUri).build())
        }
        if (video) {
            val url = withContext(Dispatchers.IO) { LiveMusicEngine.resolveVideoUrl(song.id) } ?: error("Video tidak tersedia")
            return ProgressiveMediaSource.Factory(http).createMediaSource(item.setUri(url).build())
        }
        val key = cacheKey(song.id)
        val url = if (fullyCached(key)) "https://cache.invalid/$key" else {
            val old = resolved[song.id]?.takeIf { System.currentTimeMillis() - it.first < 3_600_000 }?.second
            val quality = sound.quality
            val fresh = old ?: withContext(Dispatchers.IO) { LiveMusicEngine.resolveAudio(song.id, quality) } ?: error("Stream audio tidak ditemukan")
            resolved[song.id] = System.currentTimeMillis() to fresh
            fresh.url
        }
        return ProgressiveMediaSource.Factory(cached).createMediaSource(item.setUri(url).setCustomCacheKey(key).build())
    }

    private fun began(index: Int) {
        startedAt = System.currentTimeMillis()
        heardMs = 0
        _state.update { it.copy(index = index, format = "", error = null) }
        store.save()
    }

    private fun load(index: Int, play: Boolean, positionMs: Long = 0) {
        val song = _state.value.queue.getOrNull(index) ?: return
        loadJob?.cancel()
        nextJob?.cancel()
        queuedNext = null
        player.stop()
        player.clearMediaItems()
        began(index)
        _state.update { it.copy(loading = true, playing = play) }
        _progress.value = Progress(positionMs, song.durationSec * 1000L)
        if (controller == null) {
            controller = MediaController.Builder(context, SessionToken(context, ComponentName(context, CynPlaybackService::class.java))).buildAsync()
        }
        loadJob = scope.launch {
            try {
                val media = source(song, _state.value.video)
                player.setMediaSource(media, positionMs)
                applySound(sound)
                player.prepare()
                player.playWhenReady = play
                prefetch()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, playing = false, error = "${song.title}: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    private fun nextIndex(ended: Boolean): Int? {
        val s = _state.value
        if (s.shuffle && s.queue.size > 1) return (s.queue.indices - s.index).random()
        return QueueLogic.next(s.index, s.queue.size, s.repeat, ended)
    }

    /** Menyiapkan URL lagu berikutnya lebih awal agar perpindahan mulus, juga saat layar mati. */
    private fun prefetch() {
        nextJob?.cancel()
        queuedNext = null
        if (player.mediaItemCount > 1) player.removeMediaItems(1, player.mediaItemCount)
        val s = _state.value
        player.repeatMode = if (s.repeat == RepeatMode.Satu) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        if (s.repeat == RepeatMode.Satu || s.video || s.stopAfterSong) return
        val index = nextIndex(true) ?: return
        nextJob = scope.launch {
            val media = runCatching { source(s.queue[index], false) }.getOrNull()
            ensureActive()
            if (media != null && player.mediaItemCount == 1) {
                player.addMediaSource(media)
                queuedNext = index
            }
        }
    }

    private fun ended() {
        val s = _state.value
        if (s.stopAfterSong) {
            player.pause()
            _state.update { it.copy(stopAfterSong = false, playing = false) }
            return
        }
        if (queuedNext != null) return
        val next = nextIndex(true)
        if (next == null) _state.update { it.copy(playing = false) } else load(next, true)
    }

    fun play(song: Song, list: List<Song>) {
        val queue = list.distinctBy { it.id }.ifEmpty { listOf(song) }
        _state.update { it.copy(queue = queue) }
        load(queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0), true)
    }

    fun toggle() {
        if (current() == null) return
        when {
            _state.value.loading && player.mediaItemCount == 0 -> Unit
            player.mediaItemCount == 0 || player.playerError != null -> load(_state.value.index, true)
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0)
                player.play()
            }
            player.playWhenReady -> player.pause()
            else -> player.play()
        }
    }

    fun next() {
        nextIndex(false)?.let { load(it, true) }
    }

    fun previous() {
        val s = _state.value
        if (player.currentPosition > 3000 || s.index == 0) seekTo(0) else load(s.index - 1, true)
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms)
        _progress.update { it.copy(positionMs = ms) }
    }

    private fun queueChanged(change: (PlayState) -> PlayState) {
        _state.update(change)
        if (player.mediaItemCount > 0) prefetch()
    }

    fun toggleShuffle() = queueChanged { it.copy(shuffle = !it.shuffle) }
    fun cycleRepeat() = queueChanged { it.copy(repeat = RepeatMode.entries[(it.repeat.ordinal + 1) % 3]) }

    private fun reorder(list: List<Song>) {
        val id = current()?.id
        queueChanged { it.copy(queue = list, index = list.indexOfFirst { s -> s.id == id }.coerceAtLeast(0)) }
    }

    fun move(from: Int, to: Int) = reorder(QueueLogic.move(_state.value.queue, from, to))
    fun clearUpcoming() = reorder(listOfNotNull(current()))

    fun playNext(song: Song) {
        val now = current() ?: return play(song, listOf(song))
        if (now.id == song.id) return
        val list = _state.value.queue.filterNot { it.id == song.id }.toMutableList()
        list.add(list.indexOfFirst { it.id == now.id } + 1, song)
        reorder(list)
    }

    fun setVideo(on: Boolean) {
        if (on == _state.value.video || current()?.mediaUri != null) return
        val position = player.currentPosition
        val playing = player.playWhenReady
        _state.update { it.copy(video = on) }
        if (current() != null) load(_state.value.index, playing, position)
    }

    fun sleep(minutes: Int) = queueChanged { it.copy(sleepLeft = minutes * 60, sleepTotal = minutes * 60, stopAfterSong = false) }
    fun stopAfterSong(on: Boolean) = queueChanged { it.copy(stopAfterSong = on, sleepLeft = 0, sleepTotal = 0) }

    fun applySound(value: Sound) {
        sound = value
        player.volume = value.volume
        player.playbackParameters = PlaybackParameters(value.speed, value.pitch)
        player.skipSilenceEnabled = value.skipSilence
        runCatching {
            equalizer?.let { eq ->
                val range = eq.bandLevelRange
                for (band in 0 until eq.numberOfBands) {
                    // Petakan 10 pita UI (31 Hz sampai 16 kHz, per oktaf) ke pita perangkat.
                    val hz = eq.getCenterFreq(band.toShort()) / 1000.0
                    val i = (ln(hz / 31.25) / ln(2.0)).toInt().coerceIn(0, 9)
                    eq.setBandLevel(band.toShort(), (value.eq[i] * 100).toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort())
                }
                eq.enabled = value.eq.any { it != 0f }
            }
        }
        runCatching { bassBoost?.run { setStrength(700); enabled = value.bass } }
        runCatching { enhancer?.run { setTargetGain(600); enabled = value.loudness } }
        runCatching { virtualizer?.run { setStrength(800); enabled = value.widen } }
    }

    companion object {
        private var instance: CynPlayer? = null
        fun get(context: Context) = instance ?: CynPlayer(context.applicationContext).also { instance = it }
    }
}
