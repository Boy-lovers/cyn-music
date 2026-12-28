package com.cyn.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyn.music.data.DemoMusicRepository
import com.cyn.music.data.MusicRepository
import com.cyn.music.media.QueueLogic
import com.cyn.music.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CynState(
    val queue: List<Song>,
    val index: Int = 1,
    val playing: Boolean = false,
    val position: Int = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Mati,
    val volume: Float = .6f,
    val favorites: Set<String> = emptySet(),
    val history: List<Song> = emptyList(),
    val sessionSec: Int = 0,
    val selectedPlaylist: String = "jakarta",
    val notice: String? = null,
    // Tampilan
    val theme: ThemeMode = ThemeMode.Gelap,
    val glassOpacity: Float = .72f,
    val blur: Float = .55f,
    val radius: Float = 24f,
    val fontScale: Float = 1f,
    val reduceMotion: Boolean = false,
    val glow: Float = .85f,
    // Audio (preferensi; belum memproses sinyal)
    val quality: Int = 3,
    val crossfade: Float = 4.5f,
    val toggles: Set<String> = setOf("Hi-Res di Wi-Fi", "Artis", "Lirik", "Tombol suka", "Slider volume"),
    val preset: String = "Keliling",
    val padX: Float = .7f,
    val padY: Float = .7f,
    val eqPreset: String = "Datar",
    val eq: List<Float> = List(10) { 0f },
    // Timer
    val sleepLeft: Int = 0,
    val sleepTotal: Int = 0,
    val stopAfterSong: Boolean = false,
    val fadeOut: Boolean = true,
    // Lirik
    val lyricStyle: LyricStyle = LyricStyle.Baris,
    val lyricAlign: LyricAlign = LyricAlign.Kiri,
    val lyricSize: Float = 20f,
    val lyricOffset: Int = 0,
    // Island & layar kunci
    val islandStyle: Int = 0,
    val widgetStyle: Int = 0,
    val lockStyle: Int = 0,
    val appliedLockStyle: Int = 0,
) {
    val song: Song get() = queue[index.coerceIn(queue.indices)]
    fun on(key: String) = key in toggles
}

class CynViewModel(private val repo: MusicRepository = DemoMusicRepository()) : ViewModel() {
    val songs = repo.songs()
    val playlists = repo.playlists()
    private val _state = MutableStateFlow(CynState(queue = songs))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                tick()
            }
        }
    }

    fun set(change: CynState.() -> CynState) = _state.update(change)

    /** Simulasi jalannya lagu untuk mode DEMO (tanpa suara). */
    private fun tick() {
        val s = _state.value
        var sleep = s.sleepLeft
        var playing = s.playing
        if (sleep > 0) {
            sleep -= 1
            if (sleep == 0) playing = false
        }
        _state.update { it.copy(sleepLeft = sleep, playing = playing) }
        if (!playing) return
        _state.update { it.copy(position = it.position + 1, sessionSec = it.sessionSec + 1) }
        if (_state.value.position >= s.song.durationSec) advance(ended = true)
    }

    private fun jump(i: Int, play: Boolean) = set {
        copy(index = i, position = 0, playing = play, history = (listOf(queue[i]) + history).take(50))
    }

    private fun advance(ended: Boolean) {
        val s = _state.value
        if (ended && s.stopAfterSong) {
            set { copy(playing = false, position = 0, stopAfterSong = false) }
            return
        }
        val random = s.shuffle && s.queue.size > 1 && !(ended && s.repeat == RepeatMode.Satu)
        val next = if (random) (s.queue.indices - s.index).random()
        else QueueLogic.next(s.index, s.queue.size, s.repeat, ended)
        if (next == null) set { copy(playing = false, position = 0) } else jump(next, ended || s.playing)
    }

    fun next() = advance(ended = false)
    fun previous() {
        val s = _state.value
        if (s.position > 3 || s.index == 0) seek(0) else jump(s.index - 1, s.playing)
    }

    fun toggle() = set { copy(playing = !playing) }
    fun seek(sec: Int) = set { copy(position = sec.coerceIn(0, song.durationSec)) }

    fun play(song: Song, list: List<Song> = songs) {
        set { copy(queue = list) }
        jump(list.indexOfFirst { it.id == song.id }.coerceAtLeast(0), true)
    }

    fun playAll(list: List<Song>, shuffled: Boolean = false) {
        if (list.isEmpty()) return
        val q = if (shuffled) list.shuffled() else list
        play(q.first(), q)
    }

    fun move(from: Int, to: Int) = set {
        val current = song.id
        val q = QueueLogic.move(queue, from, to)
        copy(queue = q, index = q.indexOfFirst { it.id == current })
    }

    fun playNext(target: Song) = set {
        if (target.id == song.id) return@set copy(notice = "Lagu ini sedang diputar")
        val current = song.id
        val rest = queue.filterNot { it.id == target.id }
        val at = rest.indexOfFirst { it.id == current }
        val q = rest.toMutableList().apply { add(at + 1, target) }
        copy(queue = q, index = at, notice = "Akan diputar setelah ini")
    }

    fun favorite(id: String) = set { copy(favorites = if (id in favorites) favorites - id else favorites + id) }
    fun flip(key: String) = set { copy(toggles = if (key in toggles) toggles - key else toggles + key) }
    fun sleep(minutes: Int) = set { copy(sleepLeft = minutes * 60, sleepTotal = minutes * 60, stopAfterSong = false) }
    fun notify(text: String?) = set { copy(notice = text) }

    /** Perintah "Tanya Cyn Music": parser lokal, hanya menjanjikan hal yang benar-benar dijalankan. */
    fun ask(command: String): String {
        val c = command.lowercase().trim()
        val minutes = Regex("(\\d+)\\s*menit").find(c)?.groupValues?.get(1)?.toIntOrNull()
        return when {
            "timer" in c && minutes != null && minutes in 1..600 -> { sleep(minutes); "Timer tidur $minutes menit aktif." }
            "antrean" in c -> { playNext(songs.random()); "Satu lagu demo dipindahkan ke urutan berikutnya." }
            "santai" in c -> { playAll(playlists[1].songs); "Memutar Senja & Kopi (demo)." }
            "belajar" in c || "fokus" in c -> { playAll(playlists[3].songs); "Memutar Fokus & Kerja (demo)." }
            "jeda" in c -> { set { copy(playing = false) }; "Pemutaran dijeda." }
            c.startsWith("putar ") -> {
                val q = c.removePrefix("putar ")
                val hit = songs.firstOrNull { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
                if (hit == null) "Tidak ada lagu demo yang cocok dengan \"$q\"." else { play(hit); "Memutar ${hit.title}." }
            }
            else -> "Saya belum bisa menjalankan itu. Coba \"putar monolog\", \"lagu santai\", atau \"timer 30 menit\"."
        }
    }
}
