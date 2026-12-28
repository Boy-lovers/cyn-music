package com.cyn.music.data

import com.cyn.music.model.LyricLine
import com.cyn.music.model.Playlist
import com.cyn.music.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as NpRequest
import org.schabi.newpipe.extractor.downloader.Response as NpResponse
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private class CynOkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: NpRequest): NpResponse {
        val builder = Request.Builder().url(request.url())
        request.headers().forEach { (k, vals) -> vals.forEach { builder.addHeader(k, it) } }
        val method = request.httpMethod()
        if (method == "POST") {
            builder.post((request.dataToSend() ?: ByteArray(0)).toRequestBody())
        } else {
            builder.method(method, null)
        }
        client.newCall(builder.build()).execute().use { res ->
            val headers = res.headers.toMultimap()
            return NpResponse(res.code, res.message, headers, res.body?.string() ?: "", res.request.url.toString())
        }
    }
}

object LiveMusicEngine {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var initialized = false

    private fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    NewPipe.init(CynOkHttpDownloader(http), Localization("ID", "id"))
                    initialized = true
                }
            }
        }
    }

    suspend fun searchYouTube(query: String): List<Song> = withContext(Dispatchers.IO) {
        ensureInit()
        runCatching {
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .take(15)
                .mapIndexed { idx, item ->
                    val vid = item.url.substringAfter("v=", "").substringBefore("&").ifBlank { item.url }
                    Song(
                        id = vid,
                        title = item.name ?: "Tanpa judul",
                        artist = item.uploaderName ?: "YouTube",
                        durationSec = item.duration.coerceAtLeast(0L).toInt(),
                        art = idx % 6,
                        artworkUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                        hiRes = false,
                        isDemo = false
                    )
                }
        }.getOrDefault(emptyList())
    }

    suspend fun resolveAudioUrl(videoId: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        ensureInit()
        runCatching {
            val url = if (videoId.startsWith("http")) videoId else "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)
            val best = info.audioStreams
                .sortedWith(compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                    it.format?.name?.contains("M4A", true) == true
                }.thenByDescending { it.averageBitrate })
                .firstOrNull() ?: return@runCatching null
            val streamUrl = best.content ?: return@runCatching null
            val label = "${best.format?.name ?: "Audio"} · ${best.averageBitrate} kbps"
            streamUrl to label
        }.getOrNull()
    }

    suspend fun fetchLyrics(title: String, artist: String): List<LyricLine> = withContext(Dispatchers.IO) {
        val t = URLEncoder.encode(title.substringBefore("(").trim(), "UTF-8")
        val a = URLEncoder.encode(artist.substringBefore(",").trim(), "UTF-8")
        val lrcGet = runCatching {
            http.newCall(Request.Builder().url("https://lrclib.net/api/get?track_name=$t&artist_name=$a").build())
                .execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        }.getOrNull()
        val parsedGet = lrcGet?.let { parseLrcLibObject(JSONObject(it)) }.orEmpty()
        if (parsedGet.isNotEmpty()) return@withContext parsedGet

        val q = URLEncoder.encode("$title $artist", "UTF-8")
        val lrcSearch = runCatching {
            http.newCall(Request.Builder().url("https://lrclib.net/api/search?q=$q").build())
                .execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        }.getOrNull()
        if (!lrcSearch.isNullOrBlank()) {
            val arr = runCatching { JSONArray(lrcSearch) }.getOrNull()
            if (arr != null && arr.length() > 0) {
                val parsed = parseLrcLibObject(arr.getJSONObject(0))
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        }
        emptyList()
    }

    private fun parseLrcLibObject(o: JSONObject): List<LyricLine> {
        val synced = o.optString("syncedLyrics", "")
        if (synced.isNotBlank()) {
            val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
            return synced.lines().mapNotNull { line ->
                val m = regex.matchEntire(line.trim()) ?: return@mapNotNull null
                val sec = m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
                val text = m.groupValues[4].trim()
                if (text.isBlank()) null else LyricLine(timeSec = sec, text = text)
            }
        }
        val plain = o.optString("plainLyrics", "")
        if (plain.isNotBlank()) {
            return plain.lines().filter { it.isNotBlank() }.mapIndexed { i, line ->
                LyricLine(timeSec = i * 4, text = line.trim())
            }
        }
        return emptyList()
    }
}

class LiveMusicRepository : MusicRepository {
    override val isDemo: Boolean = false
    private val fallback = DemoMusicRepository()
    override fun songs(): List<Song> = fallback.songs()
    override fun playlists(): List<Playlist> = fallback.playlists()
    override suspend fun search(query: String): List<Song> {
        val live = LiveMusicEngine.searchYouTube(query)
        return live.ifEmpty { fallback.search(query) }
    }
}

class LiveLyricsRepository(private val songLookup: (String) -> Song?) : LyricsRepository {
    override suspend fun lyrics(songId: String): List<LyricLine> {
        val song = songLookup(songId) ?: return emptyList()
        return LiveMusicEngine.fetchLyrics(song.title, song.artist)
    }
}
