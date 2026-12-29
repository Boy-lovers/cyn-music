package com.cyn.music.ui

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.cyn.music.data.Library
import com.cyn.music.data.Online
import com.cyn.music.data.scanMusic
import com.cyn.music.media.PlaybackService
import com.cyn.music.media.toItem
import com.cyn.music.media.toSong
import com.cyn.music.model.LyricLine
import com.cyn.music.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

class CynViewModel(app: Application) : AndroidViewModel(app) {
    var queue by mutableStateOf(emptyList<Song>())
        private set
    var index by mutableIntStateOf(0)
        private set
    var playing by mutableStateOf(false)
        private set
    var buffering by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var duration by mutableLongStateOf(0L)
        private set
    var format by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var local by mutableStateOf(emptyList<Song>())
        private set
    var results by mutableStateOf(emptyList<Song>())
        private set
    var searching by mutableStateOf(false)
        private set
    var searchError by mutableStateOf<String?>(null)
        private set
    var lyrics by mutableStateOf(emptyList<LyricLine>())
        private set
    var lyricsState by mutableStateOf("")
        private set

    private var lyricsFor = ""
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var controller: MediaController? = null
    private val future = MediaController.Builder(app, SessionToken(app, ComponentName(app, PlaybackService::class.java))).buildAsync()

    val current: Song? get() = queue.getOrNull(index)

    init {
        future.addListener({
            val ready = runCatching { future.get() }.getOrNull()
            controller = ready
            ready?.let { player ->
                player.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) = read(player)
                    override fun onPlayerError(error: PlaybackException) {
                        this@CynViewModel.error = "Gagal memutar: ${error.cause?.message ?: error.errorCodeName}"
                    }
                })
                read(player)
            }
        }, ContextCompat.getMainExecutor(app))
        viewModelScope.launch {
            while (true) {
                controller?.let {
                    position = it.currentPosition
                    duration = it.duration.coerceAtLeast(0L)
                    format = Online.label(it.currentMediaItem?.mediaId.orEmpty())
                }
                delay(250)
            }
        }
    }

    private fun read(player: Player) {
        queue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toSong() }
        index = player.currentMediaItemIndex
        playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        buffering = player.playbackState == Player.STATE_BUFFERING
        shuffle = player.shuffleModeEnabled
        repeat = player.repeatMode
        if (player.playbackState == Player.STATE_READY) error = null
    }

    fun play(list: List<Song>, song: Song) {
        val player = controller ?: return
        error = null
        player.setMediaItems(list.map { it.toItem() }, list.indexOfFirst { it.id == song.id }.coerceAtLeast(0), 0L)
        player.prepare()
        player.play()
    }

    fun toggle() {
        val player = controller ?: return
        when {
            player.playbackState == Player.STATE_IDLE -> {
                player.prepare()
                player.play()
            }
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0L)
                player.play()
            }
            player.playWhenReady -> player.pause()
            else -> player.play()
        }
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seek(ms: Long) {
        controller?.seekTo(ms)
        position = ms
    }

    fun jump(target: Int) {
        controller?.seekToDefaultPosition(target)
        controller?.play()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun move(from: Int, to: Int) {
        if (to in queue.indices) controller?.moveMediaItem(from, to)
    }

    fun remove(target: Int) {
        controller?.removeMediaItem(target)
    }

    fun playNext(song: Song) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) play(listOf(song), song)
        else player.addMediaItem(player.currentMediaItemIndex + 1, song.toItem())
    }

    fun scan() {
        viewModelScope.launch { local = withContext(Dispatchers.IO) { scanMusic(getApplication<Application>()) } }
    }

    fun search(query: String) {
        searchJob?.cancel()
        searchError = null
        if (query.isBlank()) {
            results = emptyList()
            searching = false
            return
        }
        searching = true
        searchJob = viewModelScope.launch {
            delay(450)
            try {
                results = runInterruptible(Dispatchers.IO) { Online.search(query) }
                searching = false
                if (results.isNotEmpty()) Library.searched(query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                results = emptyList()
                searching = false
                searchError = "Pencarian gagal: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    fun loadLyrics(force: Boolean = false) {
        val song = current ?: return
        if (!force && lyricsFor == song.id) return
        lyricsFor = song.id
        lyricsJob?.cancel()
        lyrics = emptyList()
        lyricsState = "Memuat lirik…"
        lyricsJob = viewModelScope.launch {
            try {
                lyrics = runInterruptible(Dispatchers.IO) { Online.lyrics(song.title, song.artist) }
                lyricsState = if (lyrics.isEmpty()) "Lagu ini belum punya lirik" else ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lyricsState = "Lirik gagal dimuat: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    override fun onCleared() {
        MediaController.releaseFuture(future)
    }
}
