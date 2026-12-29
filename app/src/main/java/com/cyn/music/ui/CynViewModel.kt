package com.cyn.music.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cyn.music.data.*
import com.cyn.music.media.CynPlayer
import com.cyn.music.media.PlayState
import com.cyn.music.media.Sound
import com.cyn.music.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.time.LocalDate

private val noSong = Song("", "Belum ada lagu", "Cari lalu pilih lagu", 0, 4)

data class CynState(
    val play: PlayState = PlayState(),
    val library: Library = Library(),
    val notice: String? = null,
    // Katalog
    val feed: List<Song> = emptyList(),
    val fresh: List<Song> = emptyList(),
    val discover: List<Song> = emptyList(),
    val feedLoading: Boolean = false,
    val feedError: String? = null,
    val results: List<Song> = emptyList(),
    val searching: Boolean = false,
    val searchError: String? = null,
    val localSongs: List<Song> = emptyList(),
    val lyrics: List<LyricLine> = emptyList(),
    val lyricsSong: String = "",
    val lyricsLoading: Boolean = false,
    val lyricsError: String? = null,
    val selectedPlaylist: String = "fav",
    // Pengaturan (disimpan)
    val theme: ThemeMode = ThemeMode.Gelap,
    val glassOpacity: Float = .72f,
    val blur: Float = .55f,
    val radius: Float = 24f,
    val fontScale: Float = 1f,
    val reduceMotion: Boolean = false,
    val glow: Float = .85f,
    val volume: Float = 1f,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val quality: Int = 3,
    val fade: Float = 0f,
    val toggles: Set<String> = setOf("Lampu hias", "Artis", "Lirik", "Tombol suka", "Slider volume"),
    val preset: String = "",
    val padX: Float = .5f,
    val padY: Float = .5f,
    val eqPreset: String = "Datar",
    val eq: List<Float> = List(10) { 0f },
    val lyricStyle: LyricStyle = LyricStyle.Baris,
    val lyricAlign: LyricAlign = LyricAlign.Kiri,
    val lyricSize: Float = 22f,
    val lyricOffset: Int = 0,
    val layout: PlayerLayout = PlayerLayout.Tegak,
    val mist: Boolean = true,
    val islandStyle: Int = 0,
    val widgetStyle: Int = 0,
    val lockStyle: Int = 0,
    val appliedLockStyle: Int = 0,
) {
    val queue get() = play.queue
    val index get() = play.index
    val song get() = play.queue.getOrNull(play.index) ?: noSong
    val hasSong get() = play.queue.isNotEmpty()
    val playing get() = play.playing
    val loading get() = play.loading
    val shuffle get() = play.shuffle
    val repeat get() = play.repeat
    val format get() = play.format
    val sleepLeft get() = play.sleepLeft
    val sleepTotal get() = play.sleepTotal
    val stopAfterSong get() = play.stopAfterSong
    val favorites get() = library.favorites.map { it.id }.toSet()
    val history get() = library.events.asReversed().map { it.song }.distinctBy { it.id }
    val todaySeconds get() = library.days[LocalDate.now().toString()] ?: 0
    val streak get() = Stats.streak(library.days, LocalDate.now())
    fun on(key: String) = key in toggles
}

class CynViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store.get(app)
    private val player = CynPlayer.get(app)
    private val repo: MusicRepository = LiveMusicRepository(store)
    private val lyricsRepo: LyricsRepository = LiveLyricsRepository()
    private val _state = MutableStateFlow(restore(CynState(library = store.library.value, play = player.state.value)))
    val state = _state.asStateFlow()
    val progress = player.progress
    val exo get() = player.player

    private var searchJob: Job? = null
    private var lyricsJob: Job? = null

    init {
        player.applySound(sound(_state.value))
        viewModelScope.launch {
            player.state.collect { p ->
                _state.update { it.copy(play = p, notice = p.error ?: it.notice) }
                if (p.error != null) player.clearError()
            }
        }
        viewModelScope.launch { store.library.collect { l -> _state.update { it.copy(library = l) } } }
        loadFeed()
    }

    private fun sound(s: CynState) = Sound(
        s.volume, s.speed, s.pitch, s.quality, s.fade, s.on("Lewati bagian hening"), s.eq,
        s.on("Bass Boost"), s.on("Loudness"), s.on("Lebarkan suara"),
    )

    private fun restore(base: CynState): CynState = runCatching {
        val o = JSONObject(store.prefs.getString("settings", null) ?: return base)
        fun f(k: String, d: Float) = o.optDouble(k, d.toDouble()).toFloat()
        val eq = o.optString("eq").split(";").mapNotNull { it.toFloatOrNull() }
        base.copy(
            theme = ThemeMode.entries[o.optInt("theme", 1)], glassOpacity = f("glass", .72f), blur = f("blur", .55f),
            radius = f("radius", 24f), fontScale = f("font", 1f), reduceMotion = o.optBoolean("reduce"), glow = f("glow", .85f),
            volume = f("volume", 1f), speed = f("speed", 1f), pitch = f("pitch", 1f), quality = o.optInt("quality", 3), fade = f("fade", 0f),
            toggles = o.optString("toggles").split("|").filter { it.isNotEmpty() }.toSet(),
            eq = if (eq.size == 10) eq else base.eq, eqPreset = o.optString("eqPreset", "Datar"),
            lyricStyle = LyricStyle.entries[o.optInt("lStyle")], lyricAlign = LyricAlign.entries[o.optInt("lAlign")], lyricSize = f("lSize", 22f),
            layout = PlayerLayout.entries[o.optInt("layout")], mist = o.optBoolean("mist", true),
            islandStyle = o.optInt("island"), widgetStyle = o.optInt("widget"), lockStyle = o.optInt("lock"), appliedLockStyle = o.optInt("lock"),
        )
    }.getOrDefault(base)

    private fun persist(s: CynState) {
        val o = JSONObject()
            .put("theme", s.theme.ordinal).put("glass", s.glassOpacity.toDouble()).put("blur", s.blur.toDouble())
            .put("radius", s.radius.toDouble()).put("font", s.fontScale.toDouble()).put("reduce", s.reduceMotion).put("glow", s.glow.toDouble())
            .put("volume", s.volume.toDouble()).put("speed", s.speed.toDouble()).put("pitch", s.pitch.toDouble())
            .put("quality", s.quality).put("fade", s.fade.toDouble()).put("toggles", s.toggles.joinToString("|"))
            .put("eq", s.eq.joinToString(";")).put("eqPreset", s.eqPreset)
            .put("lStyle", s.lyricStyle.ordinal).put("lAlign", s.lyricAlign.ordinal).put("lSize", s.lyricSize.toDouble())
            .put("layout", s.layout.ordinal).put("mist", s.mist)
            .put("island", s.islandStyle).put("widget", s.widgetStyle).put("lock", s.appliedLockStyle)
        store.prefs.edit().putString("settings", o.toString()).apply()
    }

    fun set(change: CynState.() -> CynState) {
        val before = _state.value
        _state.update(change)
        val after = _state.value
        if (sound(before) != sound(after)) player.applySound(sound(after))
        persist(after)
    }

    fun flip(key: String) = set { copy(toggles = if (key in toggles) toggles - key else toggles + key) }
    fun notify(text: String?) = _state.update { it.copy(notice = text) }

    // Pemutaran
    fun play(song: Song, list: List<Song> = listOf(song)) = player.play(song, list)
    fun playAll(list: List<Song>, shuffled: Boolean = false) {
        if (list.isEmpty()) return notify("Belum ada lagu di daftar ini")
        val queue = if (shuffled) list.shuffled() else list
        player.play(queue.first(), queue)
    }
    fun toggle() = player.toggle()
    fun next() = player.next()
    fun previous() = player.previous()
    fun seek(ms: Long) = player.seekTo(ms)
    fun move(from: Int, to: Int) = player.move(from, to)
    fun clearUpcoming() = player.clearUpcoming()
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeat() = player.cycleRepeat()
    fun setVideo(on: Boolean) = player.setVideo(on)
    fun sleep(minutes: Int) = player.sleep(minutes)
    fun stopAfter(on: Boolean) = player.stopAfterSong(on)
    fun playNext(song: Song) {
        player.playNext(song)
        notify("Akan diputar setelah ini")
    }

    // Katalog
    private fun message(e: Throwable) = "Tidak bisa memuat: ${e.message ?: e.javaClass.simpleName}"

    fun loadFeed() {
        if (_state.value.feedLoading) return
        _state.update { it.copy(feedLoading = true, feedError = null) }
        viewModelScope.launch {
            try {
                val events = store.library.value.events
                val artist = Stats.topArtists(events).firstOrNull()
                val popular = repo.search("lagu indonesia populer")
                val fresh = repo.search("lagu terbaru ${LocalDate.now().year}")
                val other = repo.search(if (artist != null) "lagu mirip $artist" else "lagu indie indonesia")
                val heard = events.map { it.song.id }.toSet()
                _state.update { it.copy(feed = popular, fresh = fresh, discover = other.filterNot { s -> s.id in heard }, feedLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(feedLoading = false, feedError = message(e)) }
            }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _state.update { it.copy(results = emptyList(), searching = false, searchError = null) }
            return
        }
        _state.update { it.copy(searching = true, searchError = null) }
        searchJob = viewModelScope.launch {
            delay(450)
            try {
                val found = repo.search(query)
                ensureActive()
                _state.update { it.copy(results = found, searching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(results = emptyList(), searching = false, searchError = message(e)) }
            }
        }
    }

    fun remember(query: String) {
        if (query.isNotBlank()) store.edit { it.copy(searches = (listOf(query) + it.searches).distinct().take(8)) }
    }
    fun forgetSearches() = store.edit { it.copy(searches = emptyList()) }

    fun playSimilar(song: Song) {
        viewModelScope.launch {
            runCatching { repo.search("${song.artist} ${song.title}") }
                .onSuccess { found -> playAll(listOf(song) + found.filterNot { it.id == song.id }) }
                .onFailure { notify(message(it)) }
        }
    }

    fun ask(command: String, reply: (String) -> Unit) {
        val c = command.lowercase().trim()
        val minutes = Regex("(\\d+)\\s*menit").find(c)?.groupValues?.get(1)?.toIntOrNull()
        when {
            "timer" in c && minutes != null && minutes in 1..600 -> { sleep(minutes); reply("Timer tidur $minutes menit aktif.") }
            "jeda" in c -> { if (_state.value.playing) toggle(); reply("Pemutaran dijeda.") }
            c.startsWith("putar ") -> {
                reply("Mencari…")
                viewModelScope.launch {
                    runCatching { repo.search(c.removePrefix("putar ")) }
                        .onSuccess { found ->
                            if (found.isEmpty()) reply("Tidak ada hasil.") else { playAll(found); reply("Memuat ${found.first().title}.") }
                        }
                        .onFailure { reply(message(it)) }
                }
            }
            else -> reply("Saya mengerti \"putar …\", \"jeda\", dan \"timer … menit\".")
        }
    }

    // Lirik
    fun loadLyrics(force: Boolean = false) {
        val song = _state.value.song
        if (song.id.isEmpty() || (!force && _state.value.lyricsSong == song.id)) return
        lyricsJob?.cancel()
        _state.update { it.copy(lyrics = emptyList(), lyricsSong = song.id, lyricsLoading = true, lyricsError = null, lyricOffset = 0) }
        lyricsJob = viewModelScope.launch {
            try {
                val lines = lyricsRepo.lyrics(song)
                ensureActive()
                _state.update { it.copy(lyrics = lines, lyricsLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(lyricsLoading = false, lyricsError = message(e)) }
            }
        }
    }

    // Pustaka
    fun favorite(song: Song) {
        if (song.id.isEmpty()) return
        store.edit { l ->
            l.copy(favorites = if (l.favorites.any { it.id == song.id }) l.favorites.filterNot { it.id == song.id } else listOf(song) + l.favorites)
        }
    }
    fun createPlaylist(name: String, first: Song? = null) = store.edit {
        it.copy(playlists = it.playlists + Playlist("p${System.currentTimeMillis()}", name, listOfNotNull(first), name.hashCode().mod(6)))
    }
    fun addToPlaylist(id: String, song: Song) {
        store.edit { l -> l.copy(playlists = l.playlists.map { if (it.id == id) it.copy(songs = (it.songs + song).distinctBy { s -> s.id }) else it }) }
        notify("Ditambahkan ke playlist")
    }
    fun pin(id: String) = store.edit { l -> l.copy(playlists = l.playlists.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }) }
    fun deletePlaylist(id: String) = store.edit { l -> l.copy(playlists = l.playlists.filterNot { it.id == id }) }
    fun open(id: String) = _state.update { it.copy(selectedPlaylist = id) }

    fun scanLocal() {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { runCatching { scanLocalMusic(getApplication()) } }
            found.onSuccess { list -> _state.update { it.copy(localSongs = list) } }
                .onFailure { notify("Izin musik belum diberikan") }
        }
    }

    fun collection(id: String): Pair<String, List<Song>> {
        val s = _state.value
        return when (id) {
            "fav" -> "Favorit kamu" to s.library.favorites
            "local" -> "Tanpa internet" to s.localSongs
            "cache" -> "Lagu di cache" to player.cachedSongs()
            "mine" -> "Lagu kamu" to (s.library.favorites + s.history + s.localSongs).distinctBy { it.id }
            else -> s.library.playlists.firstOrNull { it.id == id }?.let { it.name to it.songs } ?: ("Playlist" to emptyList())
        }
    }

    // Data
    fun setStreak(count: Int) = store.setStreak(count)
    fun cacheMegabytes() = player.cacheBytes() / 1_048_576
    fun clearCache() {
        player.clearCache()
        notify("Cache dibersihkan")
    }
    fun flush() = store.save()
}
